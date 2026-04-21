package com.example.rural_education_platform.controller.admin;

import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.service.AIRecommendationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/ai")
@PreAuthorize("hasRole('ADMIN')")
public class AIController {

    @Autowired
    private AIRecommendationService aiRecommendationService;

    @GetMapping("/recommendations")
    public Result getRecommendations() {
        return aiRecommendationService.getRecommendations();
    }
}
