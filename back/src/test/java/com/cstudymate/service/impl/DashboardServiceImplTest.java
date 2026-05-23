package com.cstudymate.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import com.cstudymate.common.enums.DifficultyEnum;
import com.cstudymate.common.enums.HistoryTypeEnum;
import com.cstudymate.common.enums.PlanModeEnum;
import com.cstudymate.common.enums.PlanTaskTypeEnum;
import com.cstudymate.common.enums.TaskStatusEnum;
import com.cstudymate.common.vo.DailyTrendVo;
import com.cstudymate.dao.ChatHistoryDao;
import com.cstudymate.dao.DashboardDao;
import com.cstudymate.dao.HistoryDao;
import com.cstudymate.dao.PracticeSubmissionDao;
import com.cstudymate.dao.StudyPlanDao;
import com.cstudymate.entity.ChatHistory;
import com.cstudymate.entity.PracticeSubmission;
import com.cstudymate.entity.StudyPlan;
import com.cstudymate.vo.dashboard.DashboardOverviewVo;
import com.cstudymate.vo.dashboard.DashboardTopicPracticeCountVo;
import com.cstudymate.vo.diagnosis.TopicPracticeStatVo;
import com.cstudymate.vo.history.UnifiedHistoryRecordVo;
import com.cstudymate.vo.plan.DailyPlanVo;
import com.cstudymate.vo.plan.PlanTaskVo;
import com.cstudymate.vo.practice.PracticeHistoryItemVo;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DashboardServiceImplTest {

    private static final Long USER_ID = 1L;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("MM-dd");
    private static final TypeReference<List<DailyPlanVo>> DAILY_PLAN_LIST_TYPE = new TypeReference<>() {
    };

    private FakeChatHistoryDao chatHistoryDao;
    private FakePracticeSubmissionDao practiceSubmissionDao;
    private FakeStudyPlanDao studyPlanDao;
    private FakeDashboardDao dashboardDao;
    private FakeHistoryDao historyDao;
    private DashboardServiceImpl dashboardService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        chatHistoryDao = new FakeChatHistoryDao();
        practiceSubmissionDao = new FakePracticeSubmissionDao();
        studyPlanDao = new FakeStudyPlanDao();
        dashboardDao = new FakeDashboardDao();
        historyDao = new FakeHistoryDao();
        objectMapper = new ObjectMapper();
        dashboardService = new DashboardServiceImpl(chatHistoryDao, practiceSubmissionDao, studyPlanDao,
                dashboardDao, historyDao, objectMapper);
    }

    @Test
    void getOverviewShouldAggregateRealUserData() throws JsonProcessingException {
        chatHistoryDao.total = 3L;
        practiceSubmissionDao.topicStats = List.of(
                topicStat("指针", 5, 2, 3),
                topicStat("数组", 4, 4, 0));
        practiceSubmissionDao.dailyTrend = List.of(new DailyTrendVo(
                LocalDate.now().format(DATE_FORMATTER), 2, 0.5, 12));
        dashboardDao.studyDays = 4;
        dashboardDao.todayPracticeCounts = List.of(topicCount("指针", 2));
        studyPlanDao.latest = studyPlan();
        historyDao.records = List.of(historyRecord());

        DashboardOverviewVo overview = dashboardService.getOverview(USER_ID, 7);

        assertThat(overview.getStats().getTotalQuestions()).isEqualTo(3);
        assertThat(overview.getStats().getTotalPractices()).isEqualTo(9);
        assertThat(overview.getStats().getCorrectRate()).isEqualTo(0.6667);
        assertThat(overview.getStats().getStudyDays()).isEqualTo(4);
        assertThat(overview.getStats().getComprehensiveScore()).isEqualTo(47.2);
        assertThat(overview.getWeakPoints()).hasSize(1);
        assertThat(overview.getWeakPoints().get(0).getTopic()).isEqualTo("指针");
        assertThat(overview.getTodayTasks()).hasSize(1);
        assertThat(overview.getTodayTasks().get(0).getCompletedCount()).isEqualTo(2);
        assertThat(overview.getTodayTasks().get(0).getStatus()).isEqualTo(TaskStatusEnum.IN_PROGRESS);
        assertThat(overview.getTrend()).hasSize(7);
        assertThat(overview.getTrend().get(6).getQuestionCount()).isEqualTo(2);
        assertThat(overview.getRecentActivities()).hasSize(1);
        assertThat(overview.getRecentActivities().get(0).getRelatedId()).isEqualTo("1");
    }

    @Test
    void getOverviewShouldReturnEmptyDashboardWhenNoData() {
        DashboardOverviewVo overview = dashboardService.getOverview(USER_ID, 100);

        assertThat(overview.getStats().getTotalQuestions()).isZero();
        assertThat(overview.getStats().getTotalPractices()).isZero();
        assertThat(overview.getStats().getCorrectRate()).isZero();
        assertThat(overview.getWeakPoints()).isEmpty();
        assertThat(overview.getTodayTasks()).isEmpty();
        assertThat(overview.getTrend()).hasSize(30);
        assertThat(overview.getTrend()).allMatch(trend -> trend.getQuestionCount() == 0);
        assertThat(overview.getRecentActivities()).isEmpty();
    }

    @Test
    void completeReviewTaskShouldPersistCompletedState() throws JsonProcessingException {
        studyPlanDao.latest = reviewStudyPlan(false);

        dashboardService.completeReviewTask(USER_ID, "REVIEW-1");

        List<DailyPlanVo> dailyPlans = objectMapper.readValue(studyPlanDao.latest.getPlanJson(), DAILY_PLAN_LIST_TYPE);
        PlanTaskVo task = dailyPlans.get(0).getTasks().get(0);
        assertThat(task.getCompleted()).isTrue();
        DashboardOverviewVo overview = dashboardService.getOverview(USER_ID, 7);
        assertThat(overview.getTodayTasks()).hasSize(1);
        assertThat(overview.getTodayTasks().get(0).getTaskType()).isEqualTo(PlanTaskTypeEnum.CHAT_REVIEW);
        assertThat(overview.getTodayTasks().get(0).getCompletable()).isTrue();
        assertThat(overview.getTodayTasks().get(0).getStatus()).isEqualTo(TaskStatusEnum.DONE);
    }

    private TopicPracticeStatVo topicStat(String topic, int questionCount, int correctCount, int wrongCount) {
        TopicPracticeStatVo stat = new TopicPracticeStatVo();
        stat.setTopic(topic);
        stat.setQuestionCount(questionCount);
        stat.setCorrectCount(correctCount);
        stat.setWrongCount(wrongCount);
        stat.setCorrectRate(questionCount == 0 ? 0.0 : correctCount * 1.0 / questionCount);
        stat.setUpdatedAt(LocalDateTime.now());
        return stat;
    }

    private DashboardTopicPracticeCountVo topicCount(String topic, int count) {
        DashboardTopicPracticeCountVo value = new DashboardTopicPracticeCountVo();
        value.setTopic(topic);
        value.setPracticeCount(count);
        return value;
    }

    private StudyPlan studyPlan() throws JsonProcessingException {
        StudyPlan plan = new StudyPlan();
        plan.setId(1L);
        plan.setUserId(USER_ID);
        plan.setVersion(1);
        plan.setDays(3);
        plan.setGeneratedBy(PlanModeEnum.AI.name());
        plan.setSummary("优先强化指针。");
        plan.setPlanJson(objectMapper.writeValueAsString(List.of(new DailyPlanVo(
                1,
                LocalDate.now().format(DATE_FORMATTER),
                "指针专项",
                List.of(new PlanTaskVo("TASK-1", PlanTaskTypeEnum.PRACTICE,
                        "完成指针专项练习", "指针", DifficultyEnum.MEDIUM, 3, 30, false))))));
        plan.setCreatedAt(LocalDateTime.now());
        return plan;
    }

    private StudyPlan reviewStudyPlan(boolean completed) throws JsonProcessingException {
        StudyPlan plan = new StudyPlan();
        plan.setId(2L);
        plan.setUserId(USER_ID);
        plan.setVersion(2);
        plan.setDays(3);
        plan.setGeneratedBy(PlanModeEnum.AI.name());
        plan.setSummary("复盘历史提问。");
        plan.setPlanJson(objectMapper.writeValueAsString(List.of(new DailyPlanVo(
                1,
                LocalDate.now().format(DATE_FORMATTER),
                "复盘指针提问",
                List.of(new PlanTaskVo("REVIEW-1", PlanTaskTypeEnum.CHAT_REVIEW,
                        "复盘指针和数组的历史提问", "指针", DifficultyEnum.BASIC, 1, 15, completed))))));
        plan.setCreatedAt(LocalDateTime.now());
        return plan;
    }

    private UnifiedHistoryRecordVo historyRecord() {
        UnifiedHistoryRecordVo record = new UnifiedHistoryRecordVo();
        record.setHistoryId("CHAT-1");
        record.setType(HistoryTypeEnum.CHAT.name());
        record.setTitle("指针是什么？");
        record.setSummary("指针保存地址。");
        record.setRelatedId("1");
        record.setCreatedAt(LocalDateTime.now());
        return record;
    }

    private static class FakeChatHistoryDao implements ChatHistoryDao {

        private long total;

        @Override
        public int insert(ChatHistory chatHistory) {
            return 1;
        }

        @Override
        public List<ChatHistory> selectPageByUserId(Long userId, String keyword, Integer offset, Integer pageSize) {
            return List.of();
        }

        @Override
        public long countByUserId(Long userId, String keyword) {
            return total;
        }

        @Override
        public List<ChatHistory> selectRecentByUserId(Long userId, Integer limit) {
            return List.of();
        }
    }

    private static class FakePracticeSubmissionDao implements PracticeSubmissionDao {

        private List<TopicPracticeStatVo> topicStats = List.of();
        private List<DailyTrendVo> dailyTrend = List.of();

        @Override
        public int insert(PracticeSubmission submission) {
            return 1;
        }

        @Override
        public List<PracticeHistoryItemVo> selectPageByUserId(Long userId, Integer offset, Integer pageSize) {
            return List.of();
        }

        @Override
        public long countByUserId(Long userId) {
            return 0;
        }

        @Override
        public List<TopicPracticeStatVo> selectTopicStats(Long userId, String topic) {
            return topicStats;
        }

        @Override
        public List<DailyTrendVo> selectDailyTrend(Long userId, Integer days) {
            return dailyTrend;
        }
    }

    private static class FakeStudyPlanDao implements StudyPlanDao {

        private StudyPlan latest;

        @Override
        public int insert(StudyPlan studyPlan) {
            return 1;
        }

        @Override
        public StudyPlan selectLatestByUserId(Long userId) {
            return latest;
        }

        @Override
        public List<StudyPlan> selectPageByUserId(Long userId, Integer offset, Integer pageSize) {
            return latest == null ? List.of() : List.of(latest);
        }

        @Override
        public long countByUserId(Long userId) {
            return latest == null ? 0 : 1;
        }

        @Override
        public int updatePlanJsonByIdAndUserId(Long id, Long userId, String planJson, LocalDateTime updatedAt) {
            if (latest == null || !latest.getId().equals(id) || !latest.getUserId().equals(userId)) {
                return 0;
            }
            latest.setPlanJson(planJson);
            latest.setUpdatedAt(updatedAt);
            return 1;
        }
    }

    private static class FakeDashboardDao implements DashboardDao {

        private int studyDays;
        private List<DashboardTopicPracticeCountVo> todayPracticeCounts = List.of();

        @Override
        public int countStudyDays(Long userId) {
            return studyDays;
        }

        @Override
        public List<DashboardTopicPracticeCountVo> selectTodayPracticeCounts(Long userId) {
            return todayPracticeCounts;
        }
    }

    private static class FakeHistoryDao implements HistoryDao {

        private List<UnifiedHistoryRecordVo> records = List.of();

        @Override
        public List<UnifiedHistoryRecordVo> selectUnifiedHistory(Long userId, String type, String keyword,
                LocalDateTime startDateTime, LocalDateTime endDateTime, Integer offset, Integer pageSize) {
            return records;
        }

        @Override
        public long countUnifiedHistory(Long userId, String type, String keyword,
                LocalDateTime startDateTime, LocalDateTime endDateTime) {
            return records.size();
        }
    }
}
