package com.cstudymate.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class WrongQuestionBook {

    private Long id;
    private Long userId;
    private String practiceId;
    private String topic;
    private String reason;
    private String reviewStatus;
    private Boolean deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
