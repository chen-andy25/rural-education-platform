package com.example.rural_education_platform.controller.student;

import com.example.rural_education_platform.DTO.LearningProgressDTO;
import com.example.rural_education_platform.DTO.Result;
import com.example.rural_education_platform.service.LearningProgressService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/student/learning-progress")
public class StudentLearningProgressController {
    @Autowired
    private LearningProgressService learningProgressService;

    /**
     * 获取学习进度列表
     * 
     * @return 学习进度列表
     */
    @GetMapping
    public Result getLearningProgress() {
        // 调用服务层获取当前学生的学习进度
        return learningProgressService.getLearningProgress();
    }
}
