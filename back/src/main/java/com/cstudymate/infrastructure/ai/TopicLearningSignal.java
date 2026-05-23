package com.cstudymate.infrastructure.ai;

public record TopicLearningSignal(
        String topic,
        Double correctRate,
        Integer questionCount,
        Integer correctCount,
        Integer wrongCount,
        Double score,
        String level) {
}
