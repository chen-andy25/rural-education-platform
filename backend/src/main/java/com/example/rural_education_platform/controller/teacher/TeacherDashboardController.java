package com.example.rural_education_platform.controller.teacher;

import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.service.TeacherDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/teacher/dashboard")
@PreAuthorize("hasRole('TEACHER')")
public class TeacherDashboardController {

    @Autowired
    private TeacherDashboardService teacherDashboardService;

    @GetMapping("/stats")
    public Result getStats() {
        return teacherDashboardService.getStats();
    }

    @GetMapping("/tasks")
    public Result getTasks() {
        return teacherDashboardService.getTasks();
    }

    @GetMapping("/activities")
    public Result getActivities() {
        return teacherDashboardService.getActivities();
    }
}
