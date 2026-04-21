package com.example.rural_education_platform.vo.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaginationVO {
    private Integer page;
    private Integer pageSize;
    private Long total;
}
