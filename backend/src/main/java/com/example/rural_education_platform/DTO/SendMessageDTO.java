package com.example.rural_education_platform.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SendMessageDTO {
    @NotNull(message = "receiverId is required")
    private Integer receiverId;
    @NotBlank(message = "message is required")
    private String message;
    private String type;
}
