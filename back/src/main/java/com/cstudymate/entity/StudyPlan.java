package com.cstudymate.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class StudyPlan {

    private Long id;
    private Long userId;
    private Integer version;
    private Integer days;
    private String generatedBy;
    private String summary;
    private String weakTopicsJson;
    private String planJson;
    private Boolean deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
