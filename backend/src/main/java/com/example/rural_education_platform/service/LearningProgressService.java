package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.dto.LearningProgressDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.entity.LearningProgress;

public interface LearningProgressService extends IService<LearningProgress> {
    /**
     * 获取学习进度（学生端）
     * 
     * @return 学习进度列表
     */
    Result getLearningProgress();

    /**
     * 教师端获取指定学生的学习进度
     *
     * @param studentId 学生ID
     * @return 学习进度列表
     */
    Result getStudentLearningProgress(Integer studentId);

    /**
     * 教师端新增或更新学习进度
     *
     * @param studentId 学生ID
     * @param learningProgressDTO 进度数据
     * @return 保存后的记录
     */
    Result saveStudentLearningProgress(Integer studentId, LearningProgressDTO learningProgressDTO);
}
