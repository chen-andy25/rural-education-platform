package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.entity.User;

public interface AdminDashboardService extends IService<User> {
    /**
     * 获取仪表板数据
     * 
     * @return 仪表板数据
     */
    Result getDashboardData();
}
