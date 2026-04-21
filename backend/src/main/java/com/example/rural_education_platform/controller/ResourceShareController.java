package com.example.rural_education_platform.controller;

import com.example.rural_education_platform.DTO.ResourceShareRequestDTO;
import com.example.rural_education_platform.DTO.Result;
import com.example.rural_education_platform.service.ResourceShareService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/resource-shares")
public class ResourceShareController {

    @Autowired
    private ResourceShareService resourceShareService;

    @GetMapping("/my")
    public Result getMySharedResources() {
        return resourceShareService.getMySharedResources();
    }

    @PostMapping("/resource/{resourceId}")
    public Result shareResource(
            @PathVariable Integer resourceId,
            @RequestBody ResourceShareRequestDTO requestDTO) {
        return resourceShareService.shareResource(resourceId, requestDTO == null ? null : requestDTO.getStudentIds());
    }

    @PostMapping("/resource/{resourceId}/to-matched")
    public Result shareResourceToMatchedStudents(@PathVariable Integer resourceId) {
        return resourceShareService.shareResourceToMatchedStudents(resourceId);
    }
}
