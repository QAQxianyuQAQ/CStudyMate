package com.cstudymate.vo.history;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class UnifiedHistoryRecordVo {

    private String historyId;
    private String type;
    private String title;
    private String summary;
    private String relatedId;
    private String metadataJson;
    private LocalDateTime createdAt;
}
