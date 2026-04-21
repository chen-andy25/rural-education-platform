package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.MatchDTO;
import com.example.rural_education_platform.dto.CreateMatchDTO;
import com.example.rural_education_platform.dto.UpdateMatchStatusDTO;
import com.example.rural_education_platform.vo.AIRecommendationVO;
import com.example.rural_education_platform.entity.TeacherStudentMatch;

import java.util.List;

public interface TeacherStudentMatchService extends IService<TeacherStudentMatch> {
    /**
     * 获取AI推荐的教师
     * 
     * @return AI推荐结果
     */
    Result getAIRecommendations();

    /**
     * 获取当前角色可发起匹配的候选列表
     *
     * @param keyword 搜索关键词
     * @return 候选列表
     */
    Result getMatchCandidates(String keyword);

    /**
     * 获取匹配列表
     * 
     * @param status 匹配状态
     * @return 匹配列表
     */
    Result getMatches(String status);

    /**
     * 创建匹配请求
     * 
     * @param createMatchDTO 创建匹配DTO
     * @return 创建结果
     */
    Result createMatch(CreateMatchDTO createMatchDTO);

    /**
     * 更新匹配状态
     * 
     * @param id                   匹配ID
     * @param updateMatchStatusDTO 更新状态DTO
     * @return 更新结果
     */
    Result updateMatchStatus(Integer id, UpdateMatchStatusDTO updateMatchStatusDTO);

    /**
     * 审批匹配
     * 
     * @param id                   匹配ID
     * @param updateMatchStatusDTO 更新状态DTO
     * @return 审批结果
     */
    Result approveMatch(Integer id, UpdateMatchStatusDTO updateMatchStatusDTO);
}
