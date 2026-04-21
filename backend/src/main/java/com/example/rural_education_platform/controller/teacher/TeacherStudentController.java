package com.example.rural_education_platform.controller.teacher;

import com.example.rural_education_platform.DTO.Result;
import com.example.rural_education_platform.DTO.StudentDTO;
import com.example.rural_education_platform.DTO.PsychologicalAssessmentDTO;
import com.example.rural_education_platform.VO.teacher.TeacherStudentRowVO;
import com.example.rural_education_platform.assembler.StudentViewAssembler;
import com.example.rural_education_platform.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/teacher/students")
public class TeacherStudentController {
    @Autowired
    private StudentService studentService;

    @Autowired
    private StudentViewAssembler studentViewAssembler;

    /**
     * 获取学生列表
     * 
     * @param keyword 搜索关键词
     * @return 学生列表
     */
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

    /**
     * 根据ID获取学生信息
     * 
     * @param id 学生ID
     * @return 学生信息
     */
    @GetMapping("/{id}")
    public Result getStudentById(@PathVariable Integer id) {
        return studentService.getStudentById(id);
    }

    /**
     * 更新学生信息
     * 
     * @param id         学生ID
     * @param studentDTO 学生信息DTO
     * @return 更新结果
     */
    @PutMapping("/{id}")
    public Result updateStudent(@PathVariable Integer id, @RequestBody StudentDTO studentDTO) {
        return studentService.updateStudent(id, studentDTO);
    }

    /**
     * 获取学生的心理评估记录
     * 
     * @param id 学生ID
     * @return 评估记录
     */
    @GetMapping("/{id}/assessments")
    public Result getStudentAssessments(@PathVariable Integer id) {
        return studentService.getStudentAssessments(id);
    }
}
