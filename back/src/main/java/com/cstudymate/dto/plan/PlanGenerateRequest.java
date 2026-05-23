package com.cstudymate.dto.plan;

import com.cstudymate.common.enums.PlanModeEnum;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Data;

@Data
public class PlanGenerateRequest {

    @NotNull(message = "学习计划天数不能为空")
    @Min(value = 3, message = "学习计划不能少于 3 天")
    @Max(value = 7, message = "学习计划不能超过 7 天")
    private Integer days;

    private List<String> focusTopics;

    @NotNull(message = "生成模式不能为空")
    private PlanModeEnum mode;
}
