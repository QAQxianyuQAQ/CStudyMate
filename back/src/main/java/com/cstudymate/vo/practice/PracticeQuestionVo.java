package com.cstudymate.vo.practice;

import com.cstudymate.common.enums.DifficultyEnum;
import com.cstudymate.common.enums.QuestionTypeEnum;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PracticeQuestionVo {

    private String practiceId;
    private String topic;
    private DifficultyEnum difficulty;
    private QuestionTypeEnum questionType;
    private String stem;
    private List<String> options;
    private String codeSnippet;
    private LocalDateTime createdAt;
}
