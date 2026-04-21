package com.example.rural_education_platform.VO.parent;

import com.example.rural_education_platform.VO.RecentActivityVO;
import lombok.Data;

import java.util.List;

@Data
public class ParentDashboardResponseVO {
    private ParentDashboardStatsVO stats;
    private List<RecentActivityVO> activities;
}
