package com.example.rural_education_platform.DTO;

import lombok.Data;

import java.util.Date;

@Data
public class MessageDTO {
    private Long id;
    private Integer senderId;
    private Integer receiverId;
    private String message;
    private String type;
    private String status;
    private Date createdAt;
    private UserDTO sender;
    private UserDTO receiver;
}