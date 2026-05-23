package com.cstudymate.vo.dashboard;

import com.cstudymate.common.vo.DailyTrendVo;
import com.cstudymate.common.vo.WeakPointVo;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardOverviewVo {

    private DashboardStatsVo stats;
    private List<WeakPointVo> weakPoints;
    private List<TodayTaskVo> todayTasks;
    private List<RecentActivityVo> recentActivities;
    private List<DailyTrendVo> trend;
}
