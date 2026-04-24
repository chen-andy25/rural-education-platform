package com.example.rural_education_platform.service.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.UserContextDTO;
import com.example.rural_education_platform.entity.Parent;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.exception.AppException;
import com.example.rural_education_platform.exception.ErrorCode;
import com.example.rural_education_platform.mapper.ParentMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Locale;

public abstract class AbstractRoleAwareService<M extends BaseMapper<T>, T> extends ServiceImpl<M, T> {

    @Autowired(required = false)
    private TeacherMapper teacherMapper;

    @Autowired(required = false)
    private StudentMapper studentMapper;

    @Autowired(required = false)
    private ParentMapper parentMapper;

    protected UserContextDTO currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication == null ? null : authentication.getPrincipal();
        if (principal instanceof UserContextDTO userContextDTO && userContextDTO.getUserId() != null) {
            return userContextDTO;
        }
        throw AppException.unauthorized("Authentication required", ErrorCode.AUTH_REQUIRED);
    }

    protected Teacher requireTeacher() {
        return requireTeacher(currentUser());
    }

    protected Teacher requireTeacher(UserContextDTO userContextDTO) {
        TeacherMapper mapper = requireTeacherMapper();
        Teacher teacher = mapper.selectOne(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getUserId, userContextDTO.getUserId())
                .last("limit 1"));
        if (teacher == null) {
            throw AppException.notFound("教师信息不存在");
        }
        return teacher;
    }

    protected Student requireStudent() {
        return requireStudent(currentUser());
    }

    protected Student requireStudent(UserContextDTO userContextDTO) {
        StudentMapper mapper = requireStudentMapper();
        Student student = mapper.selectOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getUserId, userContextDTO.getUserId())
                .last("limit 1"));
        if (student == null) {
            throw AppException.notFound("学生信息不存在");
        }
        return student;
    }

    protected Parent requireParent() {
        return requireParent(currentUser());
    }

    protected Parent requireParent(UserContextDTO userContextDTO) {
        ParentMapper mapper = requireParentMapper();
        Parent parent = mapper.selectOne(new LambdaQueryWrapper<Parent>()
                .eq(Parent::getUserId, userContextDTO.getUserId())
                .last("limit 1"));
        if (parent == null) {
            throw AppException.notFound("家长信息不存在");
        }
        return parent;
    }

    protected String currentRole() {
        return normalizeRole(currentUser().getRole());
    }

    protected String normalizeRole(String role) {
        return role == null ? "" : role.trim().toLowerCase(Locale.ROOT);
    }

    protected TeacherMapper requireTeacherMapper() {
        if (teacherMapper == null) {
            throw AppException.internal("Teacher mapper is not available");
        }
        return teacherMapper;
    }

    protected StudentMapper requireStudentMapper() {
        if (studentMapper == null) {
            throw AppException.internal("Student mapper is not available");
        }
        return studentMapper;
    }

    protected ParentMapper requireParentMapper() {
        if (parentMapper == null) {
            throw AppException.internal("Parent mapper is not available");
        }
        return parentMapper;
    }
}
