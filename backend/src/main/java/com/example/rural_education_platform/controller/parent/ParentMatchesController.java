package com.example.rural_education_platform.controller.parent;

import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UpdateMatchStatusDTO;
import com.example.rural_education_platform.service.TeacherStudentMatchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/parent/matches")
@PreAuthorize("hasRole('PARENT')")
public class ParentMatchesController {

    @Autowired
    private TeacherStudentMatchService teacherStudentMatchService;

    @GetMapping
    public Result getMatches(@RequestParam(required = false) String status) {
        return teacherStudentMatchService.getMatches(status);
    }

    @PatchMapping("/{id}")
    public Result approveMatch(
            @PathVariable Integer id,
            @RequestBody UpdateMatchStatusDTO updateMatchStatusDTO) {
        return teacherStudentMatchService.approveMatch(id, updateMatchStatusDTO);
    }
}
