package com.example.rural_education_platform.controller.parent;

import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.service.ParentAssessmentViewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/parent/psychology")
@PreAuthorize("hasRole('PARENT')")
public class ParentPsychologyController {

    @Autowired
    private ParentAssessmentViewService parentAssessmentViewService;

    @GetMapping
    public Result getPsychologyData() {
        return parentAssessmentViewService.getPsychologyRecords();
    }
}
