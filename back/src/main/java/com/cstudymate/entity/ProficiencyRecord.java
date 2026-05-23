package com.cstudymate.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ProficiencyRecord {

    private Long id;
    private Long userId;
    private String topic;
    private BigDecimal correctRate;
    private Integer questionCount;
    private Integer correctCount;
    private Integer wrongCount;
    private BigDecimal score;
    private String level;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
