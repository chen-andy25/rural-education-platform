package com.example.rural_education_platform.assembler;

import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.dto.TeacherDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.entity.Parent;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.mapper.ParentMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class RoleDTOAssembler {

    private final TeacherMapper teacherMapper;
    private final StudentMapper studentMapper;
    private final ParentMapper parentMapper;
    private final UserMapper userMapper;

    public List<TeacherDTO> assembleTeacherDTOs(List<Teacher> teachers) {
        if (teachers == null || teachers.isEmpty()) {
            return List.of();
        }

        Set<Integer> userIds = teachers.stream()
                .map(Teacher::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Integer, User> enabledUserById = loadEnabledUsersByIds(userIds);

        List<TeacherDTO> result = new ArrayList<>(teachers.size());
        for (Teacher teacher : teachers) {
            if (teacher == null) {
                continue;
            }
            User user = enabledUserById.get(teacher.getUserId());
            if (user == null) {
                continue;
            }
            TeacherDTO dto = new TeacherDTO();
            BeanUtils.copyProperties(teacher, dto);
            dto.setUser(toUserDTO(user));
            result.add(dto);
        }
        return result;
    }

    public List<StudentDTO> assembleStudentDTOs(List<Student> students) {
        if (students == null || students.isEmpty()) {
            return List.of();
        }

        Set<Integer> userIds = students.stream()
                .map(Student::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Integer> guardianIds = students.stream()
                .map(Student::getGuardianId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Map<Integer, User> enabledUserById = loadEnabledUsersByIds(userIds);
        Map<Integer, Parent> parentById = guardianIds.isEmpty()
                ? Map.of()
                : parentMapper.selectBatchIds(guardianIds).stream()
                        .filter(Objects::nonNull)
                        .collect(Collectors.toMap(Parent::getId, parent -> parent, (left, right) -> left, LinkedHashMap::new));
        Set<Integer> guardianUserIds = parentById.values().stream()
                .map(Parent::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Integer, User> guardianUserById = loadEnabledUsersByIds(guardianUserIds);

        List<StudentDTO> result = new ArrayList<>(students.size());
        for (Student student : students) {
            if (student == null) {
                continue;
            }
            User user = enabledUserById.get(student.getUserId());
            if (user == null) {
                continue;
            }
            StudentDTO dto = new StudentDTO();
            BeanUtils.copyProperties(student, dto);
            dto.setUser(toUserDTO(user));

            if (student.getGuardianId() != null) {
                Parent parent = parentById.get(student.getGuardianId());
                if (parent != null) {
                    User guardianUser = guardianUserById.get(parent.getUserId());
                    if (guardianUser != null) {
                        dto.setGuardian(toUserDTO(guardianUser));
                    }
                }
            }

            result.add(dto);
        }
        return result;
    }

    public Map<Integer, TeacherDTO> buildTeacherDTOMap(Set<Integer> teacherIds) {
        if (teacherIds == null || teacherIds.isEmpty()) {
            return Map.of();
        }
        Set<Integer> filteredTeacherIds = filterIds(teacherIds);
        if (filteredTeacherIds.isEmpty()) {
            return Map.of();
        }
        return assembleTeacherDTOs(teacherMapper.selectBatchIds(filteredTeacherIds)).stream()
                .filter(dto -> dto.getId() != null)
                .collect(Collectors.toMap(TeacherDTO::getId, dto -> dto, (left, right) -> left, LinkedHashMap::new));
    }

    public Map<Integer, StudentDTO> buildStudentDTOMap(Set<Integer> studentIds) {
        if (studentIds == null || studentIds.isEmpty()) {
            return Map.of();
        }
        Set<Integer> filteredStudentIds = filterIds(studentIds);
        if (filteredStudentIds.isEmpty()) {
            return Map.of();
        }
        return assembleStudentDTOs(studentMapper.selectBatchIds(filteredStudentIds)).stream()
                .filter(dto -> dto.getId() != null)
                .collect(Collectors.toMap(StudentDTO::getId, dto -> dto, (left, right) -> left, LinkedHashMap::new));
    }

    public boolean isEnabledUser(Integer userId) {
        if (userId == null) {
            return false;
        }
        User user = userMapper.selectById(userId);
        return user != null && Boolean.TRUE.equals(user.getIsEnabled());
    }

    public Map<Integer, User> loadEnabledUsersByIds(Set<Integer> ids) {
        Set<Integer> filteredIds = filterIds(ids);
        if (filteredIds.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(filteredIds).stream()
                .filter(Objects::nonNull)
                .filter(user -> user.getId() != null)
                .filter(user -> Boolean.TRUE.equals(user.getIsEnabled()))
                .collect(Collectors.toMap(User::getId, user -> user, (left, right) -> left, LinkedHashMap::new));
    }

    private Set<Integer> filterIds(Set<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return Set.of();
        }
        return ids.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private UserDTO toUserDTO(User user) {
        UserDTO dto = new UserDTO();
        BeanUtils.copyProperties(user, dto);
        return dto;
    }
}
