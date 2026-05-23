package com.cstudymate.vo.practice;

import com.cstudymate.common.enums.DifficultyEnum;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PracticeGenerateResponse {

    private String sessionId;
    private String topic;
    private DifficultyEnum difficulty;
    private List<PracticeQuestionVo> questions;
}
