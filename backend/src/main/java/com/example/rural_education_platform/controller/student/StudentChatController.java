package com.example.rural_education_platform.controller.student;

import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.SendMessageDTO;
import com.example.rural_education_platform.service.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/student/chat")
@PreAuthorize("hasRole('STUDENT')")
public class StudentChatController {

    @Autowired
    private MessageService messageService;

    @GetMapping("/list")
    public Result getChatList(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String keyword) {
        return messageService.getChatList(role, keyword);
    }

    @GetMapping("/targets")
    public Result getChatTargets(
            @RequestParam(required = false) String roles,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer limit) {
        return messageService.getChatTargets(roles, keyword, limit);
    }

    @GetMapping("/messages/{id}")
    public Result getUserMessages(@PathVariable Integer id) {
        return messageService.getUserMessages(id);
    }

    @PostMapping("/send")
    public Result sendMessage(@RequestBody SendMessageDTO sendMessageDTO) {
        return messageService.sendMessage(sendMessageDTO);
    }
}
