package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.dto.ResourceDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.entity.TeachingResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

public interface TeachingResourceService extends IService<TeachingResource> {
    Result getTeachingResources(String type, String keyword, Integer page, Integer pageSize, Integer teacherId);

    Result uploadTeachingResources(MultipartFile file, String title, String type, String category, Integer teacherId);

    Result updateTeachingResources(Integer id, ResourceDTO resourceDTO);

    ResponseEntity<Resource> downloadTeachingResources(Integer id);

    Result deleteTeachingResources(Integer id);
}
