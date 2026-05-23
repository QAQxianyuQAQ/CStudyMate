package com.cstudymate.service;

import com.cstudymate.vo.dashboard.DashboardOverviewVo;

public interface DashboardService {

    DashboardOverviewVo getOverview(Long userId, Integer days);

    void completeReviewTask(Long userId, String taskId);
}
