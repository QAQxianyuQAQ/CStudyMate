package com.cstudymate.service;

import com.cstudymate.common.result.PageResult;
import com.cstudymate.vo.history.UnifiedHistoryItemVo;

public interface HistoryService {

    PageResult<UnifiedHistoryItemVo> listUnifiedHistory(Long userId, Integer pageNo, Integer pageSize,
            String type, String keyword, String startDate, String endDate);
}
