package com.example.rural_education_platform.vo;

import com.example.rural_education_platform.dto.PsychologicalAssessmentDTO;
import lombok.Data;
import java.util.List;

@Data
public class WellbeingSummaryVO {
    private Double averageScore;
    private Integer totalAssessments;
    private List<PsychologicalAssessmentDTO> recentAssessments;
}
