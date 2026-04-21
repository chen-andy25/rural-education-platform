package com.example.rural_education_platform.controller.admin;

import com.example.rural_education_platform.dto.ResourceDTO;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/admin/content/resources")
@PreAuthorize("hasRole('ADMIN')")
public class AdminContentController {

    @Autowired
    private TeachingResourceService teachingResourceService;

    @GetMapping
    public Result getTeachingResources(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) Integer teacherId) {
        return teachingResourceService.getTeachingResources(type, keyword, page, pageSize, teacherId);
    }

    @PostMapping
    public Result uploadTeachingResources(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam("type") String type,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "teacherId", required = false) Integer teacherId) {
        return teachingResourceService.uploadTeachingResources(file, title, type, category, teacherId);
    }

    @PutMapping("/{id}")
    public Result updateTeacherResources(@PathVariable Integer id, @RequestBody ResourceDTO resourceDTO) {
        return teachingResourceService.updateTeachingResources(id, resourceDTO);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadTeachingResources(@PathVariable Integer id) {
        return teachingResourceService.downloadTeachingResources(id);
    }

    @DeleteMapping("/{id}")
    public Result deleteTeachingResources(@PathVariable Integer id) {
        return teachingResourceService.deleteTeachingResources(id);
    }
}
