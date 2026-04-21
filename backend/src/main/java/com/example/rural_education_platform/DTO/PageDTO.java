package com.example.rural_education_platform.dto;

import lombok.Data;
import java.util.List;

@Data
public class PageDTO<T> {
    private List<T> data;
    private Long total;
    private Integer page;
    private Integer pageSize;

}
