package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.ResourceDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UserContextDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.config.FileUploadProperties;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.TeachingResource;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.TeachingResourceMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.FileStorageService;
import com.example.rural_education_platform.service.TeachingResourceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TeachingResourceServiceImpl extends ServiceImpl<TeachingResourceMapper, TeachingResource> implements TeachingResourceService {

    @Autowired
    private TeachingResourceMapper teachingResourceMapper;

    @Autowired
    private FileUploadProperties fileUploadProperties;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private FileStorageService fileStorageService;

    @Override
    public Result getTeachingResources(String type, String keyword, Integer page, Integer pageSize, Integer teacherId) {
        QueryWrapper<TeachingResource> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(StringUtils.hasText(type), "type", type)
                .eq(teacherId != null, "teacher_id", teacherId)
                .orderByDesc("created_at");

        if (StringUtils.hasText(keyword)) {
            queryWrapper.and(wrapper -> wrapper
                    .like("title", keyword.trim())
                    .or()
                    .like("category", keyword.trim()));
        }

        if (page != null && pageSize != null && page > 0 && pageSize > 0) {
            Page<TeachingResource> resourcePage = new Page<>(page, pageSize);
            IPage<TeachingResource> resultPage = teachingResourceMapper.selectPage(resourcePage, queryWrapper);
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("list", toResourceDTOList(resultPage.getRecords()));
            payload.put("pagination", Map.of(
                    "page", resultPage.getCurrent(),
                    "pageSize", resultPage.getSize(),
                    "total", resultPage.getTotal()));
            return Result.ok(payload);
        }

        return Result.ok(toResourceDTOList(teachingResourceMapper.selectList(queryWrapper)));
    }

    @Override
    @Transactional
    public Result uploadTeachingResources(MultipartFile file, String title, String type, String category, Integer teacherId) {
        Result validation = validateFile(file);
        if (!validation.getSuccess()) {
            return validation;
        }

        Integer resolvedTeacherId = resolveTeacherId(teacherId);
        if (resolvedTeacherId == null) {
            return Result.fail("归属教师不存在");
        }

        String fileName = file.getOriginalFilename();
        String relativePath = fileStorageService.store(file, "resource");

        TeachingResource teachingResource = new TeachingResource();
        teachingResource.setTeacherId(resolvedTeacherId);
        teachingResource.setTitle(StringUtils.hasText(title) ? title.trim() : fileName);
        teachingResource.setType(StringUtils.hasText(type) ? type.trim() : "文档");
        teachingResource.setCategory(StringUtils.hasText(category) ? category.trim() : null);
        teachingResource.setFilePath(relativePath);
        teachingResource.setFileSize((int) file.getSize());
        teachingResource.setCreatedAt(new Date());
        teachingResourceMapper.insert(teachingResource);

        return Result.ok(toResourceDTO(teachingResourceMapper.selectById(teachingResource.getId())));
    }

    @Override
    @Transactional
    public Result updateTeachingResources(Integer id, ResourceDTO resourceDTO) {
        TeachingResource teachingResource = teachingResourceMapper.selectById(id);
        if (teachingResource == null) {
            return Result.fail("资源不存在");
        }

        if (resourceDTO == null) {
            return Result.fail("更新内容不能为空");
        }
        if (StringUtils.hasText(resourceDTO.getTitle())) {
            teachingResource.setTitle(resourceDTO.getTitle().trim());
        }
        if (StringUtils.hasText(resourceDTO.getType())) {
            teachingResource.setType(resourceDTO.getType().trim());
        }
        if (resourceDTO.getCategory() != null) {
            teachingResource.setCategory(StringUtils.hasText(resourceDTO.getCategory()) ? resourceDTO.getCategory().trim() : null);
        }
        if (resourceDTO.getTeacherId() != null) {
            Teacher teacher = teacherMapper.selectById(resourceDTO.getTeacherId());
            if (teacher == null) {
                return Result.fail("归属教师不存在");
            }
            teachingResource.setTeacherId(teacher.getId());
        }

        teachingResourceMapper.updateById(teachingResource);
        return Result.ok(toResourceDTO(teachingResourceMapper.selectById(id)));
    }

    @Override
    public ResponseEntity<Resource> downloadTeachingResources(Integer id) {
        TeachingResource teachingResource = teachingResourceMapper.selectById(id);
        if (teachingResource == null) {
            return ResponseEntity.notFound().build();
        }
        return fileStorageService.download(teachingResource.getFilePath(), null);
    }

    @Override
    @Transactional
    public Result deleteTeachingResources(Integer id) {
        TeachingResource teachingResource = teachingResourceMapper.selectById(id);
        if (teachingResource == null) {
            return Result.fail("该文件不存在");
        }

        teachingResourceMapper.deleteById(id);
        fileStorageService.deleteIfExists(teachingResource.getFilePath());

        return Result.ok();
    }

    private Result validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.fail("上传文件为空");
        }
        if (file.getSize() > fileUploadProperties.getMaxSize()) {
            return Result.fail("文件超过大小限制");
        }

        String contentType = file.getContentType();
        List<String> allowFiles = Arrays.asList(fileUploadProperties.getAllowedTypes());
        if (contentType != null && !allowFiles.contains(contentType)) {
            return Result.fail("不支持该文件类型上传");
        }
        return Result.ok();
    }

    private Integer resolveTeacherId(Integer teacherId) {
        UserContextDTO currentUser = currentUser();
        if (currentUser == null) {
            return null;
        }

        if ("admin".equalsIgnoreCase(currentUser.getRole())) {
            if (teacherId == null) {
                return null;
            }
            Teacher teacher = teacherMapper.selectById(teacherId);
            return teacher == null ? null : teacher.getId();
        }

        Teacher teacher = teacherMapper.selectOne(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getUserId, currentUser.getUserId())
                .last("limit 1"));
        return teacher == null ? null : teacher.getId();
    }

    private List<ResourceDTO> toResourceDTOList(List<TeachingResource> resources) {
        List<ResourceDTO> dtoList = new ArrayList<>();
        for (TeachingResource resource : resources) {
            dtoList.add(toResourceDTO(resource));
        }
        return dtoList;
    }

    private ResourceDTO toResourceDTO(TeachingResource resource) {
        if (resource == null) {
            return null;
        }
        ResourceDTO dto = new ResourceDTO();
        BeanUtil.copyProperties(resource, dto);

        Teacher teacher = teacherMapper.selectById(resource.getTeacherId());
        if (teacher != null) {
            com.example.rural_education_platform.dto.TeacherDTO teacherDTO = new com.example.rural_education_platform.dto.TeacherDTO();
            BeanUtil.copyProperties(teacher, teacherDTO);
            User teacherUser = userMapper.selectById(teacher.getUserId());
            if (teacherUser != null) {
                UserDTO userDTO = new UserDTO();
                BeanUtil.copyProperties(teacherUser, userDTO);
                teacherDTO.setUser(userDTO);
            }
            dto.setTeacher(teacherDTO);
        }
        return dto;
    }

    private UserContextDTO currentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication() == null
                ? null
                : SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return principal instanceof UserContextDTO userContextDTO ? userContextDTO : null;
    }
}
