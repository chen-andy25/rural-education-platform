package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.entity.User;

public interface TeacherDashboardService extends IService<User> {
    /**
     * 获取统计数据
     * 
     * @return 统计数据
     */
    Result getStats();

    /**
     * 获取任务列表
     * 
     * @return 任务列表
     */
    Result getTasks();

    /**
     * 获取活动列表
     * 
     * @return 活动列表
     */
    Result getActivities();
}
