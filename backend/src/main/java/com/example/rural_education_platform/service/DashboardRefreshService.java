package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.rural_education_platform.constant.MatchStatusConstants;
import com.example.rural_education_platform.entity.Parent;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.mapper.ParentMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.websocket.WebSocketEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardRefreshService {

    private static final List<String> DASHBOARD_SCOPE = List.of("dashboard");

    private final WebSocketEventService webSocketEventService;
    private final UserMapper userMapper;
    private final TeacherMapper teacherMapper;
    private final StudentMapper studentMapper;
    private final ParentMapper parentMapper;
    private final TeacherStudentMatchMapper teacherStudentMatchMapper;

    public void refreshForTeacher(Integer teacherId) {
        refreshForTeacher(teacherId, DASHBOARD_SCOPE);
    }

    public void refreshForTeacher(Integer teacherId, Collection<String> scopes) {
        LinkedHashSet<Integer> recipients = new LinkedHashSet<>();
        addTeacherUserId(teacherId, recipients);
        addAdminUserIds(recipients);
        emit(recipients, scopes);
    }

    public void refreshForTeacherAndStudents(Integer teacherId, Collection<Integer> studentIds) {
        refreshForTeacherAndStudents(teacherId, studentIds, DASHBOARD_SCOPE);
    }

    public void refreshForTeacherAndStudents(Integer teacherId, Collection<Integer> studentIds, Collection<String> scopes) {
        LinkedHashSet<Integer> recipients = new LinkedHashSet<>();
        addTeacherUserId(teacherId, recipients);
        if (studentIds != null) {
            for (Integer studentId : studentIds) {
                addStudentContextUserIds(studentId, recipients);
            }
        }
        addAdminUserIds(recipients);
        emit(recipients, scopes);
    }

    public void refreshForTeacherStudent(Integer teacherId, Integer studentId) {
        refreshForTeacherStudent(teacherId, studentId, DASHBOARD_SCOPE);
    }

    public void refreshForTeacherStudent(Integer teacherId, Integer studentId, Collection<String> scopes) {
        refreshForTeacherAndStudents(teacherId, List.of(studentId), scopes);
    }

    public void refreshForStudentNetwork(Integer studentId) {
        refreshForStudentNetwork(studentId, DASHBOARD_SCOPE);
    }

    public void refreshForStudentNetwork(Integer studentId, Collection<String> scopes) {
        LinkedHashSet<Integer> recipients = new LinkedHashSet<>();
        addStudentContextUserIds(studentId, recipients);
        addActiveTeacherUserIds(studentId, recipients);
        addAdminUserIds(recipients);
        emit(recipients, scopes);
    }

    public void refreshForUsers(Collection<Integer> userIds) {
        refreshForUsers(userIds, DASHBOARD_SCOPE);
    }

    public void refreshForUsers(Collection<Integer> userIds, Collection<String> scopes) {
        LinkedHashSet<Integer> recipients = new LinkedHashSet<>();
        if (userIds != null) {
            recipients.addAll(userIds.stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new)));
        }
        addAdminUserIds(recipients);
        emit(recipients, scopes);
    }

    private void addTeacherUserId(Integer teacherId, Set<Integer> recipients) {
        if (teacherId == null) {
            return;
        }
        Teacher teacher = teacherMapper.selectById(teacherId);
        if (teacher != null && teacher.getUserId() != null) {
            recipients.add(teacher.getUserId());
        }
    }

    private void addStudentContextUserIds(Integer studentId, Set<Integer> recipients) {
        if (studentId == null) {
            return;
        }
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            return;
        }

        if (student.getUserId() != null) {
            recipients.add(student.getUserId());
        }

        if (student.getGuardianId() != null) {
            Parent parent = parentMapper.selectById(student.getGuardianId());
            if (parent != null && parent.getUserId() != null) {
                recipients.add(parent.getUserId());
            }
        }
    }

    private void addActiveTeacherUserIds(Integer studentId, Set<Integer> recipients) {
        if (studentId == null) {
            return;
        }

        List<TeacherStudentMatch> matches = teacherStudentMatchMapper.selectList(
                new LambdaQueryWrapper<TeacherStudentMatch>()
                        .eq(TeacherStudentMatch::getStudentId, studentId)
                        .in(TeacherStudentMatch::getStatus, MatchStatusConstants.ACTIVE_STATUSES));
        for (TeacherStudentMatch match : matches) {
            addTeacherUserId(match.getTeacherId(), recipients);
        }
    }

    private void addAdminUserIds(Set<Integer> recipients) {
        List<User> admins = userMapper.selectList(new LambdaQueryWrapper<User>()
                .eq(User::getRole, "admin")
                .eq(User::getIsEnabled, true));
        for (User admin : admins) {
            recipients.add(admin.getId());
        }
    }

    private void emit(Set<Integer> recipients, Collection<String> scopes) {
        if (recipients == null || recipients.isEmpty()) {
            return;
        }
        webSocketEventService.emitDashboardRefresh(recipients, scopes);
    }
}
