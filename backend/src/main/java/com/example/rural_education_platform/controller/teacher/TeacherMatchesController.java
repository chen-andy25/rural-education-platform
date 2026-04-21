package com.example.rural_education_platform.controller.teacher;

import com.example.rural_education_platform.dto.CreateMatchDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UpdateMatchStatusDTO;
import com.example.rural_education_platform.service.TeacherStudentMatchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/teacher/matches")
@PreAuthorize("hasRole('TEACHER')")
public class TeacherMatchesController {

    @Autowired
    private TeacherStudentMatchService teacherStudentMatchService;

    @GetMapping("/ai")
    public Result getAIRecommendations() {
        return teacherStudentMatchService.getAIRecommendations();
    }

    @GetMapping("/candidates")
    public Result getCandidates(@RequestParam(required = false) String keyword) {
        return teacherStudentMatchService.getMatchCandidates(keyword);
    }

    @GetMapping
    public Result getMatches(@RequestParam(required = false) String status) {
        return teacherStudentMatchService.getMatches(status);
    }

    @PostMapping
    public Result createMatch(@RequestBody CreateMatchDTO createMatchDTO) {
        return teacherStudentMatchService.createMatch(createMatchDTO);
    }

    @PutMapping("/{id}")
    public Result updateMatchStatus(
            @PathVariable Integer id,
            @RequestBody UpdateMatchStatusDTO updateMatchStatusDTO) {
        return teacherStudentMatchService.updateMatchStatus(id, updateMatchStatusDTO);
    }
}
