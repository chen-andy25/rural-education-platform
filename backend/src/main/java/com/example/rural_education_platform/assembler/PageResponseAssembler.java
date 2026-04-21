package com.example.rural_education_platform.assembler;

import com.example.rural_education_platform.dto.PageDTO;
import com.example.rural_education_platform.vo.common.PageResponseVO;
import com.example.rural_education_platform.vo.common.PaginationVO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

@Component
public class PageResponseAssembler {

    public <S, T> PageResponseVO<T> toPageResponse(PageDTO<S> pageDTO, Function<S, T> mapper) {
        List<T> rows = new ArrayList<>();
        if (pageDTO != null && pageDTO.getData() != null) {
            for (S item : pageDTO.getData()) {
                rows.add(mapper.apply(item));
            }
        }

        PaginationVO pagination = new PaginationVO(
                pageDTO != null && pageDTO.getPage() != null && pageDTO.getPage() > 0 ? pageDTO.getPage() : 1,
                pageDTO != null && pageDTO.getPageSize() != null && pageDTO.getPageSize() > 0 ? pageDTO.getPageSize() : 10,
                pageDTO != null && pageDTO.getTotal() != null ? pageDTO.getTotal() : 0L);
        return new PageResponseVO<>(rows, pagination);
    }
}
