package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.dto.CreateAssessmentDTO;
import com.example.rural_education_platform.dto.PsychologicalAssessmentDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.entity.PsychologicalAssessment;

import java.util.List;

public interface PsychologicalAssessmentService extends IService<PsychologicalAssessment> {
    /**
     * 获取评估记录列表（教师端）
     * 
     * @return 评估记录列表
     */
    Result getAssessments();

    /**
     * 创建评估记录（教师端）
     * 
     * @param dto 创建评估的请求参数
     * @return 创建的评估记录
     */
    Result createAssessment(CreateAssessmentDTO dto);

    /**
     * 更新评估记录（教师端）
     * 
     * @param id  评估记录ID
     * @param dto 更新评估的请求参数
     * @return 更新后的评估记录
     */
    Result updateAssessment(Integer id, CreateAssessmentDTO dto);

    /**
     * 获取心理健康摘要（学生端）
     * 
     * @return 心理健康摘要数据
     */
    Result getWellbeingSummary();

    /**
     * 获取当前学生的评估记录
     *
     * @return 评估记录列表
     */
    Result getCurrentStudentAssessments();

    /**
     * 提交评估记录（学生端）
     * 
     * @param dto 提交评估的请求参数
     * @return 创建的评估记录
     */
    Result submitAssessment(CreateAssessmentDTO dto);

    /**
     * 获取心理数据（家长端）
     * 
     * @return 心理数据摘要
     */
    Result getPsychologyData();
}
