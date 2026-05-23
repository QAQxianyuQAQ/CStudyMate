package com.cstudymate.infrastructure.ai;

import com.cstudymate.common.enums.QuestionTypeEnum;
import java.util.List;

public record PracticeQuestionDraft(
        QuestionTypeEnum questionType,
        String stem,
        List<String> options,
        String codeSnippet,
        String standardAnswer) {
}
