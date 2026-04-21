package com.example.rural_education_platform.vo;

import lombok.Data;
import java.util.List;

@Data
public class DashboardVO {
    private List<StatsCardVO> stats;
    private List<RecentActivityVO> activities;
}
