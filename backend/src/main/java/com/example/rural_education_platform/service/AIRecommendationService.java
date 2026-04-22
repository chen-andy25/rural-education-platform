package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.entity.AIRecommendation;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.vo.AIRecommendationVO;

import java.util.List;

public interface AIRecommendationService extends IService<AIRecommendation> {
    /**
     * 获取AI推荐
     * 
     * @return AI推荐列表
     */
    Result getRecommendations();

    List<AIRecommendationVO> getRecommendationsForStudent(Student student);

    List<AIRecommendationVO> getRecommendationsForTeacher(Teacher teacher);
}
