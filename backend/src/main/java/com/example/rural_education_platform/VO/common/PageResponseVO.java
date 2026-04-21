package com.example.rural_education_platform.VO.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResponseVO<T> {
    private List<T> list;
    private PaginationVO pagination;
}
