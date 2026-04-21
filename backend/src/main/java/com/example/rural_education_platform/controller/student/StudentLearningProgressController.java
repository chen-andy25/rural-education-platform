package com.example.rural_education_platform.controller.student;

import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.service.LearningProgressService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/student/learning-progress")
@PreAuthorize("hasRole('STUDENT')")
public class StudentLearningProgressController {

    @Autowired
    private LearningProgressService learningProgressService;

    @GetMapping
    public Result getLearningProgress() {
        return learningProgressService.getLearningProgress();
    }
}
