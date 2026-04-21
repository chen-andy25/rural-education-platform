package com.example.rural_education_platform.controller.admin;

import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.service.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/chats")
@PreAuthorize("hasRole('ADMIN')")
public class AdminChatController {

    @Autowired
    private MessageService messageService;

    @GetMapping
    public Result getChatList(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String keyword) {
        return messageService.getChatList(role, keyword);
    }

    @GetMapping("/{userId}/messages")
    public Result getUserMessages(@PathVariable Integer userId) {
        return messageService.getUserMessages(userId);
    }
}
