package com.example.rural_education_platform.controller.admin;

import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.AdminAIConfigUpdateDTO;
import com.example.rural_education_platform.service.AIRecommendationService;
import com.example.rural_education_platform.service.SystemSettingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/ai")
@PreAuthorize("hasRole('ADMIN')")
public class AIController {

    @Autowired
    private AIRecommendationService aiRecommendationService;

    @Autowired
    private SystemSettingService systemSettingService;

    @GetMapping("/recommendations")
    public Result getRecommendations() {
        return aiRecommendationService.getRecommendations();
    }

    @GetMapping("/config")
    public Result getConfig() {
        return systemSettingService.getAiConfig();
    }

    @PutMapping("/config")
    public Result updateConfig(@RequestBody(required = false) AdminAIConfigUpdateDTO dto) {
        return systemSettingService.updateAiConfig(dto);
    }
}
