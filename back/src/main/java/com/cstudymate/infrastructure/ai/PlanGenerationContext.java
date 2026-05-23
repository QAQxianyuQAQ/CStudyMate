package com.cstudymate.infrastructure.ai;

import java.util.List;

public record PlanGenerationContext(
        List<ChatLearningSignal> chatSignals,
        List<TopicLearningSignal> topicSignals,
        List<String> focusTopics) {
}
