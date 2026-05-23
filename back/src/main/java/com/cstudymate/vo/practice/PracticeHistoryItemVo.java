package com.cstudymate.vo.practice;

import com.cstudymate.common.enums.DifficultyEnum;
import com.cstudymate.common.enums.QuestionTypeEnum;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PracticeHistoryItemVo {

    private Long submissionId;
    private String practiceId;
    private String topic;
    private DifficultyEnum difficulty;
    private QuestionTypeEnum questionType;
    private String stem;
    private String answer;

    @JsonProperty("isCorrect")
    private Boolean correct;

    private Integer score;
    private String reason;
    private String improvement;
    private LocalDateTime submittedAt;
}
