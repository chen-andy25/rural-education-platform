package com.example.rural_education_platform.controller.teacher;

import com.example.rural_education_platform.assembler.StudentViewAssembler;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.service.StudentService;
import com.example.rural_education_platform.vo.teacher.TeacherStudentRowVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/teacher/students")
@PreAuthorize("hasRole('TEACHER')")
public class TeacherStudentController {

    @Autowired
    private StudentService studentService;

    @Autowired
    private StudentViewAssembler studentViewAssembler;

    @GetMapping
    public Result getStudents(@RequestParam(required = false) String keyword) {
        Result result = studentService.getStudents(keyword);
        if (Boolean.TRUE.equals(result.getSuccess()) && result.getData() instanceof List<?> rawList) {
            List<TeacherStudentRowVO> rows = new ArrayList<>();
            for (Object item : rawList) {
                if (item instanceof StudentDTO studentDTO) {
                    rows.add(studentViewAssembler.toTeacherStudentRow(studentDTO));
                }
            }
            return result.setDataAndReturn(rows);
        }
        return result;
    }

    @GetMapping("/{id}")
    public Result getStudentById(@PathVariable Integer id) {
        return studentService.getStudentById(id);
    }

    @PutMapping("/{id}")
    public Result updateStudent(@PathVariable Integer id, @RequestBody StudentDTO studentDTO) {
        return studentService.updateStudent(id, studentDTO);
    }

    @GetMapping("/{id}/assessments")
    public Result getStudentAssessments(@PathVariable Integer id) {
        return studentService.getStudentAssessments(id);
    }
}
