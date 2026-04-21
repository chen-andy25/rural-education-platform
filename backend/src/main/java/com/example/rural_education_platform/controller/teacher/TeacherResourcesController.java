package com.example.rural_education_platform.controller.teacher;

import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.service.TeachingResourceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/teacher/resources")
@PreAuthorize("hasRole('TEACHER')")
public class TeacherResourcesController {

    @Autowired
    private TeachingResourceService teachingResourceService;

    @GetMapping
    public Result getResources(@RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword) {
        return teachingResourceService.getTeachingResources(type, keyword, null, null, null);
    }

    @PostMapping
    public Result uploadResource(@RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam("type") String type,
            @RequestParam("category") String category) {
        return teachingResourceService.uploadTeachingResources(file, title, type, category, null);
    }

    @DeleteMapping("/{id}")
    public Result deleteResource(@PathVariable Integer id) {
        return teachingResourceService.deleteTeachingResources(id);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadResource(@PathVariable Integer id) {
        return teachingResourceService.downloadTeachingResources(id);
    }
}
