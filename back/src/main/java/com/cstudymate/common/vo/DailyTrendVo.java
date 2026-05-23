package com.cstudymate.common.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DailyTrendVo {

    private String date;
    private Integer questionCount;
    private Double correctRate;
    private Integer studyMinutes;
}
