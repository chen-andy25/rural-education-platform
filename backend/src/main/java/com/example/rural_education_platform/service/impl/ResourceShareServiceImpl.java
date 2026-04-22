package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.rural_education_platform.constant.MatchStatusConstants;
import com.example.rural_education_platform.dto.ResourceDTO;
import com.example.rural_education_platform.dto.ResourceShareDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.entity.ResourceShare;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.entity.TeachingResource;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.exception.AppException;
import com.example.rural_education_platform.mapper.ResourceShareMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.mapper.TeachingResourceMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.DashboardRefreshService;
import com.example.rural_education_platform.service.ResourceShareService;
import com.example.rural_education_platform.service.support.AbstractRoleAwareService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class ResourceShareServiceImpl extends AbstractRoleAwareService<ResourceShareMapper, ResourceShare>
        implements ResourceShareService {

    private static final List<String> RESOURCE_REFRESH_SCOPES = List.of("dashboard", "resources");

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

    @Autowired
    private DashboardRefreshService dashboardRefreshService;

    @Override
    @Transactional(readOnly = true)
    public Result getMySharedResources() {
        Integer studentId = requireStudent().getId();
        List<ResourceShareDTO> dtoList = new ArrayList<>();
        List<ResourceShare> shares = resourceShareMapper.selectList(
                new LambdaQueryWrapper<ResourceShare>()
                        .eq(ResourceShare::getStudentId, studentId)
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
            throw AppException.badRequest("请选择要分享的学生");
        }

        Teacher teacher = requireTeacher();
        TeachingResource resource = requireOwnedResource(resourceId, teacher.getId());
        Set<Integer> allowedStudentIds = activeStudentIds(teacher.getId());

        List<ResourceShareDTO> results = new ArrayList<>();
        LinkedHashSet<Integer> targetStudentIds = new LinkedHashSet<>(studentIds);
        for (Integer studentId : targetStudentIds) {
            if (studentId == null || !allowedStudentIds.contains(studentId)) {
                throw AppException.forbidden("存在未与当前教师建立有效关系的学生，无法分享");
            }
            results.add(toDTO(upsertShare(resource, studentId)));
        }
        dashboardRefreshService.refreshForTeacherAndStudents(teacher.getId(), targetStudentIds, RESOURCE_REFRESH_SCOPES);
        return Result.ok(results);
    }

    @Override
    @Transactional
    public Result shareResourceToMatchedStudents(Integer resourceId) {
        Teacher teacher = requireTeacher();
        TeachingResource resource = requireOwnedResource(resourceId, teacher.getId());
        Set<Integer> activeStudentIds = activeStudentIds(teacher.getId());
        if (activeStudentIds.isEmpty()) {
            return Result.ok(new ArrayList<>(), "暂无有效关系学生");
        }

        List<ResourceShareDTO> results = new ArrayList<>();
        for (Integer studentId : activeStudentIds) {
            results.add(toDTO(upsertShare(resource, studentId)));
        }
        dashboardRefreshService.refreshForTeacherAndStudents(teacher.getId(), activeStudentIds, RESOURCE_REFRESH_SCOPES);
        return Result.ok(results);
    }

    private ResourceShare upsertShare(TeachingResource resource, Integer studentId) {
        Integer currentUserId = currentUser().getUserId();
        ResourceShare share = resourceShareMapper.selectOne(
                new LambdaQueryWrapper<ResourceShare>()
                        .eq(ResourceShare::getResourceId, resource.getId())
                        .eq(ResourceShare::getStudentId, studentId)
                        .last("limit 1"));

        if (share == null) {
            share = new ResourceShare();
            share.setResourceId(resource.getId());
            share.setStudentId(studentId);
            share.setSharedBy(currentUserId);
            share.setSharedAt(new Date());
            resourceShareMapper.insert(share);
        } else {
            share.setSharedBy(currentUserId);
            share.setSharedAt(new Date());
            resourceShareMapper.updateById(share);
        }

        return resourceShareMapper.selectById(share.getId());
    }

    private Set<Integer> activeStudentIds(Integer teacherId) {
        Set<Integer> studentIds = new LinkedHashSet<>();
        List<TeacherStudentMatch> matches = teacherStudentMatchMapper.selectList(
                new LambdaQueryWrapper<TeacherStudentMatch>()
                        .eq(TeacherStudentMatch::getTeacherId, teacherId)
                        .in(TeacherStudentMatch::getStatus, MatchStatusConstants.ACTIVE_STATUSES));
        for (TeacherStudentMatch match : matches) {
            studentIds.add(match.getStudentId());
        }
        return studentIds;
    }

    private TeachingResource requireOwnedResource(Integer resourceId, Integer teacherId) {
        TeachingResource resource = teachingResourceMapper.selectById(resourceId);
        if (resource == null || !teacherId.equals(resource.getTeacherId())) {
            throw AppException.notFound("资源不存在或无权分享");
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
}
