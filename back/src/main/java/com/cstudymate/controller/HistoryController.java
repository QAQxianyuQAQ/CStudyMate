package com.cstudymate.controller;

import com.cstudymate.common.result.ApiResponse;
import com.cstudymate.common.result.PageResult;
import com.cstudymate.common.util.CurrentUserUtil;
import com.cstudymate.service.HistoryService;
import com.cstudymate.vo.history.UnifiedHistoryItemVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/history")
@RequiredArgsConstructor
public class HistoryController {

    private final HistoryService historyService;

    @GetMapping
    public ApiResponse<PageResult<UnifiedHistoryItemVo>> list(
            @RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return ApiResponse.success(historyService.listUnifiedHistory(CurrentUserUtil.getCurrentUserId(), pageNo,
                pageSize, type, keyword, startDate, endDate));
    }
}
