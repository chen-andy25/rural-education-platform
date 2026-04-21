package com.example.rural_education_platform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.ConversationSummaryDTO;
import com.example.rural_education_platform.dto.MessageDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.SendMessageDTO;
import com.example.rural_education_platform.dto.UserContextDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.entity.Message;
import com.example.rural_education_platform.entity.Parent;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.exception.AppException;
import com.example.rural_education_platform.mapper.MessageMapper;
import com.example.rural_education_platform.mapper.ParentMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.ContentModerationService;
import com.example.rural_education_platform.service.MessageService;
import com.example.rural_education_platform.websocket.WebSocketEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements MessageService {

    private static final Map<String, Set<String>> ALLOWED_TARGET_ROLES = Map.of(
            "student", Set.of("teacher", "parent"),
            "teacher", Set.of("student", "parent"),
            "parent", Set.of("teacher"));

    private final MessageMapper messageMapper;
    private final UserMapper userMapper;
    private final TeacherMapper teacherMapper;
    private final StudentMapper studentMapper;
    private final ParentMapper parentMapper;
    private final TeacherStudentMatchMapper teacherStudentMatchMapper;
    private final WebSocketEventService webSocketEventService;
    private final ContentModerationService contentModerationService;

    @Override
    @Transactional(readOnly = true)
    public Result getChatList(String role, String keyword) {
        UserContextDTO currentUser = currentUser();

        List<ConversationSummaryDTO> summaries = "admin".equalsIgnoreCase(currentUser.getRole())
                ? messageMapper.selectAdminConversationSummaries()
                : messageMapper.selectConversationSummaries(currentUser.getUserId());

        if (summaries.isEmpty()) {
            return Result.ok(List.of());
        }

        Set<Integer> partnerIds = summaries.stream()
                .map(ConversationSummaryDTO::getPartnerId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Integer, User> userById = loadEnabledUsersByIds(partnerIds);

        Set<String> allowedRoles = "admin".equalsIgnoreCase(currentUser.getRole())
                ? Set.of("student", "teacher", "parent", "admin")
                : resolveAllowedRoles(currentUser.getRole());

        List<Map<String, Object>> rows = new ArrayList<>();
        for (ConversationSummaryDTO summary : summaries) {
            User partner = userById.get(summary.getPartnerId());
            if (partner == null) {
                continue;
            }
            String partnerRole = normalizeRole(partner.getRole());
            if (!allowedRoles.contains(partnerRole)) {
                continue;
            }
            if (StringUtils.hasText(role) && !normalizeRole(role).equals(partnerRole)) {
                continue;
            }
            if (StringUtils.hasText(keyword)
                    && !containsIgnoreCase(partner.getName(), keyword)
                    && !containsIgnoreCase(partner.getUsername(), keyword)
                    && !containsIgnoreCase(summary.getLastMessage(), keyword)) {
                continue;
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", partner.getId());
            row.put("user_id", partner.getId());
            row.put("username", partner.getUsername());
            row.put("name", partner.getName());
            row.put("role", partner.getRole());
            row.put("avatar", partner.getAvatar());
            row.put("last_message", summary.getLastMessage());
            row.put("last_message_at", summary.getLastAt());
            row.put("unread_count", summary.getUnreadCount() == null ? 0 : summary.getUnreadCount());
            rows.add(row);
        }
        return Result.ok(rows);
    }

    @Override
    @Transactional
    public Result getUserMessages(Integer id) {
        UserContextDTO currentUser = currentUser();
        if (id == null) {
            throw AppException.badRequest("Target user is required");
        }

        boolean isAdmin = "admin".equalsIgnoreCase(currentUser.getRole());
        if (!isAdmin) {
            User targetUser = requireTargetUser(id);
            ensureAllowedTarget(currentUser, targetUser);
            messageMapper.markMessagesRead(currentUser.getUserId(), id);
        } else {
            requireTargetUser(id);
        }

        LambdaQueryWrapper<Message> queryWrapper = new LambdaQueryWrapper<>();
        if (isAdmin) {
            queryWrapper.and(w -> w.eq(Message::getSenderId, id).or().eq(Message::getReceiverId, id));
        } else {
            Integer me = currentUser.getUserId();
            queryWrapper.and(w -> w
                    .and(inner -> inner.eq(Message::getSenderId, me).eq(Message::getReceiverId, id))
                    .or(inner -> inner.eq(Message::getSenderId, id).eq(Message::getReceiverId, me)));
        }
        queryWrapper.orderByAsc(Message::getCreatedAt).orderByAsc(Message::getId);

        List<Message> messages = messageMapper.selectList(queryWrapper);
        return Result.ok(toMessageDTOs(messages));
    }

    @Override
    @Transactional(readOnly = true)
    public Result getChatTargets(String roles, String keyword, Integer limit) {
        UserContextDTO currentUser = currentUser();
        int resolvedLimit = limit == null || limit <= 0 ? 100 : Math.min(limit, 300);

        if ("admin".equalsIgnoreCase(currentUser.getRole())) {
            return Result.ok(listAdminMonitorTargets(roles, keyword, resolvedLimit));
        }

        Set<String> allowedRoles = resolveAllowedRoles(currentUser.getRole());
        Set<Integer> candidateUserIds = resolveCandidateUserIds(currentUser);
        if (candidateUserIds.isEmpty()) {
            return Result.ok(List.of());
        }

        Map<Integer, User> userById = loadEnabledUsersByIds(candidateUserIds);
        List<UserDTO> targets = new ArrayList<>();
        for (Integer userId : candidateUserIds) {
            User user = userById.get(userId);
            if (user == null) {
                continue;
            }
            String userRole = normalizeRole(user.getRole());
            if (!allowedRoles.contains(userRole)) {
                continue;
            }
            if (StringUtils.hasText(roles) && !normalizeRoles(roles).contains(userRole)) {
                continue;
            }
            if (StringUtils.hasText(keyword)
                    && !containsIgnoreCase(user.getName(), keyword)
                    && !containsIgnoreCase(user.getUsername(), keyword)) {
                continue;
            }
            UserDTO userDTO = new UserDTO();
            BeanUtils.copyProperties(user, userDTO);
            targets.add(userDTO);
            if (targets.size() >= resolvedLimit) {
                break;
            }
        }
        return Result.ok(targets);
    }

    @Override
    @Transactional
    public Result sendMessage(SendMessageDTO sendMessageDTO) {
        if (sendMessageDTO == null || !StringUtils.hasText(sendMessageDTO.getMessage())) {
            throw AppException.badRequest("Message content is required");
        }
        UserContextDTO currentUser = currentUser();
        User targetUser = requireTargetUser(sendMessageDTO.getReceiverId());
        ensureAllowedTarget(currentUser, targetUser);

        Message message = new Message();
        message.setSenderId(currentUser.getUserId());
        message.setReceiverId(targetUser.getId());
        message.setMessage(contentModerationService.moderateText(sendMessageDTO.getMessage().trim()));
        message.setType(StringUtils.hasText(sendMessageDTO.getType()) ? sendMessageDTO.getType().trim() : "text");
        message.setStatus("sent");
        message.setCreatedAt(new Date());
        messageMapper.insert(message);

        List<MessageDTO> payloads = toMessageDTOs(List.of(messageMapper.selectById(message.getId())));
        MessageDTO payload = payloads.get(0);
        List<Integer> recipients = List.of(currentUser.getUserId(), targetUser.getId());
        webSocketEventService.emitChatMessage(recipients, toRealtimePayload(payload));
        webSocketEventService.emitChatRefresh(recipients);
        return Result.ok(payload, "Message sent");
    }

    private List<Map<String, Object>> listAdminMonitorTargets(String role, String keyword, int limit) {
        List<ConversationSummaryDTO> summaries = messageMapper.selectAdminConversationSummaries();
        if (summaries.isEmpty()) {
            return List.of();
        }
        Set<Integer> partnerIds = summaries.stream()
                .map(ConversationSummaryDTO::getPartnerId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Integer, User> userById = loadEnabledUsersByIds(partnerIds);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (ConversationSummaryDTO summary : summaries) {
            User user = userById.get(summary.getPartnerId());
            if (user == null) {
                continue;
            }
            if (StringUtils.hasText(role) && !normalizeRole(role).equals(normalizeRole(user.getRole()))) {
                continue;
            }
            if (StringUtils.hasText(keyword)
                    && !containsIgnoreCase(user.getName(), keyword)
                    && !containsIgnoreCase(user.getUsername(), keyword)) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", user.getId());
            row.put("user_id", user.getId());
            row.put("username", user.getUsername());
            row.put("name", user.getName());
            row.put("role", user.getRole());
            row.put("avatar", user.getAvatar());
            row.put("last_message", summary.getLastMessage());
            row.put("last_message_at", summary.getLastAt());
            row.put("unread_count", 0);
            rows.add(row);
            if (rows.size() >= limit) {
                break;
            }
        }
        return rows;
    }

    private Map<Integer, User> loadEnabledUsersByIds(Set<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(ids).stream()
                .filter(u -> Boolean.TRUE.equals(u.getIsEnabled()))
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    private List<MessageDTO> toMessageDTOs(List<Message> messages) {
        if (messages == null || messages.isEmpty()) {
            return List.of();
        }
        Set<Integer> userIds = new LinkedHashSet<>();
        for (Message m : messages) {
            userIds.add(m.getSenderId());
            userIds.add(m.getReceiverId());
        }
        Map<Integer, UserDTO> userDTOById = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, user -> {
                    UserDTO dto = new UserDTO();
                    BeanUtils.copyProperties(user, dto);
                    return dto;
                }));

        List<MessageDTO> result = new ArrayList<>(messages.size());
        for (Message m : messages) {
            MessageDTO dto = new MessageDTO();
            BeanUtils.copyProperties(m, dto);
            dto.setSender(userDTOById.get(m.getSenderId()));
            dto.setReceiver(userDTOById.get(m.getReceiverId()));
            result.add(dto);
        }
        return result;
    }

    private Set<Integer> resolveCandidateUserIds(UserContextDTO currentUser) {
        Set<Integer> userIds = new LinkedHashSet<>();
        switch (normalizeRole(currentUser.getRole())) {
            case "teacher" -> {
                Teacher teacher = teacherMapper.selectOne(new LambdaQueryWrapper<Teacher>()
                        .eq(Teacher::getUserId, currentUser.getUserId())
                        .last("limit 1"));
                if (teacher == null) {
                    return userIds;
                }
                List<TeacherStudentMatch> matches = teacherStudentMatchMapper.selectList(new LambdaQueryWrapper<TeacherStudentMatch>()
                        .eq(TeacherStudentMatch::getTeacherId, teacher.getId())
                        .in(TeacherStudentMatch::getStatus, List.of("pending", "pending_parent", "matched")));
                if (matches.isEmpty()) {
                    return userIds;
                }
                Set<Integer> studentIds = matches.stream().map(TeacherStudentMatch::getStudentId).collect(Collectors.toSet());
                List<Student> students = studentMapper.selectBatchIds(studentIds);
                Set<Integer> guardianIds = new LinkedHashSet<>();
                for (Student student : students) {
                    userIds.add(student.getUserId());
                    if (student.getGuardianId() != null) {
                        guardianIds.add(student.getGuardianId());
                    }
                }
                if (!guardianIds.isEmpty()) {
                    parentMapper.selectBatchIds(guardianIds).forEach(parent -> userIds.add(parent.getUserId()));
                }
            }
            case "student" -> {
                Student student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                        .eq(Student::getUserId, currentUser.getUserId())
                        .last("limit 1"));
                if (student == null) {
                    return userIds;
                }
                List<TeacherStudentMatch> matches = teacherStudentMatchMapper.selectList(new LambdaQueryWrapper<TeacherStudentMatch>()
                        .eq(TeacherStudentMatch::getStudentId, student.getId())
                        .in(TeacherStudentMatch::getStatus, List.of("pending", "pending_parent", "matched")));
                if (!matches.isEmpty()) {
                    Set<Integer> teacherIds = matches.stream().map(TeacherStudentMatch::getTeacherId).collect(Collectors.toSet());
                    teacherMapper.selectBatchIds(teacherIds).forEach(t -> userIds.add(t.getUserId()));
                }
                if (student.getGuardianId() != null) {
                    Parent parent = parentMapper.selectById(student.getGuardianId());
                    if (parent != null) {
                        userIds.add(parent.getUserId());
                    }
                }
            }
            case "parent" -> {
                Parent parent = parentMapper.selectOne(new LambdaQueryWrapper<Parent>()
                        .eq(Parent::getUserId, currentUser.getUserId())
                        .last("limit 1"));
                if (parent == null) {
                    return userIds;
                }
                List<Student> children = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                        .eq(Student::getGuardianId, parent.getId()));
                if (children.isEmpty()) {
                    return userIds;
                }
                Set<Integer> childIds = children.stream().map(Student::getId).collect(Collectors.toSet());
                List<TeacherStudentMatch> matches = teacherStudentMatchMapper.selectList(new LambdaQueryWrapper<TeacherStudentMatch>()
                        .in(TeacherStudentMatch::getStudentId, childIds)
                        .in(TeacherStudentMatch::getStatus, List.of("pending", "pending_parent", "matched")));
                if (!matches.isEmpty()) {
                    Set<Integer> teacherIds = matches.stream().map(TeacherStudentMatch::getTeacherId).collect(Collectors.toSet());
                    teacherMapper.selectBatchIds(teacherIds).forEach(t -> userIds.add(t.getUserId()));
                }
            }
            default -> {
            }
        }
        userIds.remove(currentUser.getUserId());
        return userIds;
    }

    private UserContextDTO currentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication() == null
                ? null
                : SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof UserContextDTO ctx && ctx.getUserId() != null) {
            return ctx;
        }
        throw AppException.unauthorized("Authentication required", "AUTH_REQUIRED");
    }

    private User requireTargetUser(Integer userId) {
        if (userId == null) {
            throw AppException.badRequest("Target user is required");
        }
        User user = userMapper.selectById(userId);
        if (user == null || !Boolean.TRUE.equals(user.getIsEnabled())) {
            throw AppException.notFound("User not found");
        }
        return user;
    }

    private void ensureAllowedTarget(UserContextDTO currentUser, User targetUser) {
        Set<String> allowedRoles = resolveAllowedRoles(currentUser.getRole());
        if (!allowedRoles.contains(normalizeRole(targetUser.getRole()))) {
            throw AppException.forbidden("Target role is not allowed for the current user");
        }
    }

    private Set<String> resolveAllowedRoles(String currentRole) {
        Set<String> roles = ALLOWED_TARGET_ROLES.get(normalizeRole(currentRole));
        if (roles == null || roles.isEmpty()) {
            throw AppException.forbidden("Chat is not available for the current role");
        }
        return roles;
    }

    private Map<String, Object> toRealtimePayload(MessageDTO messageDTO) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", messageDTO.getId());
        payload.put("sender_id", messageDTO.getSenderId());
        payload.put("receiver_id", messageDTO.getReceiverId());
        payload.put("message", messageDTO.getMessage());
        payload.put("type", messageDTO.getType());
        payload.put("status", messageDTO.getStatus());
        payload.put("created_at", messageDTO.getCreatedAt());
        return payload;
    }

    private Set<String> normalizeRoles(String rawRoles) {
        Set<String> roles = new LinkedHashSet<>();
        if (!StringUtils.hasText(rawRoles)) {
            return roles;
        }
        for (String role : rawRoles.split(",")) {
            if (StringUtils.hasText(role)) {
                roles.add(normalizeRole(role));
            }
        }
        return roles;
    }

    private boolean containsIgnoreCase(String source, String keyword) {
        if (!StringUtils.hasText(source) || !StringUtils.hasText(keyword)) {
            return false;
        }
        return source.toLowerCase(Locale.ROOT).contains(keyword.trim().toLowerCase(Locale.ROOT));
    }

    private String normalizeRole(String role) {
        return role == null ? "" : role.trim().toLowerCase(Locale.ROOT);
    }
}
