package com.example.rural_education_platform.controller.teacher;

import com.example.rural_education_platform.dto.LearningProgressDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.service.LearningProgressService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/teacher/learning-progress")
@PreAuthorize("hasRole('TEACHER')")
public class TeacherLearningProgressController {

    @Autowired
    private LearningProgressService learningProgressService;

    @GetMapping("/{studentId}")
    public Result getStudentLearningProgress(@PathVariable Integer studentId) {
        return learningProgressService.getStudentLearningProgress(studentId);
    }

    @PostMapping("/{studentId}")
    public Result saveStudentLearningProgress(
            @PathVariable Integer studentId,
            @RequestBody LearningProgressDTO learningProgressDTO) {
        return learningProgressService.saveStudentLearningProgress(studentId, learningProgressDTO);
    }
}
