package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.ResourceDTO;
import com.example.rural_education_platform.dto.ResourceShareDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.dto.UserContextDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.entity.ResourceShare;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.entity.TeachingResource;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.mapper.ResourceShareMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.mapper.TeachingResourceMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.ResourceShareService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class ResourceShareServiceImpl extends ServiceImpl<ResourceShareMapper, ResourceShare>
        implements ResourceShareService {

    @Autowired
    private ResourceShareMapper resourceShareMapper;

    @Autowired
    private TeachingResourceMapper teachingResourceMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherStudentMatchMapper teacherStudentMatchMapper;

    @Autowired
    private UserMapper userMapper;

    @Override
    public Result getMySharedResources() {
        UserContextDTO currentUser = currentUser();
        Student student = requireStudent(currentUser);

        List<ResourceShareDTO> dtoList = new ArrayList<>();
        List<ResourceShare> shares = resourceShareMapper.selectList(
                new LambdaQueryWrapper<ResourceShare>()
                        .eq(ResourceShare::getStudentId, student.getId())
                        .orderByDesc(ResourceShare::getSharedAt)
                        .orderByDesc(ResourceShare::getId));
        for (ResourceShare share : shares) {
            dtoList.add(toDTO(share));
        }
        return Result.ok(dtoList);
    }

    @Override
    @Transactional
    public Result shareResource(Integer resourceId, List<Integer> studentIds) {
        if (studentIds == null || studentIds.isEmpty()) {
            return Result.fail("请选择要分享的学生");
        }

        Teacher teacher = requireTeacher(currentUser());
        TeachingResource resource = requireOwnedResource(resourceId, teacher.getId());
        Set<Integer> allowedStudentIds = matchedStudentIds(teacher.getId());

        List<ResourceShareDTO> results = new ArrayList<>();
        for (Integer studentId : new LinkedHashSet<>(studentIds)) {
            if (studentId == null || !allowedStudentIds.contains(studentId)) {
                return Result.fail("存在未与当前教师匹配的学生，无法分享");
            }
            ResourceShare share = upsertShare(resource, studentId);
            results.add(toDTO(share));
        }
        return Result.ok(results);
    }

    @Override
    @Transactional
    public Result shareResourceToMatchedStudents(Integer resourceId) {
        Teacher teacher = requireTeacher(currentUser());
        TeachingResource resource = requireOwnedResource(resourceId, teacher.getId());
        Set<Integer> matchedStudentIds = matchedStudentIds(teacher.getId());
        if (matchedStudentIds.isEmpty()) {
            return Result.ok(new ArrayList<>(), "暂无已匹配学生");
        }

        List<ResourceShareDTO> results = new ArrayList<>();
        for (Integer studentId : matchedStudentIds) {
            ResourceShare share = upsertShare(resource, studentId);
            results.add(toDTO(share));
        }
        return Result.ok(results);
    }

    private ResourceShare upsertShare(TeachingResource resource, Integer studentId) {
        UserContextDTO currentUser = currentUser();
        ResourceShare share = resourceShareMapper.selectOne(
                new LambdaQueryWrapper<ResourceShare>()
                        .eq(ResourceShare::getResourceId, resource.getId())
                        .eq(ResourceShare::getStudentId, studentId)
                        .last("limit 1"));

        if (share == null) {
            share = new ResourceShare();
            share.setResourceId(resource.getId());
            share.setStudentId(studentId);
            share.setSharedBy(currentUser.getUserId());
            share.setSharedAt(new Date());
            resourceShareMapper.insert(share);
        } else {
            share.setSharedBy(currentUser.getUserId());
            share.setSharedAt(new Date());
            resourceShareMapper.updateById(share);
        }

        return resourceShareMapper.selectById(share.getId());
    }

    private Set<Integer> matchedStudentIds(Integer teacherId) {
        Set<Integer> studentIds = new LinkedHashSet<>();
        List<TeacherStudentMatch> matches = teacherStudentMatchMapper.selectList(
                new LambdaQueryWrapper<TeacherStudentMatch>()
                        .eq(TeacherStudentMatch::getTeacherId, teacherId)
                        .eq(TeacherStudentMatch::getStatus, "matched"));
        for (TeacherStudentMatch match : matches) {
            studentIds.add(match.getStudentId());
        }
        return studentIds;
    }

    private TeachingResource requireOwnedResource(Integer resourceId, Integer teacherId) {
        TeachingResource resource = teachingResourceMapper.selectById(resourceId);
        if (resource == null || !teacherId.equals(resource.getTeacherId())) {
            throw new IllegalStateException("资源不存在或无权分享");
        }
        return resource;
    }

    private ResourceShareDTO toDTO(ResourceShare share) {
        ResourceShareDTO dto = new ResourceShareDTO();
        BeanUtil.copyProperties(share, dto);

        TeachingResource resource = teachingResourceMapper.selectById(share.getResourceId());
        if (resource != null) {
            ResourceDTO resourceDTO = new ResourceDTO();
            BeanUtil.copyProperties(resource, resourceDTO);
            Teacher teacher = teacherMapper.selectById(resource.getTeacherId());
            if (teacher != null) {
                com.example.rural_education_platform.dto.TeacherDTO teacherDTO = new com.example.rural_education_platform.dto.TeacherDTO();
                BeanUtil.copyProperties(teacher, teacherDTO);
                User teacherUser = userMapper.selectById(teacher.getUserId());
                if (teacherUser != null) {
                    UserDTO teacherUserDTO = new UserDTO();
                    BeanUtil.copyProperties(teacherUser, teacherUserDTO);
                    teacherDTO.setUser(teacherUserDTO);
                }
                resourceDTO.setTeacher(teacherDTO);
            }
            dto.setResource(resourceDTO);
        }

        Student student = studentMapper.selectById(share.getStudentId());
        if (student != null) {
            StudentDTO studentDTO = new StudentDTO();
            BeanUtil.copyProperties(student, studentDTO);
            User studentUser = userMapper.selectById(student.getUserId());
            if (studentUser != null) {
                UserDTO userDTO = new UserDTO();
                BeanUtil.copyProperties(studentUser, userDTO);
                studentDTO.setUser(userDTO);
            }
            dto.setStudent(studentDTO);
        }

        User sharedBy = userMapper.selectById(share.getSharedBy());
        if (sharedBy != null) {
            UserDTO sharedByDTO = new UserDTO();
            BeanUtil.copyProperties(sharedBy, sharedByDTO);
            dto.setSharedByUser(sharedByDTO);
        }

        return dto;
    }

    private UserContextDTO currentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication() == null
                ? null
                : SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return principal instanceof UserContextDTO userContextDTO ? userContextDTO : null;
    }

    private Teacher requireTeacher(UserContextDTO currentUser) {
        Teacher teacher = teacherMapper.selectOne(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getUserId, currentUser.getUserId())
                .last("limit 1"));
        if (teacher == null) {
            throw new IllegalStateException("教师信息不存在");
        }
        return teacher;
    }

    private Student requireStudent(UserContextDTO currentUser) {
        Student student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getUserId, currentUser.getUserId())
                .last("limit 1"));
        if (student == null) {
            throw new IllegalStateException("学生信息不存在");
        }
        return student;
    }
}
