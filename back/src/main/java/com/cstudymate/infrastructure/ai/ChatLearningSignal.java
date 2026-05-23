package com.cstudymate.infrastructure.ai;

import java.util.List;

public record ChatLearningSignal(
        String question,
        String relatedTopic,
        String definition,
        String principle,
        String example,
        List<String> pitfalls) {
}
