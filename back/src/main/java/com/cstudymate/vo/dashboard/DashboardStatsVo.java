package com.cstudymate.vo.dashboard;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsVo {

    private Integer totalQuestions;
    private Integer totalPractices;
    private Double correctRate;
    private Integer studyDays;
    private Double comprehensiveScore;
}
