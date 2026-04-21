package com.example.rural_education_platform.service.imp;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.DTO.MessageDTO;
import com.example.rural_education_platform.DTO.Result;
import com.example.rural_education_platform.DTO.SendMessageDTO;
import com.example.rural_education_platform.DTO.UserContextDTO;
import com.example.rural_education_platform.DTO.UserDTO;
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
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements MessageService {

    private static final Map<String, Set<String>> ALLOWED_TARGET_ROLES = Map.of(
            "student", Set.of("teacher", "parent"),
            "teacher", Set.of("student", "parent"),
            "parent", Set.of("teacher"));

    @Autowired
    private MessageMapper messageMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private ParentMapper parentMapper;

    @Autowired
    private TeacherStudentMatchMapper teacherStudentMatchMapper;

    @Autowired
    private WebSocketEventService webSocketEventService;

    @Autowired
    private ContentModerationService contentModerationService;

    @Override
    public Result getChatList(String role, String keyword) {
        UserContextDTO currentUser = currentUser();
        if ("admin".equalsIgnoreCase(currentUser.getRole())) {
            return Result.ok(listAdminMonitorUsers(role, keyword));
        }

        Set<String> allowedRoles = resolveAllowedRoles(currentUser.getRole());
        LambdaQueryWrapper<Message> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Message::getSenderId, currentUser.getUserId())
                .or()
                .eq(Message::getReceiverId, currentUser.getUserId())
                .orderByDesc(Message::getCreatedAt)
                .orderByDesc(Message::getId);

        List<Message> messages = messageMapper.selectList(queryWrapper);
        Map<Integer, Map<String, Object>> conversations = new LinkedHashMap<>();
        Map<Integer, Integer> unreadCounts = calculateUnreadCounts(currentUser.getUserId());

        for (Message message : messages) {
            Integer partnerId = message.getSenderId().equals(currentUser.getUserId())
                    ? message.getReceiverId()
                    : message.getSenderId();
            User partner = userMapper.selectById(partnerId);
            if (partner == null || !Boolean.TRUE.equals(partner.getIsEnabled())) {
                continue;
            }
            if (!allowedRoles.contains(normalizeRole(partner.getRole()))) {
                continue;
            }
            if (StringUtils.hasText(role) && !normalizeRole(role).equals(normalizeRole(partner.getRole()))) {
                continue;
            }
            if (StringUtils.hasText(keyword)
                    && !containsIgnoreCase(partner.getName(), keyword)
                    && !containsIgnoreCase(partner.getUsername(), keyword)
                    && !containsIgnoreCase(message.getMessage(), keyword)) {
                continue;
            }

            conversations.computeIfAbsent(partnerId, ignored -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", partner.getId());
                row.put("user_id", partner.getId());
                row.put("username", partner.getUsername());
                row.put("name", partner.getName());
                row.put("role", partner.getRole());
                row.put("avatar", partner.getAvatar());
                row.put("last_message", message.getMessage());
                row.put("last_message_at", message.getCreatedAt());
                row.put("unread_count", unreadCounts.getOrDefault(partnerId, 0));
                return row;
            });
        }

        List<Map<String, Object>> result = new ArrayList<>(conversations.values());
        result.sort(Comparator.comparing(item -> (java.util.Date) item.get("last_message_at"), Comparator.nullsLast(Comparator.reverseOrder())));
        return Result.ok(result);
    }

    @Override
    @Transactional
    public Result getUserMessages(Integer id) {
        UserContextDTO currentUser = currentUser();
        if (id == null) {
            throw AppException.badRequest("Target user is required");
        }

        if ("admin".equalsIgnoreCase(currentUser.getRole())) {
            return Result.ok(listMessagesForAdmin(id));
        }

        User targetUser = requireTargetUser(id);
        ensureAllowedTarget(currentUser, targetUser);

        LambdaQueryWrapper<Message> markReadQuery = new LambdaQueryWrapper<>();
        markReadQuery.eq(Message::getSenderId, id)
                .eq(Message::getReceiverId, currentUser.getUserId())
                .eq(Message::getStatus, "sent");
        List<Message> unreadMessages = messageMapper.selectList(markReadQuery);
        for (Message unreadMessage : unreadMessages) {
            unreadMessage.setStatus("read");
            messageMapper.updateById(unreadMessage);
        }

        LambdaQueryWrapper<Message> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.and(wrapper -> wrapper
                        .eq(Message::getSenderId, currentUser.getUserId())
                        .eq(Message::getReceiverId, id))
                .or(wrapper -> wrapper
                        .eq(Message::getSenderId, id)
                        .eq(Message::getReceiverId, currentUser.getUserId()))
                .orderByAsc(Message::getCreatedAt)
                .orderByAsc(Message::getId);
        List<Message> messages = messageMapper.selectList(queryWrapper);

        List<MessageDTO> payload = new ArrayList<>();
        for (Message message : messages) {
            payload.add(toMessageDTO(message));
        }
        return Result.ok(payload);
    }

    @Override
    public Result getChatTargets(String roles, String keyword, Integer limit) {
        UserContextDTO currentUser = currentUser();
        if ("admin".equalsIgnoreCase(currentUser.getRole())) {
            return Result.ok(listAdminMonitorUsers(roles, keyword));
        }

        Set<String> allowedRoles = resolveAllowedRoles(currentUser.getRole());
        Set<Integer> candidateUserIds = resolveCandidateUserIds(currentUser);
        List<UserDTO> targets = new ArrayList<>();
        int resolvedLimit = limit == null || limit <= 0 ? 100 : Math.min(limit, 300);

        for (Integer userId : candidateUserIds) {
            User user = userMapper.selectById(userId);
            if (user == null || !Boolean.TRUE.equals(user.getIsEnabled())) {
                continue;
            }
            if (!allowedRoles.contains(normalizeRole(user.getRole()))) {
                continue;
            }
            if (StringUtils.hasText(roles) && !normalizeRoles(roles).contains(normalizeRole(user.getRole()))) {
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
        UserContextDTO currentUser = currentUser();
        User targetUser = requireTargetUser(sendMessageDTO.getReceiverId());
        ensureAllowedTarget(currentUser, targetUser);

        Message message = new Message();
        message.setSenderId(currentUser.getUserId());
        message.setReceiverId(targetUser.getId());
        message.setMessage(contentModerationService.moderateText(sendMessageDTO.getMessage().trim()));
        message.setType(StringUtils.hasText(sendMessageDTO.getType()) ? sendMessageDTO.getType().trim() : "text");
        message.setStatus("sent");
        message.setCreatedAt(new java.util.Date());
        messageMapper.insert(message);

        MessageDTO payload = toMessageDTO(messageMapper.selectById(message.getId()));
        webSocketEventService.emitChatMessage(List.of(currentUser.getUserId(), targetUser.getId()), toRealtimePayload(payload));
        webSocketEventService.emitChatRefresh(List.of(currentUser.getUserId(), targetUser.getId()));
        return Result.ok(payload, "Message sent");
    }

    private List<Map<String, Object>> listAdminMonitorUsers(String role, String keyword) {
        Set<Integer> userIdsWithMessages = new LinkedHashSet<>();
        for (Message message : messageMapper.selectList(null)) {
            userIdsWithMessages.add(message.getSenderId());
            userIdsWithMessages.add(message.getReceiverId());
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Integer userId : userIdsWithMessages) {
            User user = userMapper.selectById(userId);
            if (user == null || !Boolean.TRUE.equals(user.getIsEnabled())) {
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
            Message latest = latestMessageForUser(userId);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", user.getId());
            row.put("user_id", user.getId());
            row.put("username", user.getUsername());
            row.put("name", user.getName());
            row.put("role", user.getRole());
            row.put("avatar", user.getAvatar());
            row.put("last_message", latest == null ? "" : latest.getMessage());
            row.put("last_message_at", latest == null ? null : latest.getCreatedAt());
            row.put("unread_count", 0);
            rows.add(row);
        }
        rows.sort(Comparator.comparing(item -> (java.util.Date) item.get("last_message_at"), Comparator.nullsLast(Comparator.reverseOrder())));
        return rows;
    }

    private List<MessageDTO> listMessagesForAdmin(Integer userId) {
        User targetUser = requireTargetUser(userId);
        LambdaQueryWrapper<Message> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Message::getSenderId, targetUser.getId())
                .or()
                .eq(Message::getReceiverId, targetUser.getId())
                .orderByAsc(Message::getCreatedAt)
                .orderByAsc(Message::getId);
        List<MessageDTO> payload = new ArrayList<>();
        for (Message message : messageMapper.selectList(queryWrapper)) {
            payload.add(toMessageDTO(message));
        }
        return payload;
    }

    private Message latestMessageForUser(Integer userId) {
        LambdaQueryWrapper<Message> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.and(wrapper -> wrapper.eq(Message::getSenderId, userId).or().eq(Message::getReceiverId, userId))
                .orderByDesc(Message::getCreatedAt)
                .orderByDesc(Message::getId)
                .last("limit 1");
        return messageMapper.selectOne(queryWrapper);
    }

    private Map<Integer, Integer> calculateUnreadCounts(Integer receiverId) {
        Map<Integer, Integer> unreadCounts = new LinkedHashMap<>();
        LambdaQueryWrapper<Message> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Message::getReceiverId, receiverId)
                .eq(Message::getStatus, "sent");
        for (Message message : messageMapper.selectList(queryWrapper)) {
            unreadCounts.merge(message.getSenderId(), 1, Integer::sum);
        }
        return unreadCounts;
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
                for (TeacherStudentMatch match : matches) {
                    Student student = studentMapper.selectById(match.getStudentId());
                    if (student == null) {
                        continue;
                    }
                    userIds.add(student.getUserId());
                    if (student.getGuardianId() != null) {
                        Parent parent = parentMapper.selectById(student.getGuardianId());
                        if (parent != null) {
                            userIds.add(parent.getUserId());
                        }
                    }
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
                for (TeacherStudentMatch match : matches) {
                    Teacher teacher = teacherMapper.selectById(match.getTeacherId());
                    if (teacher != null) {
                        userIds.add(teacher.getUserId());
                    }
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
                for (Student child : children) {
                    List<TeacherStudentMatch> matches = teacherStudentMatchMapper.selectList(new LambdaQueryWrapper<TeacherStudentMatch>()
                            .eq(TeacherStudentMatch::getStudentId, child.getId())
                            .in(TeacherStudentMatch::getStatus, List.of("pending", "pending_parent", "matched")));
                    for (TeacherStudentMatch match : matches) {
                        Teacher teacher = teacherMapper.selectById(match.getTeacherId());
                        if (teacher != null) {
                            userIds.add(teacher.getUserId());
                        }
                    }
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
        if (principal instanceof UserContextDTO userContextDTO && userContextDTO.getUserId() != null) {
            return userContextDTO;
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

    private MessageDTO toMessageDTO(Message message) {
        MessageDTO messageDTO = new MessageDTO();
        BeanUtils.copyProperties(message, messageDTO);
        User sender = userMapper.selectById(message.getSenderId());
        User receiver = userMapper.selectById(message.getReceiverId());
        if (sender != null) {
            UserDTO senderDTO = new UserDTO();
            BeanUtils.copyProperties(sender, senderDTO);
            messageDTO.setSender(senderDTO);
        }
        if (receiver != null) {
            UserDTO receiverDTO = new UserDTO();
            BeanUtils.copyProperties(receiver, receiverDTO);
            messageDTO.setReceiver(receiverDTO);
        }
        return messageDTO;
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
