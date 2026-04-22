package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.rural_education_platform.constant.MatchStatusConstants;
import com.example.rural_education_platform.dto.CreateMatchDTO;
import com.example.rural_education_platform.dto.MatchDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.dto.TeacherDTO;
import com.example.rural_education_platform.dto.UpdateMatchStatusDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.vo.AIRecommendationVO;
import com.example.rural_education_platform.entity.AIRecommendation;
import com.example.rural_education_platform.entity.Parent;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.exception.AppException;
import com.example.rural_education_platform.mapper.AIRecommendationMapper;
import com.example.rural_education_platform.mapper.ParentMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.AIRecommendationService;
import com.example.rural_education_platform.service.DashboardRefreshService;
import com.example.rural_education_platform.service.TeacherStudentMatchService;
import com.example.rural_education_platform.service.support.AbstractRoleAwareService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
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
public class TeacherStudentMatchServiceImpl extends AbstractRoleAwareService<TeacherStudentMatchMapper, TeacherStudentMatch>
        implements TeacherStudentMatchService {

    private static final List<String> MATCH_REFRESH_SCOPES = List.of("dashboard", "matches", "ai");

    private final TeacherStudentMatchMapper teacherStudentMatchMapper;
    private final TeacherMapper teacherMapper;
    private final StudentMapper studentMapper;
    private final UserMapper userMapper;
    private final AIRecommendationMapper aiRecommendationMapper;
    private final ParentMapper parentMapper;
    private final DashboardRefreshService dashboardRefreshService;
    private final AIRecommendationService aiRecommendationService;

    @Override
    @Transactional(readOnly = true)
    public Result getAIRecommendations() {
        return switch (currentRole()) {
            case "student" -> {
                Student student = requireStudent();
                yield Result.ok(enrichAIRecommendations(aiRecommendationService.getRecommendationsForStudent(student)));
            }
            case "teacher" -> {
                Teacher teacher = requireTeacher();
                yield Result.ok(enrichAIRecommendations(aiRecommendationService.getRecommendationsForTeacher(teacher)));
            }
            default -> throw AppException.forbidden("当前角色不支持 AI 推荐");
        };
    }

    @Override
    @Transactional(readOnly = true)
    public Result getMatchCandidates(String keyword) {
        return switch (currentRole()) {
            case "student" -> {
                Student student = requireStudent();
                Set<Integer> activeTeacherIds = teacherStudentMatchMapper.selectList(
                        new LambdaQueryWrapper<TeacherStudentMatch>()
                                .eq(TeacherStudentMatch::getStudentId, student.getId())
                                .in(TeacherStudentMatch::getStatus, MatchStatusConstants.ACTIVE_STATUSES))
                        .stream()
                        .map(TeacherStudentMatch::getTeacherId)
                        .collect(Collectors.toSet());

                List<Teacher> teachers = teacherMapper.selectList(new QueryWrapper<>());
                List<TeacherDTO> candidates = assembleTeacherDTOs(teachers).stream()
                        .filter(dto -> dto.getId() == null || !activeTeacherIds.contains(dto.getId()))
                        .filter(dto -> {
                            if (!StringUtils.hasText(keyword)) {
                                return true;
                            }
                            UserDTO user = dto.getUser();
                            return matchesKeyword(keyword,
                                    user == null ? null : user.getName(),
                                    user == null ? null : user.getUsername(),
                                    dto.getSubject());
                        })
                        .collect(Collectors.toList());
                yield Result.ok(candidates);
            }
            case "teacher" -> {
                Teacher teacher = requireTeacher();
                Set<Integer> activeStudentIds = teacherStudentMatchMapper.selectList(
                        new LambdaQueryWrapper<TeacherStudentMatch>()
                                .eq(TeacherStudentMatch::getTeacherId, teacher.getId())
                                .in(TeacherStudentMatch::getStatus, MatchStatusConstants.ACTIVE_STATUSES))
                        .stream()
                        .map(TeacherStudentMatch::getStudentId)
                        .collect(Collectors.toSet());

                List<Student> students = studentMapper.selectList(new QueryWrapper<>());
                List<StudentDTO> candidates = assembleStudentDTOs(students).stream()
                        .filter(dto -> dto.getId() == null || !activeStudentIds.contains(dto.getId()))
                        .filter(dto -> {
                            if (!StringUtils.hasText(keyword)) {
                                return true;
                            }
                            UserDTO user = dto.getUser();
                            return matchesKeyword(keyword,
                                    user == null ? null : user.getName(),
                                    user == null ? null : user.getUsername(),
                                    dto.getGrade(),
                                    dto.getSchool());
                        })
                        .collect(Collectors.toList());
                yield Result.ok(candidates);
            }
            default -> throw AppException.forbidden("当前角色不支持候选匹配查询");
        };
    }

    @Override
    @Transactional(readOnly = true)
    public Result getMatches(String status) {
        QueryWrapper<TeacherStudentMatch> queryWrapper = new QueryWrapper<>();

        switch (currentRole()) {
            case "teacher" -> queryWrapper.eq("teacher_id", requireTeacher().getId());
            case "student" -> queryWrapper.eq("student_id", requireStudent().getId());
            case "parent" -> {
                Parent parent = requireParent();
                List<Student> children = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                        .eq(Student::getGuardianId, parent.getId()));
                if (children.isEmpty()) {
                    return Result.ok(new ArrayList<>());
                }
                List<Integer> childIds = children.stream().map(Student::getId).collect(Collectors.toList());
                queryWrapper.in("student_id", childIds);
            }
            default -> throw AppException.forbidden("当前角色不支持匹配查询");
        }

        if (StringUtils.hasText(status)) {
            queryWrapper.eq("status", status.trim());
        }
        queryWrapper.orderByDesc("created_at");

        List<TeacherStudentMatch> matches = teacherStudentMatchMapper.selectList(queryWrapper);
        return Result.ok(toMatchDTOs(matches));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result createMatch(CreateMatchDTO createMatchDTO) {
        TeacherStudentMatch match = new TeacherStudentMatch();
        match.setCreatedAt(new Date());
        match.setUpdatedAt(new Date());
        match.setRequestMessage(trimToNull(createMatchDTO == null ? null : createMatchDTO.getRequestMessage()));

        switch (currentRole()) {
            case "student" -> {
                Student student = requireStudent();
                if (createMatchDTO == null || createMatchDTO.getTeacherId() == null) {
                    throw AppException.badRequest("教师 ID 不能为空");
                }
                Teacher teacher = teacherMapper.selectById(createMatchDTO.getTeacherId());
                if (teacher == null || !isEnabledUser(teacher.getUserId())) {
                    throw AppException.notFound("教师不存在");
                }
                if (hasActiveMatch(teacher.getId(), student.getId())) {
                    throw AppException.conflict("已存在该匹配或匹配正在处理中");
                }
                match.setTeacherId(teacher.getId());
                match.setStudentId(student.getId());
                match.setRequesterType("student");
                match.setStatus(MatchStatusConstants.PENDING);
                match.setTeacherConfirm(false);
                match.setStudentConfirm(true);
                match.setParentConfirm(!requiresParentApproval(student));
            }
            case "teacher" -> {
                Teacher teacher = requireTeacher();
                if (createMatchDTO == null || createMatchDTO.getStudentId() == null) {
                    throw AppException.badRequest("学生 ID 不能为空");
                }
                Student student = studentMapper.selectById(createMatchDTO.getStudentId());
                if (student == null || !isEnabledUser(student.getUserId())) {
                    throw AppException.notFound("学生不存在");
                }
                if (hasActiveMatch(teacher.getId(), student.getId())) {
                    throw AppException.conflict("已存在该匹配或匹配正在处理中");
                }
                match.setTeacherId(teacher.getId());
                match.setStudentId(student.getId());
                match.setRequesterType("teacher");
                match.setStatus(MatchStatusConstants.PENDING);
                match.setTeacherConfirm(true);
                match.setStudentConfirm(false);
                match.setParentConfirm(!requiresParentApproval(student));
            }
            default -> throw AppException.forbidden("当前角色不支持发起匹配");
        }

        teacherStudentMatchMapper.insert(match);
        dashboardRefreshService.refreshForTeacherStudent(match.getTeacherId(), match.getStudentId(), MATCH_REFRESH_SCOPES);
        return Result.ok(toMatchDTOs(List.of(teacherStudentMatchMapper.selectById(match.getId()))).get(0));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result updateMatchStatus(Integer id, UpdateMatchStatusDTO updateMatchStatusDTO) {
        TeacherStudentMatch match = teacherStudentMatchMapper.selectById(id);
        if (match == null) {
            throw AppException.notFound("匹配不存在");
        }

        String role = currentRole();
        Student student = studentMapper.selectById(match.getStudentId());
        if (student == null) {
            throw AppException.notFound("学生不存在");
        }

        boolean approved = isApproved(updateMatchStatusDTO);
        if ("teacher".equals(role)) {
            Teacher teacher = requireTeacher();
            if (!teacher.getId().equals(match.getTeacherId())) {
                throw AppException.forbidden("无权操作该匹配");
            }
            if (approved) {
                match.setTeacherConfirm(true);
                refreshStatus(match, student);
            } else {
                markRejected(match, "teacher");
            }
        } else if ("student".equals(role)) {
            if (!student.getUserId().equals(currentUser().getUserId())) {
                throw AppException.forbidden("无权操作该匹配");
            }
            if (approved) {
                match.setStudentConfirm(true);
                refreshStatus(match, student);
            } else {
                markRejected(match, "student");
            }
        } else {
            throw AppException.forbidden("当前角色不支持更新匹配状态");
        }

        match.setUpdatedAt(new Date());
        teacherStudentMatchMapper.updateById(match);
        dashboardRefreshService.refreshForTeacherStudent(match.getTeacherId(), match.getStudentId(), MATCH_REFRESH_SCOPES);
        return Result.ok(toMatchDTOs(List.of(teacherStudentMatchMapper.selectById(id))).get(0));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result approveMatch(Integer id, UpdateMatchStatusDTO updateMatchStatusDTO) {
        TeacherStudentMatch match = teacherStudentMatchMapper.selectById(id);
        if (match == null) {
            throw AppException.notFound("匹配不存在");
        }

        Parent parent = requireParent();
        Student student = studentMapper.selectById(match.getStudentId());
        if (student == null || student.getGuardianId() == null || !student.getGuardianId().equals(parent.getId())) {
            throw AppException.forbidden("无权审批该匹配");
        }

        if (isApproved(updateMatchStatusDTO)) {
            match.setParentConfirm(true);
            refreshStatus(match, student);
        } else {
            markRejected(match, "parent");
        }

        match.setUpdatedAt(new Date());
        teacherStudentMatchMapper.updateById(match);
        dashboardRefreshService.refreshForTeacherStudent(match.getTeacherId(), match.getStudentId(), MATCH_REFRESH_SCOPES);
        return Result.ok(toMatchDTOs(List.of(teacherStudentMatchMapper.selectById(id))).get(0));
    }

    private boolean hasActiveMatch(Integer teacherId, Integer studentId) {
        Long existing = teacherStudentMatchMapper.selectCount(
                new LambdaQueryWrapper<TeacherStudentMatch>()
                        .eq(TeacherStudentMatch::getTeacherId, teacherId)
                        .eq(TeacherStudentMatch::getStudentId, studentId)
                        .in(TeacherStudentMatch::getStatus, MatchStatusConstants.ACTIVE_STATUSES));
        return existing != null && existing > 0;
    }

    private void refreshStatus(TeacherStudentMatch match, Student student) {
        boolean requiresParent = requiresParentApproval(student);
        if (!requiresParent) {
            match.setParentConfirm(true);
        }

        boolean teacherConfirmed = Boolean.TRUE.equals(match.getTeacherConfirm());
        boolean studentConfirmed = Boolean.TRUE.equals(match.getStudentConfirm());
        boolean parentConfirmed = !requiresParent || Boolean.TRUE.equals(match.getParentConfirm());

        if (teacherConfirmed && studentConfirmed && parentConfirmed) {
            match.setStatus(MatchStatusConstants.MATCHED);
            return;
        }

        if (teacherConfirmed && studentConfirmed) {
            match.setStatus(MatchStatusConstants.PENDING_PARENT);
            return;
        }

        match.setStatus(MatchStatusConstants.PENDING);
    }

    private void markRejected(TeacherStudentMatch match, String actorRole) {
        match.setStatus(MatchStatusConstants.REJECTED);
        if ("teacher".equals(actorRole)) {
            match.setTeacherConfirm(false);
        } else if ("student".equals(actorRole)) {
            match.setStudentConfirm(false);
        } else if ("parent".equals(actorRole)) {
            match.setParentConfirm(false);
        }
    }

    private List<AIRecommendationVO> toAIRecommendationVOs(List<AIRecommendation> recommendations) {
        if (recommendations.isEmpty()) {
            return List.of();
        }
        Set<Integer> studentIds = recommendations.stream()
                .map(AIRecommendation::getStudentId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Integer> teacherIds = recommendations.stream()
                .map(AIRecommendation::getRecommendedTeacherId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Integer, StudentDTO> studentDTOById = assembleStudentDTOs(
                studentIds.isEmpty() ? List.of() : studentMapper.selectBatchIds(studentIds))
                .stream()
                .filter(dto -> dto.getId() != null)
                .collect(Collectors.toMap(StudentDTO::getId, Function.identity(), (a, b) -> a));
        Map<Integer, TeacherDTO> teacherDTOById = assembleTeacherDTOs(
                teacherIds.isEmpty() ? List.of() : teacherMapper.selectBatchIds(teacherIds))
                .stream()
                .filter(dto -> dto.getId() != null)
                .collect(Collectors.toMap(TeacherDTO::getId, Function.identity(), (a, b) -> a));

        List<AIRecommendationVO> results = new ArrayList<>(recommendations.size());
        for (AIRecommendation recommendation : recommendations) {
            AIRecommendationVO vo = new AIRecommendationVO();
            BeanUtil.copyProperties(recommendation, vo);
            vo.setStudent(studentDTOById.get(recommendation.getStudentId()));
            vo.setTeacher(teacherDTOById.get(recommendation.getRecommendedTeacherId()));
            results.add(vo);
        }
        return results;
    }

    private List<AIRecommendationVO> enrichAIRecommendations(List<AIRecommendationVO> recommendations) {
        if (recommendations == null || recommendations.isEmpty()) {
            return List.of();
        }

        Set<Integer> teacherIds = recommendations.stream()
                .map(AIRecommendationVO::getRecommendedTeacherId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Integer> studentIds = recommendations.stream()
                .map(AIRecommendationVO::getStudentId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Map<String, TeacherStudentMatch> latestMatchByPair = new HashMap<>();
        if (!teacherIds.isEmpty() && !studentIds.isEmpty()) {
            List<TeacherStudentMatch> matches = teacherStudentMatchMapper.selectList(
                    new LambdaQueryWrapper<TeacherStudentMatch>()
                            .in(TeacherStudentMatch::getTeacherId, teacherIds)
                            .in(TeacherStudentMatch::getStudentId, studentIds)
                            .orderByDesc(TeacherStudentMatch::getUpdatedAt)
                            .orderByDesc(TeacherStudentMatch::getCreatedAt)
                            .orderByDesc(TeacherStudentMatch::getId));
            for (TeacherStudentMatch match : matches) {
                latestMatchByPair.putIfAbsent(pairKey(match.getTeacherId(), match.getStudentId()), match);
            }
        }

        for (AIRecommendationVO recommendation : recommendations) {
            TeacherStudentMatch match = latestMatchByPair.get(pairKey(
                    recommendation.getRecommendedTeacherId(),
                    recommendation.getStudentId()));
            recommendation.setMatchId(match == null ? null : match.getId());
            recommendation.setMatchStatus(match == null ? null : match.getStatus());
            recommendation.setCanCreateMatch(match == null || !MatchStatusConstants.ACTIVE_STATUSES.contains(match.getStatus()));
        }
        return recommendations;
    }

    private List<MatchDTO> toMatchDTOs(List<TeacherStudentMatch> matches) {
        if (matches.isEmpty()) {
            return List.of();
        }
        Set<Integer> teacherIds = matches.stream().map(TeacherStudentMatch::getTeacherId).collect(Collectors.toSet());
        Set<Integer> studentIds = matches.stream().map(TeacherStudentMatch::getStudentId).collect(Collectors.toSet());
        Map<Integer, TeacherDTO> teacherDTOById = assembleTeacherDTOs(teacherMapper.selectBatchIds(teacherIds))
                .stream()
                .filter(dto -> dto.getId() != null)
                .collect(Collectors.toMap(TeacherDTO::getId, Function.identity(), (a, b) -> a));
        Map<Integer, StudentDTO> studentDTOById = assembleStudentDTOs(studentMapper.selectBatchIds(studentIds))
                .stream()
                .filter(dto -> dto.getId() != null)
                .collect(Collectors.toMap(StudentDTO::getId, Function.identity(), (a, b) -> a));

        List<MatchDTO> result = new ArrayList<>(matches.size());
        for (TeacherStudentMatch match : matches) {
            MatchDTO dto = new MatchDTO();
            BeanUtil.copyProperties(match, dto);
            dto.setTeacher(teacherDTOById.get(match.getTeacherId()));
            dto.setStudent(studentDTOById.get(match.getStudentId()));
            dto.setCanTeacherConfirm(canTeacherConfirm(match));
            dto.setCanStudentConfirm(canStudentConfirm(match));
            dto.setCanParentConfirm(canParentConfirm(match));
            dto.setCanMessage(MatchStatusConstants.MATCHED.equals(match.getStatus()));
            result.add(dto);
        }
        return result;
    }

    private boolean canTeacherConfirm(TeacherStudentMatch match) {
        if (!"teacher".equals(currentRole())) {
            return false;
        }
        Teacher teacher = requireTeacher();
        return teacher.getId().equals(match.getTeacherId())
                && !MatchStatusConstants.MATCHED.equals(match.getStatus())
                && !MatchStatusConstants.REJECTED.equals(match.getStatus())
                && !Boolean.TRUE.equals(match.getTeacherConfirm());
    }

    private boolean canStudentConfirm(TeacherStudentMatch match) {
        if (!"student".equals(currentRole())) {
            return false;
        }
        Student student = requireStudent();
        return student.getId().equals(match.getStudentId())
                && !MatchStatusConstants.MATCHED.equals(match.getStatus())
                && !MatchStatusConstants.REJECTED.equals(match.getStatus())
                && !Boolean.TRUE.equals(match.getStudentConfirm());
    }

    private boolean canParentConfirm(TeacherStudentMatch match) {
        if (!"parent".equals(currentRole())) {
            return false;
        }
        Parent parent = requireParent();
        Student student = studentMapper.selectById(match.getStudentId());
        return student != null
                && parent.getId().equals(student.getGuardianId())
                && MatchStatusConstants.PENDING_PARENT.equals(match.getStatus())
                && !Boolean.TRUE.equals(match.getParentConfirm());
    }

    private List<TeacherDTO> assembleTeacherDTOs(List<Teacher> teachers) {
        if (teachers == null || teachers.isEmpty()) {
            return List.of();
        }
        Set<Integer> userIds = teachers.stream().map(Teacher::getUserId).collect(Collectors.toSet());
        Map<Integer, User> enabledUserById = userMapper.selectBatchIds(userIds).stream()
                .filter(u -> Boolean.TRUE.equals(u.getIsEnabled()))
                .collect(Collectors.toMap(User::getId, Function.identity()));

        List<TeacherDTO> result = new ArrayList<>(teachers.size());
        for (Teacher teacher : teachers) {
            User user = enabledUserById.get(teacher.getUserId());
            if (user == null) {
                continue;
            }
            TeacherDTO dto = new TeacherDTO();
            BeanUtil.copyProperties(teacher, dto);
            UserDTO userDTO = new UserDTO();
            BeanUtil.copyProperties(user, userDTO);
            dto.setUser(userDTO);
            result.add(dto);
        }
        return result;
    }

    private List<StudentDTO> assembleStudentDTOs(List<Student> students) {
        if (students == null || students.isEmpty()) {
            return List.of();
        }
        Set<Integer> userIds = students.stream().map(Student::getUserId).collect(Collectors.toSet());
        Set<Integer> guardianIds = students.stream()
                .map(Student::getGuardianId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Integer, User> enabledUserById = userMapper.selectBatchIds(userIds).stream()
                .filter(u -> Boolean.TRUE.equals(u.getIsEnabled()))
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Integer, Parent> parentById = guardianIds.isEmpty()
                ? Map.of()
                : parentMapper.selectBatchIds(guardianIds).stream()
                    .collect(Collectors.toMap(Parent::getId, Function.identity()));
        Set<Integer> guardianUserIds = parentById.values().stream()
                .map(Parent::getUserId)
                .collect(Collectors.toSet());
        Map<Integer, User> guardianUserById = guardianUserIds.isEmpty()
                ? Map.of()
                : userMapper.selectBatchIds(guardianUserIds).stream()
                    .filter(u -> Boolean.TRUE.equals(u.getIsEnabled()))
                    .collect(Collectors.toMap(User::getId, Function.identity()));

        List<StudentDTO> result = new ArrayList<>(students.size());
        for (Student student : students) {
            User user = enabledUserById.get(student.getUserId());
            if (user == null) {
                continue;
            }
            StudentDTO dto = new StudentDTO();
            BeanUtil.copyProperties(student, dto);
            UserDTO userDTO = new UserDTO();
            BeanUtil.copyProperties(user, userDTO);
            dto.setUser(userDTO);

            if (student.getGuardianId() != null) {
                Parent parent = parentById.get(student.getGuardianId());
                if (parent != null) {
                    User guardianUser = guardianUserById.get(parent.getUserId());
                    if (guardianUser != null) {
                        UserDTO guardianDTO = new UserDTO();
                        BeanUtil.copyProperties(guardianUser, guardianDTO);
                        dto.setGuardian(guardianDTO);
                    }
                }
            }
            result.add(dto);
        }
        return result;
    }

    private boolean isApproved(UpdateMatchStatusDTO updateMatchStatusDTO) {
        if (updateMatchStatusDTO == null) {
            return true;
        }
        if (updateMatchStatusDTO.getApproved() != null) {
            return updateMatchStatusDTO.getApproved();
        }
        if (!StringUtils.hasText(updateMatchStatusDTO.getStatus())) {
            return true;
        }
        String status = updateMatchStatusDTO.getStatus().trim().toLowerCase(Locale.ROOT);
        return !List.of("reject", "rejected", "deny", "denied").contains(status);
    }

    private boolean requiresParentApproval(Student student) {
        return student != null && student.getGuardianId() != null;
    }

    private boolean isEnabledUser(Integer userId) {
        User user = userMapper.selectById(userId);
        return user != null && Boolean.TRUE.equals(user.getIsEnabled());
    }

    private boolean matchesKeyword(String keyword, String... fields) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }
        String normalizedKeyword = keyword.trim().toLowerCase(Locale.ROOT);
        for (String field : fields) {
            if (field != null && field.toLowerCase(Locale.ROOT).contains(normalizedKeyword)) {
                return true;
            }
        }
        return false;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String pairKey(Integer teacherId, Integer studentId) {
        return teacherId + ":" + studentId;
    }
}
