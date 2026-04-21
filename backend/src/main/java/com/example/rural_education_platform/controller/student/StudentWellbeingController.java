package com.example.rural_education_platform.controller.student;

import com.example.rural_education_platform.dto.CreateAssessmentDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.service.PsychologicalAssessmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/wellbeing")
@PreAuthorize("hasRole('STUDENT')")
public class StudentWellbeingController {

    @Autowired
    private PsychologicalAssessmentService psychologicalAssessmentService;

    @GetMapping("/summary")
    public Result getWellbeingSummary() {
        return psychologicalAssessmentService.getWellbeingSummary();
    }

    @GetMapping("/assessments")
    public Result getAssessments() {
        return psychologicalAssessmentService.getCurrentStudentAssessments();
    }

    @PostMapping("/assessment")
    public Result submitAssessment(@RequestBody CreateAssessmentDTO dto) {
        return psychologicalAssessmentService.submitAssessment(dto);
    }
}
