package com.cstudymate.infrastructure.ai;

import java.util.List;

public record PracticeJudgeResult(
        Boolean correct,
        Integer score,
        String reason,
        String improvement,
        List<String> weakPoints) {
}
