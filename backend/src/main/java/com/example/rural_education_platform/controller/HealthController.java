package com.example.rural_education_platform.controller;

import com.example.rural_education_platform.DTO.Result;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.ManagementFactory;
import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/health")
    public ResponseEntity<Result> health() {
        return ResponseEntity.ok(Result.ok(
                Map.of(
                        "service", "rural-education-platform",
                        "status", "UP",
                        "uptime", ManagementFactory.getRuntimeMXBean().getUptime()),
                "OK"));
    }
}
