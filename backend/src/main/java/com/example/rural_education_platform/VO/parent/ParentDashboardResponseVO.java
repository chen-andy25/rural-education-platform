package com.example.rural_education_platform.vo.parent;

import com.example.rural_education_platform.vo.RecentActivityVO;
import lombok.Data;

import java.util.List;

@Data
public class ParentDashboardResponseVO {
    private ParentDashboardStatsVO stats;
    private List<RecentActivityVO> activities;
}
