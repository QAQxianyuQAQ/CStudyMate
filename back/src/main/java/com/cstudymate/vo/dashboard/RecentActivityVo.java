package com.cstudymate.vo.dashboard;

import com.cstudymate.common.enums.HistoryTypeEnum;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecentActivityVo {

    private HistoryTypeEnum type;
    private String title;
    private String summary;
    private String relatedId;
    private LocalDateTime createdAt;
}
