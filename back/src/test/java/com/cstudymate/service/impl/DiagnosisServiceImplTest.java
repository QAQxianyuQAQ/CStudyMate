package com.cstudymate.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import com.cstudymate.common.enums.PriorityEnum;
import com.cstudymate.common.enums.ProficiencyLevelEnum;
import com.cstudymate.common.vo.DailyTrendVo;
import com.cstudymate.dao.PracticeSubmissionDao;
import com.cstudymate.dao.ProficiencyRecordDao;
import com.cstudymate.entity.PracticeSubmission;
import com.cstudymate.entity.ProficiencyRecord;
import com.cstudymate.vo.diagnosis.ProficiencyResponse;
import com.cstudymate.vo.diagnosis.ProgressResponse;
import com.cstudymate.vo.diagnosis.TopicPracticeStatVo;
import com.cstudymate.vo.practice.PracticeHistoryItemVo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DiagnosisServiceImplTest {

    private static final Long USER_ID = 1L;
    private static final DateTimeFormatter TREND_DATE_FORMATTER = DateTimeFormatter.ofPattern("MM-dd");

    private FakePracticeSubmissionDao practiceSubmissionDao;
    private FakeProficiencyRecordDao proficiencyRecordDao;
    private DiagnosisServiceImpl diagnosisService;

    @BeforeEach
    void setUp() {
        practiceSubmissionDao = new FakePracticeSubmissionDao();
        proficiencyRecordDao = new FakeProficiencyRecordDao();
        diagnosisService = new DiagnosisServiceImpl(practiceSubmissionDao, proficiencyRecordDao);
    }

    @Test
    void getProficiencyShouldAggregateTopicStatsAndSyncRecords() {
        practiceSubmissionDao.topicStats = List.of(
                topicStat("指针", 10, 7, 3),
                topicStat("数组", 5, 5, 0));

        ProficiencyResponse response = diagnosisService.getProficiency(USER_ID, " 指针 ");

        assertThat(practiceSubmissionDao.lastTopic).isEqualTo("指针");
        assertThat(response.getOverview().getQuestionCount()).isEqualTo(15);
        assertThat(response.getOverview().getCorrectCount()).isEqualTo(12);
        assertThat(response.getOverview().getCorrectRate()).isEqualTo(0.8);
        assertThat(response.getOverview().getComprehensiveScore()).isEqualTo(60.0);
        assertThat(response.getRecords()).hasSize(2);
        assertThat(response.getRecords().get(0).getTopic()).isEqualTo("指针");
        assertThat(response.getRecords().get(0).getScore()).isEqualTo(50);
        assertThat(response.getRecords().get(0).getLevel()).isEqualTo(ProficiencyLevelEnum.WEAK);
        assertThat(proficiencyRecordDao.records).extracting(ProficiencyRecord::getTopic)
                .containsExactly("指针", "数组");
    }

    @Test
    void getProgressShouldReturnWeakTopicsFullTrendAndSuggestions() {
        String today = LocalDate.now().format(TREND_DATE_FORMATTER);
        practiceSubmissionDao.topicStats = List.of(
                topicStat("指针", 10, 4, 6),
                topicStat("数组", 8, 7, 1));
        practiceSubmissionDao.dailyTrend = List.of(new DailyTrendVo(today, 3, 0.6667, 18));

        ProgressResponse response = diagnosisService.getProgress(USER_ID, 3);

        assertThat(practiceSubmissionDao.lastDays).isEqualTo(2);
        assertThat(response.getTotalQuestions()).isEqualTo(18);
        assertThat(response.getCompletedPracticeCount()).isEqualTo(18);
        assertThat(response.getWeakTopics()).hasSize(2);
        assertThat(response.getWeakTopics().get(0).getTopic()).isEqualTo("指针");
        assertThat(response.getWeakTopics().get(0).getPriority()).isEqualTo(PriorityEnum.HIGH);
        assertThat(response.getTrend()).hasSize(3);
        assertThat(response.getTrend().get(0).getQuestionCount()).isZero();
        assertThat(response.getTrend().get(2).getDate()).isEqualTo(today);
        assertThat(response.getSuggestions()).anyMatch(suggestion -> suggestion.contains("指针"));
        assertThat(proficiencyRecordDao.records).hasSize(2);
    }

    @Test
    void getProgressShouldHandleEmptyData() {
        practiceSubmissionDao.topicStats = List.of();
        practiceSubmissionDao.dailyTrend = List.of();

        ProgressResponse response = diagnosisService.getProgress(USER_ID, null);

        assertThat(practiceSubmissionDao.lastDays).isEqualTo(6);
        assertThat(response.getTotalQuestions()).isZero();
        assertThat(response.getWeakTopics()).isEmpty();
        assertThat(response.getTrend()).hasSize(7);
        assertThat(response.getTrend()).allMatch(trend -> trend.getQuestionCount() == 0);
        assertThat(response.getSuggestions()).contains("先完成一组基础练习，系统会根据提交结果生成诊断。");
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

    private static class FakePracticeSubmissionDao implements PracticeSubmissionDao {

        private List<TopicPracticeStatVo> topicStats = List.of();
        private List<DailyTrendVo> dailyTrend = List.of();
        private String lastTopic;
        private Integer lastDays;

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
            this.lastTopic = topic;
            return topicStats;
        }

        @Override
        public List<DailyTrendVo> selectDailyTrend(Long userId, Integer days) {
            this.lastDays = days;
            return dailyTrend;
        }
    }

    private static class FakeProficiencyRecordDao implements ProficiencyRecordDao {

        private final List<ProficiencyRecord> records = new ArrayList<>();

        @Override
        public List<ProficiencyRecord> selectByUserId(Long userId, String topic) {
            return records;
        }

        @Override
        public int upsert(ProficiencyRecord record) {
            records.add(record);
            return 1;
        }
    }
}
