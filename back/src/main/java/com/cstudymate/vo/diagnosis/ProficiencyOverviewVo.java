package com.cstudymate.vo.diagnosis;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProficiencyOverviewVo {

    private Double correctRate;
    private Integer questionCount;
    private Integer correctCount;
    private Double comprehensiveScore;
}
