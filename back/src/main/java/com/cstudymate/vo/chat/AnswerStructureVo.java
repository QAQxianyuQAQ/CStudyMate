package com.cstudymate.vo.chat;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerStructureVo {

    private String definition;
    private String principle;
    private String example;
    private List<String> pitfalls;
    private String rawText;
    private Boolean localFallback;
}
