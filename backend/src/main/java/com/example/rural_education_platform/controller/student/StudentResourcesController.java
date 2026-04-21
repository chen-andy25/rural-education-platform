package com.example.rural_education_platform.controller.student;

import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.service.TeachingResourceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/resources")
@PreAuthorize("hasRole('STUDENT')")
public class StudentResourcesController {

    @Autowired
    private TeachingResourceService teachingResourceService;

    @GetMapping
    public Result getResources(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword) {
        return teachingResourceService.getTeachingResources(type, keyword, null, null, null);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadResource(@PathVariable Integer id) {
        return teachingResourceService.downloadTeachingResources(id);
    }
}
