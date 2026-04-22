package com.example.rural_education_platform.controller;

import com.example.rural_education_platform.dto.AIChatRequestDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.service.AICompletionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class AIChatController {

    private final AICompletionService aiCompletionService;

    @PostMapping("/chat")
    public Result chat(@RequestBody AIChatRequestDTO requestDTO) {
        return Result.ok(aiCompletionService.chat(requestDTO));
    }
}
