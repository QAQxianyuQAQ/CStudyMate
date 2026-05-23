package com.cstudymate.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class PracticeQuestion {

    private Long id;
    private String practiceId;
    private String sessionId;
    private Long userId;
    private String topic;
    private String difficulty;
    private String questionType;
    private String stem;
    private String optionsJson;
    private String codeSnippet;
    private String standardAnswer;
    private Boolean deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
