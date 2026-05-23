package com.cstudymate.dto.practice;

import com.cstudymate.common.enums.DifficultyEnum;
import com.cstudymate.common.enums.QuestionTypeEnum;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Data;

@Data
public class PracticeGenerateRequest {

    @NotBlank(message = "知识点不能为空")
    private String topic;

    @NotNull(message = "难度不能为空")
    private DifficultyEnum difficulty;

    @NotNull(message = "题量不能为空")
    @Min(value = 1, message = "题量不能少于 1")
    @Max(value = 20, message = "题量不能超过 20")
    private Integer count;

    private List<QuestionTypeEnum> questionTypes;
    private Boolean useAi;
}
