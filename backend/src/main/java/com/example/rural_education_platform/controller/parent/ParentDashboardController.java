package com.example.rural_education_platform.controller.parent;

import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.service.ParentDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/parent/dashboard")
@PreAuthorize("hasRole('PARENT')")
public class ParentDashboardController {

    @Autowired
    private ParentDashboardService parentDashboardService;

    @GetMapping
    public Result getDashboardData() {
        return parentDashboardService.getDashboardData();
    }
}
