package com.cstudymate.service.impl;

import com.cstudymate.common.enums.PriorityEnum;
import com.cstudymate.common.enums.ProficiencyLevelEnum;
import com.cstudymate.common.vo.DailyTrendVo;
import com.cstudymate.common.vo.WeakPointVo;
import com.cstudymate.dao.PracticeSubmissionDao;
import com.cstudymate.dao.ProficiencyRecordDao;
import com.cstudymate.entity.ProficiencyRecord;
import com.cstudymate.service.DiagnosisService;
import com.cstudymate.vo.diagnosis.ProficiencyOverviewVo;
import com.cstudymate.vo.diagnosis.ProficiencyRecordVo;
import com.cstudymate.vo.diagnosis.ProficiencyResponse;
import com.cstudymate.vo.diagnosis.ProgressResponse;
import com.cstudymate.vo.diagnosis.TopicPracticeStatVo;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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

@Slf4j
@Service
@RequiredArgsConstructor
public class DiagnosisServiceImpl implements DiagnosisService {

    private static final int DEFAULT_PROGRESS_DAYS = 7;
    private static final int MAX_PROGRESS_DAYS = 30;
    private static final int TARGET_QUESTION_COUNT = 50;
    private static final int WEAK_TOPIC_LIMIT = 5;
    private static final int HIGH_PRIORITY_WRONG_COUNT = 3;
    private static final int MEDIUM_PRIORITY_WRONG_COUNT = 1;
    private static final int PERCENT_MULTIPLIER = 100;
    private static final double CORRECT_RATE_WEIGHT = 0.6;
    private static final double QUESTION_COUNT_WEIGHT = 0.4;
    private static final double WEAK_CORRECT_RATE_THRESHOLD = 0.6;
    private static final double NORMAL_CORRECT_RATE_THRESHOLD = 0.8;
    private static final double NORMAL_SCORE_THRESHOLD = 60.0;
    private static final double GOOD_SCORE_THRESHOLD = 75.0;
    private static final double EXCELLENT_SCORE_THRESHOLD = 90.0;
    private static final DateTimeFormatter TREND_DATE_FORMATTER = DateTimeFormatter.ofPattern("MM-dd");

    private final PracticeSubmissionDao practiceSubmissionDao;
    private final ProficiencyRecordDao proficiencyRecordDao;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProficiencyResponse getProficiency(Long userId, String topic) {
        String normalizedTopic = normalizeTopic(topic);
        List<TopicPracticeStatVo> topicStats = safeTopicStats(
                practiceSubmissionDao.selectTopicStats(userId, normalizedTopic));
        List<ProficiencyRecordVo> records = syncAndBuildRecords(userId, topicStats);
        ProficiencyOverviewVo overview = buildOverview(topicStats);
        log.info("生成学情掌握度成功，userId={}, topic={}, recordCount={}", userId, normalizedTopic, records.size());
        return new ProficiencyResponse(overview, records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProgressResponse getProgress(Long userId, Integer days) {
        int normalizedDays = normalizeDays(days);
        List<TopicPracticeStatVo> topicStats = safeTopicStats(practiceSubmissionDao.selectTopicStats(userId, null));
        syncAndBuildRecords(userId, topicStats);

        int totalQuestions = topicStats.stream().mapToInt(stat -> safeInt(stat.getQuestionCount())).sum();
        List<WeakPointVo> weakTopics = buildWeakTopics(topicStats);
        List<DailyTrendVo> trend = buildFullTrend(
                practiceSubmissionDao.selectDailyTrend(userId, normalizedDays - 1), normalizedDays);
        List<String> suggestions = buildSuggestions(topicStats, weakTopics, totalQuestions);

        log.info("生成学情趋势成功，userId={}, days={}, totalQuestions={}, weakTopicCount={}",
                userId, normalizedDays, totalQuestions, weakTopics.size());
        return new ProgressResponse(totalQuestions, totalQuestions, weakTopics, trend, suggestions);
    }

    private List<ProficiencyRecordVo> syncAndBuildRecords(Long userId, List<TopicPracticeStatVo> topicStats) {
        if (topicStats == null || topicStats.isEmpty()) {
            return Collections.emptyList();
        }
        LocalDateTime now = LocalDateTime.now();
        List<ProficiencyRecordVo> records = new ArrayList<>(topicStats.size());
        for (TopicPracticeStatVo stat : topicStats) {
            String topic = stat.getTopic();
            int questionCount = safeInt(stat.getQuestionCount());
            int correctCount = safeInt(stat.getCorrectCount());
            int wrongCount = safeInt(stat.getWrongCount());
            double correctRate = calculateCorrectRate(questionCount, correctCount);
            double score = calculateScore(correctRate, questionCount);
            ProficiencyLevelEnum level = resolveLevel(score);
            LocalDateTime updatedAt = stat.getUpdatedAt() == null ? now : stat.getUpdatedAt();

            ProficiencyRecord record = new ProficiencyRecord();
            record.setUserId(userId);
            record.setTopic(topic);
            record.setCorrectRate(toDecimal(correctRate, 4));
            record.setQuestionCount(questionCount);
            record.setCorrectCount(correctCount);
            record.setWrongCount(wrongCount);
            record.setScore(toDecimal(score, 2));
            record.setLevel(level.name());
            record.setCreatedAt(now);
            record.setUpdatedAt(updatedAt);
            proficiencyRecordDao.upsert(record);

            records.add(new ProficiencyRecordVo(topic, round(correctRate, 4), questionCount, correctCount,
                    wrongCount, (int) Math.round(score), level, updatedAt));
        }
        return records;
    }

    private ProficiencyOverviewVo buildOverview(List<TopicPracticeStatVo> topicStats) {
        if (topicStats == null || topicStats.isEmpty()) {
            return new ProficiencyOverviewVo(0.0, 0, 0, 0.0);
        }
        int questionCount = topicStats.stream().mapToInt(stat -> safeInt(stat.getQuestionCount())).sum();
        int correctCount = topicStats.stream().mapToInt(stat -> safeInt(stat.getCorrectCount())).sum();
        double correctRate = calculateCorrectRate(questionCount, correctCount);
        double comprehensiveScore = calculateScore(correctRate, questionCount);
        return new ProficiencyOverviewVo(round(correctRate, 4), questionCount, correctCount,
                round(comprehensiveScore, 1));
    }

    private List<WeakPointVo> buildWeakTopics(List<TopicPracticeStatVo> topicStats) {
        if (topicStats == null || topicStats.isEmpty()) {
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

    private List<DailyTrendVo> buildFullTrend(List<DailyTrendVo> existingTrend, int days) {
        Map<String, DailyTrendVo> trendMap = existingTrend == null ? Collections.emptyMap()
                : existingTrend.stream().collect(Collectors.toMap(DailyTrendVo::getDate, Function.identity(),
                        (first, second) -> first));
        LocalDate today = LocalDate.now();
        List<DailyTrendVo> fullTrend = new ArrayList<>(days);
        for (int index = days - 1; index >= 0; index--) {
            String date = today.minusDays(index).format(TREND_DATE_FORMATTER);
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

    private List<String> buildSuggestions(List<TopicPracticeStatVo> topicStats, List<WeakPointVo> weakTopics,
            int totalQuestions) {
        if (totalQuestions == 0) {
            return List.of("先完成一组基础练习，系统会根据提交结果生成诊断。", "建议从指针、数组、函数等核心知识点中选择一个主题开始。");
        }
        ProficiencyOverviewVo overview = buildOverview(topicStats);
        List<String> suggestions = new ArrayList<>();
        if (!weakTopics.isEmpty()) {
            WeakPointVo weakest = weakTopics.get(0);
            suggestions.add("优先复盘“" + weakest.getTopic() + "”，完成 3 到 5 道同主题专项练习。");
            suggestions.add("对错题补写错误原因，并对照标准答案修正关键概念。");
        }
        if (overview.getCorrectRate() < 0.6) {
            suggestions.add("当前正确率偏低，先降低难度巩固基础语法，再逐步提升题目难度。");
        } else if (overview.getCorrectRate() >= NORMAL_CORRECT_RATE_THRESHOLD) {
            suggestions.add("整体正确率较稳定，可以增加代码阅读题和纠错题训练。");
        } else {
            suggestions.add("继续保持当前练习节奏，重点提升低正确率知识点的稳定性。");
        }
        if (totalQuestions < TARGET_QUESTION_COUNT) {
            suggestions.add("累计样本量还不高，建议补足到 50 道左右后再观察综合评分趋势。");
        }
        return suggestions;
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

    private ProficiencyLevelEnum resolveLevel(double score) {
        if (score < NORMAL_SCORE_THRESHOLD) {
            return ProficiencyLevelEnum.WEAK;
        }
        if (score < GOOD_SCORE_THRESHOLD) {
            return ProficiencyLevelEnum.NORMAL;
        }
        if (score < EXCELLENT_SCORE_THRESHOLD) {
            return ProficiencyLevelEnum.GOOD;
        }
        return ProficiencyLevelEnum.EXCELLENT;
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

    private int normalizeDays(Integer days) {
        if (days == null) {
            return DEFAULT_PROGRESS_DAYS;
        }
        return Math.min(Math.max(days, 1), MAX_PROGRESS_DAYS);
    }

    private String normalizeTopic(String topic) {
        if (!StringUtils.hasText(topic)) {
            return null;
        }
        return topic.trim();
    }

    private List<TopicPracticeStatVo> safeTopicStats(List<TopicPracticeStatVo> topicStats) {
        return topicStats == null ? Collections.emptyList() : topicStats;
    }

    private BigDecimal toDecimal(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
    }

    private double round(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP).doubleValue();
    }

    private int safeInt(Integer value) {
        return value == null ? 0 : value;
    }

    private double safeDouble(Double value) {
        return value == null ? 0.0 : value;
    }
}
