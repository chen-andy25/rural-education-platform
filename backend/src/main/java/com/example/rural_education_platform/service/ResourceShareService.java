package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.entity.ResourceShare;

import java.util.List;

public interface ResourceShareService extends IService<ResourceShare> {
    Result getMySharedResources();

    Result shareResource(Integer resourceId, List<Integer> studentIds);

    Result shareResourceToMatchedStudents(Integer resourceId);
}
