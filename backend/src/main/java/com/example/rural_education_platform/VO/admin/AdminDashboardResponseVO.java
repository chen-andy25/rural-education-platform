package com.example.rural_education_platform.vo.admin;

import com.example.rural_education_platform.vo.RecentActivityVO;
import lombok.Data;

import java.util.List;

@Data
public class AdminDashboardResponseVO {
    private AdminDashboardUsersVO users;
    private AdminDashboardMatchesVO matches;
    private List<RecentActivityVO> activities;
}
