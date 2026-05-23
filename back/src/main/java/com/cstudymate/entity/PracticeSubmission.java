package com.cstudymate.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class PracticeSubmission {

    private Long id;
    private Long userId;
    private String practiceId;
    private String answer;
    private Boolean correct;
    private BigDecimal score;
    private String reason;
    private String improvement;
    private String weakPointsJson;
    private Boolean deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
