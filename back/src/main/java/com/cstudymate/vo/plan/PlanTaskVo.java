package com.cstudymate.vo.plan;

import com.cstudymate.common.enums.DifficultyEnum;
import com.cstudymate.common.enums.PlanTaskTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlanTaskVo {

    private String taskId;
    private PlanTaskTypeEnum type;
    private String title;
    private String topic;
    private DifficultyEnum difficulty;
    private Integer targetCount;
    private Integer estimatedMinutes;
    private Boolean completed;
}
