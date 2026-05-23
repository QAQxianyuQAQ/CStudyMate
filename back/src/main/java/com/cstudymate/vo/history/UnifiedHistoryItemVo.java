package com.cstudymate.vo.history;

import com.cstudymate.common.enums.HistoryTypeEnum;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UnifiedHistoryItemVo {

    private String historyId;
    private HistoryTypeEnum type;
    private String title;
    private String summary;
    private String relatedId;
    private Map<String, Object> metadata;
    private LocalDateTime createdAt;
}
