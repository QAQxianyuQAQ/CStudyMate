package com.cstudymate.vo.dashboard;

import com.cstudymate.common.enums.DifficultyEnum;
import com.cstudymate.common.enums.PlanTaskTypeEnum;
import com.cstudymate.common.enums.TaskStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TodayTaskVo {

    private String taskId;
    private String title;
    private String topic;
    private PlanTaskTypeEnum taskType;
    private DifficultyEnum difficulty;
    private Integer targetCount;
    private Integer completedCount;
    private TaskStatusEnum status;
    private Boolean completable;
}
