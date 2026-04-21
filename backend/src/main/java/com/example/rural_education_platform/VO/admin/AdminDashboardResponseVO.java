package com.example.rural_education_platform.VO.admin;

import com.example.rural_education_platform.VO.RecentActivityVO;
import lombok.Data;

import java.util.List;

@Data
public class AdminDashboardResponseVO {
    private AdminDashboardUsersVO users;
    private AdminDashboardMatchesVO matches;
    private List<RecentActivityVO> activities;
}
