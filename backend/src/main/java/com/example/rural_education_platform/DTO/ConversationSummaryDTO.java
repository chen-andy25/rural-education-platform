package com.example.rural_education_platform.dto;

import lombok.Data;

import java.util.Date;

@Data
public class ConversationSummaryDTO {
    private Integer partnerId;
    private Long lastMessageId;
    private String lastMessage;
    private Date lastAt;
    private Integer unreadCount;
}
