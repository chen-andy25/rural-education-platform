package com.example.rural_education_platform.controller.teacher;

import com.example.rural_education_platform.dto.CreateAssessmentDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.service.PsychologicalAssessmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/teacher/psychology/assessments")
@PreAuthorize("hasRole('TEACHER')")
public class TeacherPsychologyController {

    @Autowired
    private PsychologicalAssessmentService assessmentService;

    @GetMapping
    public Result getAssessments() {
        return assessmentService.getAssessments();
    }

    @PostMapping
    public Result createAssessment(@RequestBody CreateAssessmentDTO dto) {
        return assessmentService.createAssessment(dto);
    }

    @PutMapping("/{id}")
    public Result updateAssessment(@PathVariable Integer id, @RequestBody CreateAssessmentDTO dto) {
        return assessmentService.updateAssessment(id, dto);
    }
}
