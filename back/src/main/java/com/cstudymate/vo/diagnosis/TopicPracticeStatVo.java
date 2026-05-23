package com.cstudymate.vo.diagnosis;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class TopicPracticeStatVo {

    private String topic;
    private Integer questionCount;
    private Integer correctCount;
    private Integer wrongCount;
    private Double correctRate;
    private LocalDateTime updatedAt;
}
