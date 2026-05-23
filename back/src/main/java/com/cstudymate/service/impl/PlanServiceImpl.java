package com.cstudymate.service.impl;

import com.cstudymate.common.constant.BusinessConstant;
import com.cstudymate.common.enums.DifficultyEnum;
import com.cstudymate.common.enums.PlanModeEnum;
import com.cstudymate.common.enums.PlanTaskTypeEnum;
import com.cstudymate.common.result.PageResult;
import com.cstudymate.dao.ChatHistoryDao;
import com.cstudymate.dao.ProficiencyRecordDao;
import com.cstudymate.dao.StudyPlanDao;
import com.cstudymate.dto.plan.PlanGenerateRequest;
import com.cstudymate.entity.ChatHistory;
import com.cstudymate.entity.ProficiencyRecord;
import com.cstudymate.entity.StudyPlan;
import com.cstudymate.infrastructure.ai.AiProvider;
import com.cstudymate.infrastructure.ai.ChatLearningSignal;
import com.cstudymate.infrastructure.ai.PlanGenerationContext;
import com.cstudymate.infrastructure.ai.TopicLearningSignal;
import com.cstudymate.service.PlanService;
import com.cstudymate.vo.chat.AnswerStructureVo;
import com.cstudymate.vo.plan.DailyPlanVo;
import com.cstudymate.vo.plan.PlanHistoryItemVo;
import com.cstudymate.vo.plan.PlanResponse;
import com.cstudymate.vo.plan.PlanTaskVo;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanServiceImpl implements PlanService {

    private static final int MIN_PLAN_DAYS = 3;
    private static final int MAX_PLAN_DAYS = 7;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int RECENT_CHAT_LIMIT = 8;
    private static final int MAX_FOCUS_TOPIC_COUNT = 6;
    private static final int MAX_WEAK_TOPIC_COUNT = 6;
    private static final DateTimeFormatter PLAN_DATE_FORMATTER = DateTimeFormatter.ofPattern("MM-dd");
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };

    private final AiProvider aiProvider;
    private final ChatHistoryDao chatHistoryDao;
    private final ProficiencyRecordDao proficiencyRecordDao;
    private final StudyPlanDao studyPlanDao;
    private final ObjectMapper objectMapper;
    private final PlatformTransactionManager transactionManager;

    @Override
    public PlanResponse generate(Long userId, PlanGenerateRequest request) {
        PlanGenerateRequest safeRequest = normalizeRequest(request);
        PlanGenerationContext context = buildContext(userId, safeRequest);
        PlanResponse draft = safeRequest.getMode() == PlanModeEnum.AI ? aiProvider.generatePlan(safeRequest, context)
                : null;
        PlanResponse normalizedPlan = normalizePlan(draft, safeRequest, context);
        StudyPlan savedPlan = savePlan(userId, normalizedPlan, context);
        log.info("生成学习计划成功，userId={}, version={}, days={}, generatedBy={}",
                userId, savedPlan.getVersion(), savedPlan.getDays(), savedPlan.getGeneratedBy());
        return toPlanResponse(savedPlan);
    }

    @Override
    public PlanResponse getCurrent(Long userId) {
        StudyPlan studyPlan = studyPlanDao.selectLatestByUserId(userId);
        if (studyPlan == null) {
            return null;
        }
        return toPlanResponse(studyPlan);
    }

    @Override
    public PageResult<PlanHistoryItemVo> listHistory(Long userId, Integer pageNo, Integer pageSize) {
        int safePageNo = normalizePageNo(pageNo);
        int safePageSize = normalizePageSize(pageSize);
        int offset = (safePageNo - 1) * safePageSize;
        List<PlanHistoryItemVo> items = studyPlanDao.selectPageByUserId(userId, offset, safePageSize).stream()
                .map(this::toHistoryItem)
                .toList();
        long total = studyPlanDao.countByUserId(userId);
        return PageResult.of(safePageNo, safePageSize, total, items);
    }

    private PlanGenerateRequest normalizeRequest(PlanGenerateRequest request) {
        PlanGenerateRequest safeRequest = new PlanGenerateRequest();
        int days = request == null || request.getDays() == null ? 5 : request.getDays();
        safeRequest.setDays(Math.min(Math.max(days, MIN_PLAN_DAYS), MAX_PLAN_DAYS));
        safeRequest.setMode(request == null || request.getMode() == null ? PlanModeEnum.AI : request.getMode());
        safeRequest.setFocusTopics(normalizeTopics(request == null ? null : request.getFocusTopics()));
        return safeRequest;
    }

    private PlanGenerationContext buildContext(Long userId, PlanGenerateRequest request) {
        List<ChatLearningSignal> chatSignals = chatHistoryDao.selectRecentByUserId(userId, RECENT_CHAT_LIMIT).stream()
                .map(this::toChatSignal)
                .filter(signal -> StringUtils.hasText(signal.question()))
                .toList();
        List<TopicLearningSignal> topicSignals = proficiencyRecordDao.selectByUserId(userId, null).stream()
                .limit(MAX_WEAK_TOPIC_COUNT)
                .map(this::toTopicSignal)
                .toList();
        List<String> focusTopics = mergeFocusTopics(request.getFocusTopics(), topicSignals, chatSignals);
        return new PlanGenerationContext(chatSignals, topicSignals, focusTopics);
    }

    private ChatLearningSignal toChatSignal(ChatHistory chatHistory) {
        AnswerStructureVo answer = readAnswer(chatHistory.getAnswerJson());
        return new ChatLearningSignal(
                chatHistory.getQuestion(),
                chatHistory.getRelatedTopic(),
                answer.getDefinition(),
                answer.getPrinciple(),
                answer.getExample(),
                answer.getPitfalls() == null ? Collections.emptyList() : answer.getPitfalls());
    }

    private TopicLearningSignal toTopicSignal(ProficiencyRecord record) {
        return new TopicLearningSignal(
                record.getTopic(),
                toDouble(record.getCorrectRate()),
                safeInt(record.getQuestionCount()),
                safeInt(record.getCorrectCount()),
                safeInt(record.getWrongCount()),
                toDouble(record.getScore()),
                record.getLevel());
    }

    private PlanResponse normalizePlan(PlanResponse draft, PlanGenerateRequest request, PlanGenerationContext context) {
        PlanResponse plan = draft == null ? buildRulePlan(request, context) : draft;
        List<String> weakTopics = mergeWeakTopics(plan.getWeakTopics(), context.focusTopics());
        if (weakTopics.isEmpty()) {
            weakTopics = defaultTopics();
        }
        List<DailyPlanVo> dailyPlans = normalizeDailyPlans(plan.getDailyPlans(), request.getDays(), weakTopics, context);
        String summary = normalizeSummary(plan.getSummary(), weakTopics, context);
        PlanModeEnum generatedBy = request.getMode() == PlanModeEnum.AI && draft != null ? PlanModeEnum.AI
                : PlanModeEnum.RULE;
        return new PlanResponse(null, null, request.getDays(), generatedBy, summary, weakTopics, dailyPlans, null);
    }

    private List<DailyPlanVo> normalizeDailyPlans(List<DailyPlanVo> dailyPlans, int days, List<String> weakTopics,
            PlanGenerationContext context) {
        if (dailyPlans == null || dailyPlans.size() < days) {
            return buildRulePlanDays(days, weakTopics, context);
        }
        List<DailyPlanVo> normalized = new ArrayList<>(days);
        LocalDate startDate = LocalDate.now();
        for (int index = 0; index < days; index++) {
            DailyPlanVo source = dailyPlans.get(index);
            Integer dayIndex = source.getDayIndex() == null ? index + 1 : source.getDayIndex();
            String topic = weakTopics.get(index % weakTopics.size());
            List<PlanTaskVo> tasks = normalizeTasks(source.getTasks(), dayIndex, topic, context);
            normalized.add(new DailyPlanVo(dayIndex, normalizeDate(startDate.plusDays(index)),
                    normalizeTitle(source.getTitle(), dayIndex, topic), tasks));
        }
        return normalized;
    }

    private List<PlanTaskVo> normalizeTasks(List<PlanTaskVo> tasks, Integer dayIndex, String fallbackTopic,
            PlanGenerationContext context) {
        if (tasks == null || tasks.isEmpty()) {
            return buildDefaultTasks(dayIndex, fallbackTopic, context);
        }
        List<PlanTaskVo> normalized = new ArrayList<>();
        int taskIndex = 1;
        for (PlanTaskVo task : tasks) {
            String topic = StringUtils.hasText(task.getTopic()) ? task.getTopic().trim() : fallbackTopic;
            PlanTaskTypeEnum type = task.getType() == null ? PlanTaskTypeEnum.PRACTICE : task.getType();
            DifficultyEnum difficulty = task.getDifficulty() == null ? resolveDifficulty(topic, context)
                    : task.getDifficulty();
            normalized.add(new PlanTaskVo(
                    StringUtils.hasText(task.getTaskId()) ? task.getTaskId() : buildTaskId(dayIndex, taskIndex),
                    type,
                    normalizeTaskTitle(task.getTitle(), type, topic, context),
                    topic,
                    difficulty,
                    normalizeTargetCount(task.getTargetCount(), type),
                    normalizeEstimatedMinutes(task.getEstimatedMinutes(), type),
                    false));
            taskIndex++;
        }
        return normalized;
    }

    private StudyPlan savePlan(Long userId, PlanResponse plan, PlanGenerationContext context) {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        return transactionTemplate.execute(status -> {
            StudyPlan latest = studyPlanDao.selectLatestByUserId(userId);
            int version = latest == null || latest.getVersion() == null ? 1 : latest.getVersion() + 1;
            LocalDateTime now = LocalDateTime.now();
            StudyPlan studyPlan = new StudyPlan();
            studyPlan.setUserId(userId);
            studyPlan.setVersion(version);
            studyPlan.setDays(plan.getDays());
            studyPlan.setGeneratedBy(plan.getGeneratedBy().name());
            studyPlan.setSummary(plan.getSummary());
            studyPlan.setWeakTopicsJson(writeJson(plan.getWeakTopics()));
            studyPlan.setPlanJson(writeJson(plan.getDailyPlans()));
            studyPlan.setDeleted(false);
            studyPlan.setCreatedAt(now);
            studyPlan.setUpdatedAt(now);
            studyPlanDao.insert(studyPlan);
            if (studyPlan.getId() == null) {
                throw new IllegalStateException("学习计划保存失败，未返回主键");
            }
            return studyPlan;
        });
    }

    private PlanResponse toPlanResponse(StudyPlan studyPlan) {
        List<String> weakTopics = readStringList(studyPlan.getWeakTopicsJson());
        if (weakTopics.isEmpty()) {
            weakTopics = defaultTopics();
        }
        List<DailyPlanVo> dailyPlans = readDailyPlans(studyPlan.getPlanJson());
        if (dailyPlans.isEmpty()) {
            dailyPlans = buildRulePlanDays(resolveStoredDays(studyPlan.getDays()), weakTopics, emptyContext(weakTopics));
        }
        return new PlanResponse(
                studyPlan.getId(),
                studyPlan.getVersion(),
                resolveStoredDays(studyPlan.getDays()),
                parsePlanMode(studyPlan.getGeneratedBy()),
                studyPlan.getSummary(),
                weakTopics,
                dailyPlans,
                studyPlan.getCreatedAt());
    }

    private PlanHistoryItemVo toHistoryItem(StudyPlan studyPlan) {
        return new PlanHistoryItemVo(
                studyPlan.getId(),
                studyPlan.getVersion(),
                studyPlan.getDays(),
                parsePlanMode(studyPlan.getGeneratedBy()),
                studyPlan.getSummary(),
                readStringList(studyPlan.getWeakTopicsJson()),
                studyPlan.getCreatedAt());
    }

    private PlanResponse buildRulePlan(PlanGenerateRequest request, PlanGenerationContext context) {
        List<String> weakTopics = context.focusTopics().isEmpty() ? defaultTopics() : context.focusTopics();
        return new PlanResponse(null, null, request.getDays(), PlanModeEnum.RULE,
                normalizeSummary(null, weakTopics, context), weakTopics,
                buildRulePlanDays(request.getDays(), weakTopics, context), null);
    }

    private PlanGenerationContext emptyContext(List<String> weakTopics) {
        return new PlanGenerationContext(Collections.emptyList(), Collections.emptyList(), weakTopics);
    }

    private List<DailyPlanVo> buildRulePlanDays(int days, List<String> topics, PlanGenerationContext context) {
        LocalDate startDate = LocalDate.now();
        List<DailyPlanVo> dailyPlans = new ArrayList<>(days);
        for (int index = 0; index < days; index++) {
            String topic = topics.get(index % topics.size());
            int dayIndex = index + 1;
            dailyPlans.add(new DailyPlanVo(dayIndex, startDate.plusDays(index).format(PLAN_DATE_FORMATTER),
                    normalizeTitle(null, dayIndex, topic), buildDefaultTasks(dayIndex, topic, context)));
        }
        return dailyPlans;
    }

    private List<PlanTaskVo> buildDefaultTasks(Integer dayIndex, String topic, PlanGenerationContext context) {
        List<PlanTaskVo> tasks = new ArrayList<>();
        DifficultyEnum difficulty = resolveDifficulty(topic, context);
        tasks.add(new PlanTaskVo(buildTaskId(dayIndex, 1), PlanTaskTypeEnum.CHAT_REVIEW,
                buildChatReviewTitle(topic, context), topic, DifficultyEnum.BASIC, 1, 15, false));
        tasks.add(new PlanTaskVo(buildTaskId(dayIndex, 2), PlanTaskTypeEnum.PRACTICE,
                "完成“" + topic + "”专项练习并记录错因", topic, difficulty, 4, 30, false));
        tasks.add(new PlanTaskVo(buildTaskId(dayIndex, 3), PlanTaskTypeEnum.SUMMARY,
                "整理“" + topic + "”的易错点和一段验证代码", topic, DifficultyEnum.BASIC, 1, 15, false));
        return tasks;
    }

    private String buildChatReviewTitle(String topic, PlanGenerationContext context) {
        return context.chatSignals().stream()
                .filter(signal -> topic.equals(signal.relatedTopic()) || contains(signal.question(), topic))
                .findFirst()
                .map(signal -> "复盘提问：“" + limit(signal.question(), 24) + "”")
                .orElse("复盘“" + topic + "”相关问答解析");
    }

    private List<String> mergeFocusTopics(List<String> requestTopics, List<TopicLearningSignal> topicSignals,
            List<ChatLearningSignal> chatSignals) {
        Set<String> topics = new LinkedHashSet<>();
        topics.addAll(normalizeTopics(requestTopics));
        topicSignals.stream()
                .filter(signal -> signal.wrongCount() > 0 || signal.score() < 75)
                .map(TopicLearningSignal::topic)
                .filter(StringUtils::hasText)
                .forEach(topics::add);
        chatSignals.stream()
                .map(this::inferTopicFromChat)
                .filter(StringUtils::hasText)
                .forEach(topics::add);
        return topics.stream().limit(MAX_FOCUS_TOPIC_COUNT).toList();
    }

    private List<String> mergeWeakTopics(List<String> planTopics, List<String> contextTopics) {
        Set<String> topics = new LinkedHashSet<>();
        topics.addAll(normalizeTopics(planTopics));
        topics.addAll(normalizeTopics(contextTopics));
        return topics.stream().limit(MAX_FOCUS_TOPIC_COUNT).toList();
    }

    private List<String> normalizeTopics(List<String> topics) {
        if (topics == null || topics.isEmpty()) {
            return Collections.emptyList();
        }
        return topics.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .limit(MAX_FOCUS_TOPIC_COUNT)
                .toList();
    }

    private String inferTopicFromChat(ChatLearningSignal signal) {
        if (StringUtils.hasText(signal.relatedTopic())) {
            return signal.relatedTopic().trim();
        }
        String text = signal.question() + " " + signal.definition() + " " + signal.principle();
        if (contains(text, "指针") || contains(text, "地址")) {
            return "指针";
        }
        if (contains(text, "数组") || contains(text, "下标")) {
            return "数组";
        }
        if (contains(text, "函数") || contains(text, "参数")) {
            return "函数";
        }
        if (contains(text, "结构体") || contains(text, "struct")) {
            return "结构体";
        }
        if (contains(text, "malloc") || contains(text, "free") || contains(text, "内存")) {
            return "动态内存";
        }
        if (contains(text, "字符串") || contains(text, "char")) {
            return "字符串";
        }
        return null;
    }

    private DifficultyEnum resolveDifficulty(String topic, PlanGenerationContext context) {
        return context.topicSignals().stream()
                .filter(signal -> topic.equals(signal.topic()))
                .findFirst()
                .map(signal -> {
                    if (signal.score() < 60) {
                        return DifficultyEnum.BASIC;
                    }
                    if (signal.score() < 85) {
                        return DifficultyEnum.MEDIUM;
                    }
                    return DifficultyEnum.HARD;
                })
                .orElse(DifficultyEnum.MEDIUM);
    }

    private String normalizeSummary(String summary, List<String> weakTopics, PlanGenerationContext context) {
        if (StringUtils.hasText(summary)) {
            return limit(summary.trim(), 240);
        }
        String topicText = String.join("、", weakTopics);
        if (!context.chatSignals().isEmpty()) {
            return "根据最近提问和练习表现，优先围绕 " + topicText + " 做问答复盘、专项练习和错因整理。";
        }
        return "根据当前练习掌握度，优先围绕 " + topicText + " 建立 3 步闭环：复盘概念、完成练习、整理错题。";
    }

    private String normalizeTitle(String title, Integer dayIndex, String topic) {
        if (StringUtils.hasText(title)) {
            return limit(title.trim(), 36);
        }
        return "第 " + dayIndex + " 天：" + topic + " 定向巩固";
    }

    private String normalizeTaskTitle(String title, PlanTaskTypeEnum type, String topic, PlanGenerationContext context) {
        if (StringUtils.hasText(title)) {
            return limit(title.trim(), 48);
        }
        if (type == PlanTaskTypeEnum.CHAT_REVIEW) {
            return buildChatReviewTitle(topic, context);
        }
        if (type == PlanTaskTypeEnum.SUMMARY) {
            return "整理“" + topic + "”错因和最小验证代码";
        }
        return "完成“" + topic + "”专项练习";
    }

    private String normalizeDate(LocalDate date) {
        return date.format(PLAN_DATE_FORMATTER);
    }

    private Integer normalizeTargetCount(Integer targetCount, PlanTaskTypeEnum type) {
        if (targetCount != null && targetCount > 0) {
            return Math.min(targetCount, 12);
        }
        return type == PlanTaskTypeEnum.PRACTICE ? 4 : 1;
    }

    private Integer normalizeEstimatedMinutes(Integer estimatedMinutes, PlanTaskTypeEnum type) {
        if (estimatedMinutes != null && estimatedMinutes > 0) {
            return Math.min(estimatedMinutes, 90);
        }
        return switch (type) {
            case CHAT_REVIEW -> 15;
            case PRACTICE -> 30;
            case SUMMARY -> 15;
        };
    }

    private String buildTaskId(Integer dayIndex, int taskIndex) {
        return "PLAN-D" + dayIndex + "-T" + taskIndex;
    }

    private List<String> defaultTopics() {
        return List.of("指针", "数组", "函数");
    }

    private AnswerStructureVo readAnswer(String answerJson) {
        if (!StringUtils.hasText(answerJson)) {
            return new AnswerStructureVo();
        }
        try {
            AnswerStructureVo answer = objectMapper.readValue(answerJson, AnswerStructureVo.class);
            if (answer.getPitfalls() == null) {
                answer.setPitfalls(Collections.emptyList());
            }
            return answer;
        } catch (JsonProcessingException exception) {
            log.warn("解析问答历史失败，计划上下文跳过结构化字段，message={}", exception.getMessage());
            return new AnswerStructureVo();
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            log.error("学习计划序列化失败，valueType={}", value == null ? "null" : value.getClass().getSimpleName(),
                    exception);
            throw new IllegalStateException("学习计划序列化失败", exception);
        }
    }

    private List<String> readStringList(String json) {
        if (!StringUtils.hasText(json)) {
            return Collections.emptyList();
        }
        try {
            List<String> values = objectMapper.readValue(json, STRING_LIST_TYPE);
            return values == null ? Collections.emptyList() : values;
        } catch (JsonProcessingException exception) {
            log.warn("解析学习计划知识点失败，返回空列表，message={}", exception.getMessage());
            return Collections.emptyList();
        }
    }

    private List<DailyPlanVo> readDailyPlans(String json) {
        if (!StringUtils.hasText(json)) {
            return Collections.emptyList();
        }
        try {
            List<DailyPlanVo> values = objectMapper.readValue(json,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, DailyPlanVo.class));
            return values == null ? Collections.emptyList() : values;
        } catch (JsonProcessingException exception) {
            log.warn("解析学习计划明细失败，返回空列表，message={}", exception.getMessage());
            return Collections.emptyList();
        }
    }

    private PlanModeEnum parsePlanMode(String value) {
        if (StringUtils.hasText(value)) {
            try {
                return PlanModeEnum.valueOf(value);
            } catch (IllegalArgumentException exception) {
                log.warn("未知学习计划生成方式，value={}", value);
            }
        }
        return PlanModeEnum.RULE;
    }

    private int normalizePageNo(Integer pageNo) {
        if (pageNo == null || pageNo < BusinessConstant.DEFAULT_PAGE_NO) {
            return BusinessConstant.DEFAULT_PAGE_NO;
        }
        return pageNo;
    }

    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return BusinessConstant.DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    private int resolveStoredDays(Integer days) {
        if (days == null) {
            return MIN_PLAN_DAYS;
        }
        return Math.min(Math.max(days, MIN_PLAN_DAYS), MAX_PLAN_DAYS);
    }

    private int safeInt(Integer value) {
        return value == null ? 0 : value;
    }

    private Double toDouble(BigDecimal value) {
        return value == null ? 0.0 : value.doubleValue();
    }

    private boolean contains(String text, String keyword) {
        return text != null && keyword != null && text.contains(keyword);
    }

    private String limit(String value, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return value;
        }
        String trimmed = value.trim();
        if (trimmed.length() <= maxLength) {
            return trimmed;
        }
        return trimmed.substring(0, maxLength);
    }
}
