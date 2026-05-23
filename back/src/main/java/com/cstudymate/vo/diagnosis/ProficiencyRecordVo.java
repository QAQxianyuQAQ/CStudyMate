package com.cstudymate.vo.diagnosis;

import com.cstudymate.common.enums.ProficiencyLevelEnum;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProficiencyRecordVo {

    private String topic;
    private Double correctRate;
    private Integer questionCount;
    private Integer correctCount;
    private Integer wrongCount;
    private Integer score;
    private ProficiencyLevelEnum level;
    private LocalDateTime updatedAt;
}
