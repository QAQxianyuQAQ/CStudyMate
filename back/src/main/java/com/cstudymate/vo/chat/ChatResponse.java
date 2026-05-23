package com.cstudymate.vo.chat;

import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {

    private Long chatId;
    private String question;
    private AnswerStructureVo answer;
    private List<String> sources;
    private Boolean fallback;
    private LocalDateTime timestamp;
}
