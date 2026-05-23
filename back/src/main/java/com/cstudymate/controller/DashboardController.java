package com.cstudymate.controller;

import com.cstudymate.common.result.ApiResponse;
import com.cstudymate.common.util.CurrentUserUtil;
import com.cstudymate.service.DashboardService;
import com.cstudymate.vo.dashboard.DashboardOverviewVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/overview")
    public ApiResponse<DashboardOverviewVo> overview(@RequestParam(defaultValue = "7") Integer days) {
        return ApiResponse.success(dashboardService.getOverview(CurrentUserUtil.getCurrentUserId(), days));
    }

    @PostMapping("/tasks/{taskId}/complete")
    public ApiResponse<Void> completeReviewTask(@PathVariable String taskId) {
        dashboardService.completeReviewTask(CurrentUserUtil.getCurrentUserId(), taskId);
        return ApiResponse.success(null);
    }
}
