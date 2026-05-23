package com.cstudymate.vo.plan;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DailyPlanVo {

    private Integer dayIndex;
    private String date;
    private String title;
    private List<PlanTaskVo> tasks;
}
