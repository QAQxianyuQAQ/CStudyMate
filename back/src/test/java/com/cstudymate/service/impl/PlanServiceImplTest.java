package com.cstudymate.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import com.cstudymate.common.enums.DifficultyEnum;
import com.cstudymate.common.enums.PlanModeEnum;
import com.cstudymate.common.enums.PlanTaskTypeEnum;
import com.cstudymate.common.result.PageResult;
import com.cstudymate.dao.ChatHistoryDao;
import com.cstudymate.dao.ProficiencyRecordDao;
import com.cstudymate.dao.StudyPlanDao;
import com.cstudymate.dto.chat.ChatRequest;
import com.cstudymate.dto.plan.PlanGenerateRequest;
import com.cstudymate.dto.practice.PracticeGenerateRequest;
import com.cstudymate.dto.practice.PracticeSubmitRequest;
import com.cstudymate.entity.ChatHistory;
import com.cstudymate.entity.PracticeQuestion;
import com.cstudymate.entity.ProficiencyRecord;
import com.cstudymate.entity.StudyPlan;
import com.cstudymate.infrastructure.ai.AiProvider;
import com.cstudymate.infrastructure.ai.PlanGenerationContext;
import com.cstudymate.infrastructure.ai.PracticeJudgeResult;
import com.cstudymate.infrastructure.ai.PracticeQuestionDraft;
import com.cstudymate.vo.chat.AnswerStructureVo;
import com.cstudymate.vo.plan.DailyPlanVo;
import com.cstudymate.vo.plan.PlanHistoryItemVo;
import com.cstudymate.vo.plan.PlanResponse;
import com.cstudymate.vo.plan.PlanTaskVo;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

class PlanServiceImplTest {

    private static final Long USER_ID = 1L;
    private static final DateTimeFormatter PLAN_DATE_FORMATTER = DateTimeFormatter.ofPattern("MM-dd");

    private FakeAiProvider aiProvider;
    private FakeChatHistoryDao chatHistoryDao;
    private FakeProficiencyRecordDao proficiencyRecordDao;
    private FakeStudyPlanDao studyPlanDao;
    private PlanServiceImpl planService;

    @BeforeEach
    void setUp() {
        aiProvider = new FakeAiProvider();
        chatHistoryDao = new FakeChatHistoryDao();
        proficiencyRecordDao = new FakeProficiencyRecordDao();
        studyPlanDao = new FakeStudyPlanDao();
        planService = new PlanServiceImpl(aiProvider, chatHistoryDao, proficiencyRecordDao, studyPlanDao,
                new ObjectMapper(), new NoopTransactionManager());
    }

    private static class NoopTransactionManager implements PlatformTransactionManager {

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
        }

        @Override
        public void rollback(TransactionStatus status) {
        }
    }

    @Test
    void generateShouldUseAiContextAndSaveVersion() {
        chatHistoryDao.items = List.of(chatHistory("指针和数组有什么区别？", "数组"));
        proficiencyRecordDao.records = List.of(proficiency("指针", 0.4, 10, 4, 6, 48, "WEAK"));
        aiProvider.planResponse = aiPlan();

        PlanGenerateRequest request = request(3, PlanModeEnum.AI, List.of("数组"));
        PlanResponse response = planService.generate(USER_ID, request);

        assertThat(aiProvider.generatePlanCalled).isTrue();
        assertThat(aiProvider.lastContext.chatSignals()).hasSize(1);
        assertThat(aiProvider.lastContext.focusTopics()).contains("数组", "指针");
        assertThat(response.getPlanId()).isEqualTo(1L);
        assertThat(response.getVersion()).isEqualTo(1);
        assertThat(response.getGeneratedBy()).isEqualTo(PlanModeEnum.AI);
        assertThat(response.getWeakTopics()).contains("指针", "数组");
        assertThat(response.getDailyPlans()).hasSize(3);
        assertThat(response.getDailyPlans().get(0).getDate()).isEqualTo(LocalDate.now().format(PLAN_DATE_FORMATTER));
        assertThat(response.getDailyPlans().get(0).getDate()).isNotEqualTo("05-20");
        assertThat(studyPlanDao.items).hasSize(1);
    }

    @Test
    void generateRuleModeShouldNotCallAi() {
        proficiencyRecordDao.records = List.of(proficiency("函数", 0.7, 8, 6, 2, 62, "NORMAL"));

        PlanResponse response = planService.generate(USER_ID, request(3, PlanModeEnum.RULE, List.of()));

        assertThat(aiProvider.generatePlanCalled).isFalse();
        assertThat(response.getGeneratedBy()).isEqualTo(PlanModeEnum.RULE);
        assertThat(response.getWeakTopics()).contains("函数");
        assertThat(response.getDailyPlans()).hasSize(3);
    }

    @Test
    void currentAndHistoryShouldReadSavedPlans() {
        PlanResponse generated = planService.generate(USER_ID, request(3, PlanModeEnum.RULE, List.of("指针")));

        PlanResponse current = planService.getCurrent(USER_ID);
        PageResult<PlanHistoryItemVo> history = planService.listHistory(USER_ID, 1, 10);

        assertThat(current.getPlanId()).isEqualTo(generated.getPlanId());
        assertThat(history.getTotal()).isEqualTo(1);
        assertThat(history.getItems()).hasSize(1);
        assertThat(history.getItems().get(0).getWeakTopics()).contains("指针");
    }

    @Test
    void currentShouldReturnNullWhenNoPlan() {
        assertThat(planService.getCurrent(USER_ID)).isNull();
    }

    @Test
    void currentShouldBackfillTimelineWhenStoredPlanJsonIsEmpty() {
        StudyPlan studyPlan = new StudyPlan();
        studyPlan.setId(9L);
        studyPlan.setUserId(USER_ID);
        studyPlan.setVersion(2);
        studyPlan.setDays(3);
        studyPlan.setGeneratedBy("AI");
        studyPlan.setSummary("根据数组和指针提问生成的计划。");
        studyPlan.setWeakTopicsJson("[\"数组\",\"指针\"]");
        studyPlan.setPlanJson("");
        studyPlan.setCreatedAt(LocalDateTime.now());
        studyPlan.setUpdatedAt(LocalDateTime.now());
        studyPlanDao.items.add(studyPlan);

        PlanResponse response = planService.getCurrent(USER_ID);

        assertThat(response.getDailyPlans()).hasSize(3);
        assertThat(response.getDailyPlans().get(0).getTasks()).isNotEmpty();
        assertThat(response.getDailyPlans().get(0).getTasks().get(0).getTitle()).contains("复盘");
    }

    @Test
    void generateShouldIgnoreAiCompletedFlagForNewPlanTasks() {
        aiProvider.planResponse = new PlanResponse(null, null, 3, PlanModeEnum.AI,
                "根据指针薄弱点生成的复盘计划。",
                List.of("指针"),
                List.of(
                        day(1, "复盘指针", "指针", true),
                        day(2, "练习指针", "指针", true),
                        day(3, "总结指针", "指针", true)),
                null);

        PlanResponse response = planService.generate(USER_ID, request(3, PlanModeEnum.AI, List.of("指针")));

        assertThat(response.getDailyPlans())
                .flatExtracting(DailyPlanVo::getTasks)
                .allMatch(task -> Boolean.FALSE.equals(task.getCompleted()));
    }

    private PlanGenerateRequest request(int days, PlanModeEnum mode, List<String> topics) {
        PlanGenerateRequest request = new PlanGenerateRequest();
        request.setDays(days);
        request.setMode(mode);
        request.setFocusTopics(topics);
        return request;
    }

    private PlanResponse aiPlan() {
        return new PlanResponse(null, null, 3, PlanModeEnum.AI,
                "根据指针和数组相关提问，先复盘数组名退化，再练习指针解引用。",
                List.of("指针", "数组"),
                List.of(
                        day(1, "复盘数组名退化", "数组"),
                        day(2, "练习指针解引用", "指针"),
                        day(3, "整理错因", "指针")),
                null);
    }

    private DailyPlanVo day(int dayIndex, String title, String topic) {
        return day(dayIndex, title, topic, false);
    }

    private DailyPlanVo day(int dayIndex, String title, String topic, boolean completed) {
        return new DailyPlanVo(dayIndex, "05-" + (19 + dayIndex), title, List.of(
                new PlanTaskVo(null, PlanTaskTypeEnum.CHAT_REVIEW, "复盘历史提问：" + title,
                        topic, DifficultyEnum.BASIC, 1, 15, completed),
                new PlanTaskVo(null, PlanTaskTypeEnum.PRACTICE, "完成" + topic + "代码阅读题",
                        topic, DifficultyEnum.MEDIUM, 4, 30, completed)));
    }

    private ChatHistory chatHistory(String question, String relatedTopic) {
        ChatHistory history = new ChatHistory();
        history.setId(1L);
        history.setUserId(USER_ID);
        history.setQuestion(question);
        history.setRelatedTopic(relatedTopic);
        history.setAnswerJson("""
                {"definition":"数组名在多数表达式中会退化为首元素地址。","principle":"数组不是普通指针变量。","example":"int a[3]; int *p = a;","pitfalls":["sizeof 数组和指针不同"]}
                """);
        history.setCreatedAt(LocalDateTime.now());
        history.setUpdatedAt(LocalDateTime.now());
        return history;
    }

    private ProficiencyRecord proficiency(String topic, double correctRate, int questionCount, int correctCount,
            int wrongCount, double score, String level) {
        ProficiencyRecord record = new ProficiencyRecord();
        record.setTopic(topic);
        record.setCorrectRate(BigDecimal.valueOf(correctRate));
        record.setQuestionCount(questionCount);
        record.setCorrectCount(correctCount);
        record.setWrongCount(wrongCount);
        record.setScore(BigDecimal.valueOf(score));
        record.setLevel(level);
        record.setCreatedAt(LocalDateTime.now());
        record.setUpdatedAt(LocalDateTime.now());
        return record;
    }

    private static class FakeAiProvider implements AiProvider {

        private boolean generatePlanCalled;
        private PlanGenerationContext lastContext;
        private PlanResponse planResponse;

        @Override
        public AnswerStructureVo answer(ChatRequest request) {
            return null;
        }

        @Override
        public List<PracticeQuestionDraft> generatePractice(PracticeGenerateRequest request) {
            return List.of();
        }

        @Override
        public PracticeJudgeResult judgePractice(PracticeQuestion question, PracticeSubmitRequest request,
                PracticeJudgeResult fallbackResult) {
            return fallbackResult;
        }

        @Override
        public PlanResponse generatePlan(PlanGenerateRequest request, PlanGenerationContext context) {
            generatePlanCalled = true;
            lastContext = context;
            return planResponse;
        }
    }

    private static class FakeChatHistoryDao implements ChatHistoryDao {

        private List<ChatHistory> items = List.of();

        @Override
        public int insert(ChatHistory chatHistory) {
            return 1;
        }

        @Override
        public List<ChatHistory> selectPageByUserId(Long userId, String keyword, Integer offset, Integer pageSize) {
            return items;
        }

        @Override
        public long countByUserId(Long userId, String keyword) {
            return items.size();
        }

        @Override
        public List<ChatHistory> selectRecentByUserId(Long userId, Integer limit) {
            return items;
        }
    }

    private static class FakeProficiencyRecordDao implements ProficiencyRecordDao {

        private List<ProficiencyRecord> records = List.of();

        @Override
        public List<ProficiencyRecord> selectByUserId(Long userId, String topic) {
            return records;
        }

        @Override
        public int upsert(ProficiencyRecord record) {
            return 1;
        }
    }

    private static class FakeStudyPlanDao implements StudyPlanDao {

        private final List<StudyPlan> items = new ArrayList<>();
        private long nextId = 1L;

        @Override
        public int insert(StudyPlan studyPlan) {
            studyPlan.setId(nextId++);
            items.add(studyPlan);
            return 1;
        }

        @Override
        public StudyPlan selectLatestByUserId(Long userId) {
            if (items.isEmpty()) {
                return null;
            }
            return items.get(items.size() - 1);
        }

        @Override
        public List<StudyPlan> selectPageByUserId(Long userId, Integer offset, Integer pageSize) {
            return items.stream().skip(offset).limit(pageSize).toList();
        }

        @Override
        public long countByUserId(Long userId) {
            return items.size();
        }

        @Override
        public int updatePlanJsonByIdAndUserId(Long id, Long userId, String planJson, LocalDateTime updatedAt) {
            for (StudyPlan item : items) {
                if (item.getId().equals(id) && item.getUserId().equals(userId)) {
                    item.setPlanJson(planJson);
                    item.setUpdatedAt(updatedAt);
                    return 1;
                }
            }
            return 0;
        }
    }
}
