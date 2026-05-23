package com.cstudymate.vo.chat;

import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatHistoryItemVo {

    private Long chatId;
    private String question;
    private AnswerStructureVo answer;
    private List<String> sources;
    private Boolean useRag;
    private Boolean fallback;
    private String relatedTopic;
    private LocalDateTime createdAt;
}
