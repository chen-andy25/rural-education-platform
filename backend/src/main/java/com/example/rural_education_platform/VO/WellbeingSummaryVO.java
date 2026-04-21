package com.example.rural_education_platform.VO;

import com.example.rural_education_platform.DTO.PsychologicalAssessmentDTO;
import lombok.Data;
import java.util.List;

@Data
public class WellbeingSummaryVO {
    private Double averageScore;
    private Integer totalAssessments;
    private List<PsychologicalAssessmentDTO> recentAssessments;
}
