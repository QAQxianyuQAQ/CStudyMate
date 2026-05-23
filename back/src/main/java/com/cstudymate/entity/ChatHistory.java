package com.cstudymate.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ChatHistory {

    private Long id;
    private Long userId;
    private String question;
    private String answerJson;
    private String sourcesJson;
    private Boolean useRag;
    private String relatedTopic;
    private Boolean fallback;
    private Boolean deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
