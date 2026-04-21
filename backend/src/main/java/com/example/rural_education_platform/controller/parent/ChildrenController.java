package com.example.rural_education_platform.controller.parent;

import com.example.rural_education_platform.assembler.PageResponseAssembler;
import com.example.rural_education_platform.assembler.StudentViewAssembler;
import com.example.rural_education_platform.dto.BindChildDTO;
import com.example.rural_education_platform.dto.PageDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.dto.UpdateChildDTO;
import com.example.rural_education_platform.service.ParentChildrenService;
import com.example.rural_education_platform.vo.parent.ParentChildRowVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/parent/children")
@PreAuthorize("hasRole('PARENT')")
public class ChildrenController {

    @Autowired
    private ParentChildrenService parentChildrenService;

    @Autowired
    private PageResponseAssembler pageResponseAssembler;

    @Autowired
    private StudentViewAssembler studentViewAssembler;

    @GetMapping
    public Result getChildren(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        Result result = parentChildrenService.getChildren(keyword, page, pageSize);
        if (Boolean.TRUE.equals(result.getSuccess()) && result.getData() instanceof PageDTO<?> pageDTO) {
            @SuppressWarnings("unchecked")
            PageDTO<StudentDTO> typedPage = (PageDTO<StudentDTO>) pageDTO;
            return result.setDataAndReturn(pageResponseAssembler.toPageResponse(typedPage, studentViewAssembler::toParentChildRow));
        }
        return result;
    }

    @PostMapping("/bind")
    public Result bindChild(@RequestBody BindChildDTO bindChildDTO) {
        return toRowResult(parentChildrenService.bindChild(bindChildDTO));
    }

    @PutMapping("/{studentId}")
    public Result updateChild(@PathVariable Integer studentId, @RequestBody UpdateChildDTO updateChildDTO) {
        return toRowResult(parentChildrenService.updateChild(studentId, updateChildDTO));
    }

    @DeleteMapping("/{studentId}")
    public Result unbindChild(@PathVariable Integer studentId) {
        return parentChildrenService.unbindChild(studentId);
    }

    private Result toRowResult(Result result) {
        if (Boolean.TRUE.equals(result.getSuccess()) && result.getData() instanceof StudentDTO studentDTO) {
            ParentChildRowVO row = studentViewAssembler.toParentChildRow(studentDTO);
            return result.setDataAndReturn(row);
        }
        return result;
    }
}
