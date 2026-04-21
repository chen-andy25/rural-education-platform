package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.entity.Student;

public interface StudentService extends IService<Student> {
    /**
     * 获取学生列表
     * 
     * @param keyword 搜索关键词
     * @return 学生列表
     */
    Result getStudents(String keyword);

    /**
     * 根据ID获取学生信息
     * 
     * @param id 学生ID
     * @return 学生信息
     */
    Result getStudentById(Integer id);

    /**
     * 更新学生信息
     * 
     * @param id         学生ID
     * @param studentDTO 学生信息DTO
     * @return 更新结果
     */
    Result updateStudent(Integer id, StudentDTO studentDTO);

    /**
     * 获取学生的心理评估记录
     * 
     * @param id 学生ID
     * @return 评估记录
     */
    Result getStudentAssessments(Integer id);
}
