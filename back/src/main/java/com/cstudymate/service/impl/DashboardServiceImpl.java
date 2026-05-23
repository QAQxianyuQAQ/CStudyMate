package com.cstudymate.service.impl;

import com.cstudymate.common.enums.DifficultyEnum;
import com.cstudymate.common.enums.HistoryTypeEnum;
import com.cstudymate.common.enums.PlanTaskTypeEnum;
import com.cstudymate.common.enums.PriorityEnum;
import com.cstudymate.common.enums.TaskStatusEnum;
import com.cstudymate.common.enums.ErrorCode;
import com.cstudymate.common.exception.BizException;
import com.cstudymate.common.vo.DailyTrendVo;
import com.cstudymate.common.vo.WeakPointVo;
import com.cstudymate.dao.ChatHistoryDao;
import com.cstudymate.dao.DashboardDao;
import com.cstudymate.dao.HistoryDao;
import com.cstudymate.dao.PracticeSubmissionDao;
import com.cstudymate.dao.StudyPlanDao;
import com.cstudymate.entity.StudyPlan;
import com.cstudymate.service.DashboardService;
import com.cstudymate.vo.dashboard.DashboardOverviewVo;
import com.cstudymate.vo.dashboard.DashboardStatsVo;
import com.cstudymate.vo.dashboard.DashboardTopicPracticeCountVo;
import com.cstudymate.vo.dashboard.RecentActivityVo;
import com.cstudymate.vo.dashboard.TodayTaskVo;
import com.cstudymate.vo.diagnosis.TopicPracticeStatVo;
import com.cstudymate.vo.history.UnifiedHistoryRecordVo;
import com.cstudymate.vo.plan.DailyPlanVo;
import com.cstudymate.vo.plan.PlanTaskVo;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Slf4j
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final int DEFAULT_DASHBOARD_DAYS = 7;
    private static final int MAX_DASHBOARD_DAYS = 30;
    private static final int RECENT_ACTIVITY_LIMIT = 5;
    private static final int TODAY_TASK_LIMIT = 4;
    private static final int WEAK_TOPIC_LIMIT = 5;
    private static final int TARGET_QUESTION_COUNT = 50;
    private static final int PERCENT_MULTIPLIER = 100;
    private static final int HIGH_PRIORITY_WRONG_COUNT = 3;
    private static final int MEDIUM_PRIORITY_WRONG_COUNT = 1;
    private static final double CORRECT_RATE_WEIGHT = 0.6;
    private static final double QUESTION_COUNT_WEIGHT = 0.4;
    private static final double WEAK_CORRECT_RATE_THRESHOLD = 0.6;
    private static final double NORMAL_CORRECT_RATE_THRESHOLD = 0.8;
    private static final DateTimeFormatter DASHBOARD_DATE_FORMATTER = DateTimeFormatter.ofPattern("MM-dd");
    private static final TypeReference<List<DailyPlanVo>> DAILY_PLAN_LIST_TYPE = new TypeReference<>() {
    };

    private final ChatHistoryDao chatHistoryDao;
    private final PracticeSubmissionDao practiceSubmissionDao;
    private final StudyPlanDao studyPlanDao;
    private final DashboardDao dashboardDao;
    private final HistoryDao historyDao;
    private final ObjectMapper objectMapper;

    @Override
    public DashboardOverviewVo getOverview(Long userId, Integer days) {
        int normalizedDays = normalizeDays(days);
        List<TopicPracticeStatVo> topicStats = safeTopicStats(practiceSubmissionDao.selectTopicStats(userId, null));
        DashboardStatsVo stats = buildStats(userId, topicStats);
        List<WeakPointVo> weakPoints = buildWeakPoints(topicStats);
        List<TodayTaskVo> todayTasks = buildTodayTasks(userId, weakPoints);
        List<DailyTrendVo> trend = buildFullTrend(
                practiceSubmissionDao.selectDailyTrend(userId, normalizedDays - 1), normalizedDays);
        List<RecentActivityVo> recentActivities = listRecentActivities(userId);

        log.info("生成 Dashboard 总览成功，userId={}, days={}, totalQuestions={}, totalPractices={}",
                userId, normalizedDays, stats.getTotalQuestions(), stats.getTotalPractices());
        return new DashboardOverviewVo(stats, weakPoints, todayTasks, recentActivities, trend);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeReviewTask(Long userId, String taskId) {
        String normalizedTaskId = normalizeTaskId(taskId);
        StudyPlan latestPlan = studyPlanDao.selectLatestByUserId(userId);
        if (latestPlan == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "当前没有可更新的学习计划");
        }
        List<DailyPlanVo> dailyPlans = readDailyPlans(latestPlan.getPlanJson());
        boolean matched = false;
        boolean changed = false;
        for (DailyPlanVo dailyPlan : dailyPlans) {
            if (dailyPlan == null || dailyPlan.getTasks() == null) {
                continue;
            }
            for (PlanTaskVo task : dailyPlan.getTasks()) {
                if (task == null || !normalizedTaskId.equals(resolveTaskId(task))) {
                    continue;
                }
                matched = true;
                if (!PlanTaskTypeEnum.CHAT_REVIEW.equals(task.getType())) {
                    throw new BizException(ErrorCode.BAD_REQUEST, "仅复盘任务支持手动完成");
                }
                if (!Boolean.TRUE.equals(task.getCompleted())) {
                    task.setCompleted(true);
                    changed = true;
                }
            }
        }
        if (!matched) {
            throw new BizException(ErrorCode.NOT_FOUND, "任务不存在或不属于当前计划");
        }
        if (!changed) {
            return;
        }
        int updated = studyPlanDao.updatePlanJsonByIdAndUserId(latestPlan.getId(), userId, writeDailyPlans(dailyPlans),
                LocalDateTime.now());
        if (updated == 0) {
            throw new BizException(ErrorCode.NOT_FOUND, "学习计划不存在或无权更新");
        }
        log.info("Dashboard 复盘任务已完成，userId={}, planId={}, taskId={}", userId, latestPlan.getId(),
                normalizedTaskId);
    }

    private DashboardStatsVo buildStats(Long userId, List<TopicPracticeStatVo> topicStats) {
        int totalQuestions = Math.toIntExact(chatHistoryDao.countByUserId(userId, null));
        int totalPractices = topicStats.stream().mapToInt(stat -> safeInt(stat.getQuestionCount())).sum();
        int correctCount = topicStats.stream().mapToInt(stat -> safeInt(stat.getCorrectCount())).sum();
        double correctRate = calculateCorrectRate(totalPractices, correctCount);
        double comprehensiveScore = calculateScore(correctRate, totalPractices);
        int studyDays = dashboardDao.countStudyDays(userId);
        return new DashboardStatsVo(totalQuestions, totalPractices, round(correctRate, 4), studyDays,
                round(comprehensiveScore, 1));
    }

    private List<WeakPointVo> buildWeakPoints(List<TopicPracticeStatVo> topicStats) {
        if (topicStats.isEmpty()) {
            return Collections.emptyList();
        }
        return topicStats.stream()
                .filter(stat -> safeInt(stat.getWrongCount()) > 0
                        || calculateCorrectRate(stat) < NORMAL_CORRECT_RATE_THRESHOLD)
                .sorted(Comparator
                        .comparingDouble((TopicPracticeStatVo stat) -> calculateCorrectRate(stat))
                        .thenComparing(Comparator.comparingInt(
                                (TopicPracticeStatVo stat) -> safeInt(stat.getWrongCount())).reversed()))
                .limit(WEAK_TOPIC_LIMIT)
                .map(stat -> new WeakPointVo(stat.getTopic(), round(calculateCorrectRate(stat), 4),
                        safeInt(stat.getWrongCount()), resolvePriority(stat)))
                .toList();
    }

    private List<TodayTaskVo> buildTodayTasks(Long userId, List<WeakPointVo> weakPoints) {
        StudyPlan latestPlan = studyPlanDao.selectLatestByUserId(userId);
        Map<String, Integer> todayPracticeCountMap = safeTodayPracticeCounts(dashboardDao.selectTodayPracticeCounts(userId))
                .stream()
                .collect(Collectors.toMap(DashboardTopicPracticeCountVo::getTopic,
                        item -> safeInt(item.getPracticeCount()), Integer::sum));
        List<TodayTaskVo> planTasks = buildPlanTasks(latestPlan, todayPracticeCountMap);
        if (!planTasks.isEmpty()) {
            return planTasks;
        }
        return buildWeakPointTasks(weakPoints, todayPracticeCountMap);
    }

    private List<TodayTaskVo> buildPlanTasks(StudyPlan latestPlan, Map<String, Integer> todayPracticeCountMap) {
        if (latestPlan == null) {
            return Collections.emptyList();
        }
        List<DailyPlanVo> dailyPlans = readDailyPlans(latestPlan.getPlanJson());
        DailyPlanVo todayPlan = selectDashboardPlanDay(latestPlan, dailyPlans);
        if (todayPlan == null || todayPlan.getTasks() == null || todayPlan.getTasks().isEmpty()) {
            return Collections.emptyList();
        }
        return todayPlan.getTasks().stream()
                .filter(task -> task != null && StringUtils.hasText(task.getTitle()))
                .limit(TODAY_TASK_LIMIT)
                .map(task -> toTodayTask(task, todayPracticeCountMap))
                .toList();
    }

    private DailyPlanVo selectDashboardPlanDay(StudyPlan latestPlan, List<DailyPlanVo> dailyPlans) {
        if (dailyPlans == null || dailyPlans.isEmpty()) {
            return null;
        }
        String today = LocalDate.now().format(DASHBOARD_DATE_FORMATTER);
        DailyPlanVo matchedByDate = dailyPlans.stream()
                .filter(plan -> today.equals(plan.getDate()))
                .findFirst()
                .orElse(null);
        if (matchedByDate != null) {
            return matchedByDate;
        }
        LocalDate createdDate = latestPlan.getCreatedAt() == null
                ? LocalDate.now()
                : latestPlan.getCreatedAt().toLocalDate();
        int elapsedDays = (int) Math.max(0, ChronoUnit.DAYS.between(createdDate, LocalDate.now()));
        int index = Math.min(elapsedDays, dailyPlans.size() - 1);
        return dailyPlans.get(index);
    }

    private TodayTaskVo toTodayTask(PlanTaskVo task, Map<String, Integer> todayPracticeCountMap) {
        int targetCount = Math.max(safeInt(task.getTargetCount()), 1);
        int completedCount = completedCountOf(task, targetCount, todayPracticeCountMap);
        PlanTaskTypeEnum taskType = task.getType() == null ? PlanTaskTypeEnum.SUMMARY : task.getType();
        return new TodayTaskVo(
                resolveTaskId(task),
                task.getTitle(),
                StringUtils.hasText(task.getTopic()) ? task.getTopic() : "综合复盘",
                taskType,
                task.getDifficulty() == null ? DifficultyEnum.BASIC : task.getDifficulty(),
                targetCount,
                Math.min(completedCount, targetCount),
                resolveTaskStatus(completedCount, targetCount),
                PlanTaskTypeEnum.CHAT_REVIEW.equals(taskType));
    }

    private int completedCountOf(PlanTaskVo task, int targetCount, Map<String, Integer> todayPracticeCountMap) {
        if (Boolean.TRUE.equals(task.getCompleted())) {
            return targetCount;
        }
        if (PlanTaskTypeEnum.PRACTICE.equals(task.getType()) && StringUtils.hasText(task.getTopic())) {
            return safeInt(todayPracticeCountMap.get(task.getTopic()));
        }
        return 0;
    }

    private List<TodayTaskVo> buildWeakPointTasks(List<WeakPointVo> weakPoints, Map<String, Integer> todayPracticeCountMap) {
        if (weakPoints == null || weakPoints.isEmpty()) {
            return Collections.emptyList();
        }
        return weakPoints.stream()
                .limit(TODAY_TASK_LIMIT)
                .map(weakPoint -> {
                    int targetCount = 3;
                    int completedCount = Math.min(safeInt(todayPracticeCountMap.get(weakPoint.getTopic())), targetCount);
                    return new TodayTaskVo(
                            "WEAK-" + Integer.toHexString(weakPoint.getTopic().hashCode()),
                            "完成“" + weakPoint.getTopic() + "”专项练习",
                            weakPoint.getTopic(),
                            PlanTaskTypeEnum.PRACTICE,
                            DifficultyEnum.MEDIUM,
                            targetCount,
                            completedCount,
                            resolveTaskStatus(completedCount, targetCount),
                            false);
                })
                .toList();
    }

    private String resolveTaskId(PlanTaskVo task) {
        if (StringUtils.hasText(task.getTaskId())) {
            return task.getTaskId();
        }
        String title = StringUtils.hasText(task.getTitle()) ? task.getTitle() : "UNTITLED";
        return "PLAN-TASK-" + Integer.toHexString(title.hashCode());
    }

    private TaskStatusEnum resolveTaskStatus(int completedCount, int targetCount) {
        if (completedCount >= targetCount) {
            return TaskStatusEnum.DONE;
        }
        if (completedCount > 0) {
            return TaskStatusEnum.IN_PROGRESS;
        }
        return TaskStatusEnum.TODO;
    }

    private List<DailyTrendVo> buildFullTrend(List<DailyTrendVo> existingTrend, int days) {
        Map<String, DailyTrendVo> trendMap = existingTrend == null ? Collections.emptyMap()
                : existingTrend.stream().collect(Collectors.toMap(DailyTrendVo::getDate, Function.identity(),
                        (first, second) -> first));
        LocalDate today = LocalDate.now();
        List<DailyTrendVo> fullTrend = new ArrayList<>(days);
        for (int index = days - 1; index >= 0; index--) {
            String date = today.minusDays(index).format(DASHBOARD_DATE_FORMATTER);
            DailyTrendVo trend = trendMap.get(date);
            if (trend == null) {
                fullTrend.add(new DailyTrendVo(date, 0, 0.0, 0));
                continue;
            }
            fullTrend.add(new DailyTrendVo(date, safeInt(trend.getQuestionCount()),
                    round(safeDouble(trend.getCorrectRate()), 4),
                    safeInt(trend.getStudyMinutes())));
        }
        return fullTrend;
    }

    private List<RecentActivityVo> listRecentActivities(Long userId) {
        return historyDao.selectUnifiedHistory(userId, null, null, null, null, 0, RECENT_ACTIVITY_LIMIT)
                .stream()
                .map(this::toRecentActivity)
                .toList();
    }

    private RecentActivityVo toRecentActivity(UnifiedHistoryRecordVo record) {
        return new RecentActivityVo(
                HistoryTypeEnum.valueOf(record.getType()),
                record.getTitle(),
                record.getSummary(),
                record.getRelatedId(),
                record.getCreatedAt());
    }

    private PriorityEnum resolvePriority(TopicPracticeStatVo stat) {
        double correctRate = calculateCorrectRate(stat);
        int wrongCount = safeInt(stat.getWrongCount());
        if (correctRate < WEAK_CORRECT_RATE_THRESHOLD || wrongCount >= HIGH_PRIORITY_WRONG_COUNT) {
            return PriorityEnum.HIGH;
        }
        if (correctRate < NORMAL_CORRECT_RATE_THRESHOLD || wrongCount >= MEDIUM_PRIORITY_WRONG_COUNT) {
            return PriorityEnum.MEDIUM;
        }
        return PriorityEnum.LOW;
    }

    private List<DailyPlanVo> readDailyPlans(String planJson) {
        if (!StringUtils.hasText(planJson)) {
            return Collections.emptyList();
        }
        try {
            List<DailyPlanVo> dailyPlans = objectMapper.readValue(planJson, DAILY_PLAN_LIST_TYPE);
            return dailyPlans == null ? Collections.emptyList() : dailyPlans;
        } catch (JsonProcessingException exception) {
            log.warn("解析 Dashboard 学习计划失败，message={}", exception.getMessage());
            return Collections.emptyList();
        }
    }

    private String writeDailyPlans(List<DailyPlanVo> dailyPlans) {
        try {
            return objectMapper.writeValueAsString(dailyPlans);
        } catch (JsonProcessingException exception) {
            log.error("Dashboard 学习计划序列化失败", exception);
            throw new IllegalStateException("学习计划序列化失败", exception);
        }
    }

    private double calculateCorrectRate(TopicPracticeStatVo stat) {
        return calculateCorrectRate(safeInt(stat.getQuestionCount()), safeInt(stat.getCorrectCount()));
    }

    private double calculateCorrectRate(int questionCount, int correctCount) {
        if (questionCount <= 0) {
            return 0.0;
        }
        return correctCount * 1.0 / questionCount;
    }

    private double calculateScore(double correctRate, int questionCount) {
        double normalizedQuestionCount = Math.min(questionCount * 1.0 / TARGET_QUESTION_COUNT, 1.0);
        return (correctRate * CORRECT_RATE_WEIGHT + normalizedQuestionCount * QUESTION_COUNT_WEIGHT)
                * PERCENT_MULTIPLIER;
    }

    private int normalizeDays(Integer days) {
        if (days == null) {
            return DEFAULT_DASHBOARD_DAYS;
        }
        return Math.min(Math.max(days, 1), MAX_DASHBOARD_DAYS);
    }

    private String normalizeTaskId(String taskId) {
        if (!StringUtils.hasText(taskId)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "任务编号不能为空");
        }
        return taskId.trim();
    }

    private List<TopicPracticeStatVo> safeTopicStats(List<TopicPracticeStatVo> topicStats) {
        return topicStats == null ? Collections.emptyList() : topicStats;
    }

    private List<DashboardTopicPracticeCountVo> safeTodayPracticeCounts(
            List<DashboardTopicPracticeCountVo> practiceCounts) {
        return practiceCounts == null ? Collections.emptyList() : practiceCounts;
    }

    private int safeInt(Integer value) {
        return value == null ? 0 : value;
    }

    private double safeDouble(Double value) {
        return value == null ? 0.0 : value;
    }

    private double round(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP).doubleValue();
    }
}
