package com.example.rural_education_platform.controller.admin;

import com.example.rural_education_platform.DTO.Result;
import com.example.rural_education_platform.service.SystemSettingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/admin/settings")
public class SettingController {

    @Autowired
    private SystemSettingService systemSettingService;

    @GetMapping
    public Result getSettings() {
        return systemSettingService.getSettings();
    }

    @PutMapping
    public Result updateSettings(@RequestBody Map<String, Object> settings) {
        return systemSettingService.updateSettings(settings);
    }
}
