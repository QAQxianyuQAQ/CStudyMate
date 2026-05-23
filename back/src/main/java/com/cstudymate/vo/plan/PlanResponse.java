package com.cstudymate.vo.plan;

import com.cstudymate.common.enums.PlanModeEnum;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlanResponse {

    private Long planId;
    private Integer version;
    private Integer days;
    private PlanModeEnum generatedBy;
    private String summary;
    private List<String> weakTopics;
    private List<DailyPlanVo> dailyPlans;
    private LocalDateTime createdAt;
}
