package com.example.rural_education_platform.dto;

import lombok.Data;

import java.util.List;

@Data
public class ResourceShareRequestDTO {
    private List<Integer> studentIds;
}
