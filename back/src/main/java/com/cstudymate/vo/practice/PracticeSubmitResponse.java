package com.cstudymate.vo.practice;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PracticeSubmitResponse {

    private Long submissionId;
    private String practiceId;

    @JsonProperty("isCorrect")
    private Boolean correct;

    private Integer score;
    private String reason;
    private String improvement;
    private String standardAnswer;
    private List<String> weakPoints;
    private LocalDateTime submittedAt;
}
