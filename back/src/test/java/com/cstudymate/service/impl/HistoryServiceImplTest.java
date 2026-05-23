package com.cstudymate.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cstudymate.common.enums.HistoryTypeEnum;
import com.cstudymate.common.exception.BizException;
import com.cstudymate.common.result.PageResult;
import com.cstudymate.dao.HistoryDao;
import com.cstudymate.vo.history.UnifiedHistoryItemVo;
import com.cstudymate.vo.history.UnifiedHistoryRecordVo;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HistoryServiceImplTest {

    private static final Long USER_ID = 1L;

    private FakeHistoryDao historyDao;
    private HistoryServiceImpl historyService;

    @BeforeEach
    void setUp() {
        historyDao = new FakeHistoryDao();
        historyService = new HistoryServiceImpl(historyDao, new ObjectMapper());
    }

    @Test
    void listUnifiedHistoryShouldNormalizeFiltersAndParseMetadata() {
        historyDao.records = List.of(record());
        historyDao.total = 1L;

        PageResult<UnifiedHistoryItemVo> result = historyService.listUnifiedHistory(USER_ID, 0, 100,
                " chat ", " 指针 ", "2026-05-01", "2026-05-04");

        assertThat(result.getPageNo()).isEqualTo(1);
        assertThat(result.getPageSize()).isEqualTo(50);
        assertThat(result.getTotal()).isEqualTo(1);
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getType()).isEqualTo(HistoryTypeEnum.CHAT);
        assertThat(result.getItems().get(0).getMetadata()).containsEntry("question", "指针是什么？");
        assertThat(historyDao.lastType).isEqualTo("CHAT");
        assertThat(historyDao.lastKeyword).isEqualTo("指针");
        assertThat(historyDao.lastStartDateTime).isEqualTo(LocalDateTime.of(2026, 5, 1, 0, 0));
        assertThat(historyDao.lastEndDateTime).isEqualTo(LocalDateTime.of(2026, 5, 5, 0, 0));
        assertThat(historyDao.lastOffset).isZero();
        assertThat(historyDao.lastPageSize).isEqualTo(50);
    }

    @Test
    void listUnifiedHistoryShouldRejectInvalidType() {
        assertThatThrownBy(() -> historyService.listUnifiedHistory(USER_ID, 1, 10,
                "UNKNOWN", null, null, null))
                .isInstanceOf(BizException.class)
                .hasMessage("历史类型只能是 CHAT、PRACTICE 或 PLAN");
    }

    @Test
    void listUnifiedHistoryShouldRejectInvalidDate() {
        assertThatThrownBy(() -> historyService.listUnifiedHistory(USER_ID, 1, 10,
                "CHAT", null, "2026/05/01", null))
                .isInstanceOf(BizException.class)
                .hasMessage("日期格式应为 yyyy-MM-dd");
    }

    private UnifiedHistoryRecordVo record() {
        UnifiedHistoryRecordVo record = new UnifiedHistoryRecordVo();
        record.setHistoryId("CHAT-1");
        record.setType("CHAT");
        record.setTitle("指针问题");
        record.setSummary("指针基础定义");
        record.setRelatedId("1");
        record.setMetadataJson("{\"question\":\"指针是什么？\",\"useRag\":1}");
        record.setCreatedAt(LocalDateTime.of(2026, 5, 4, 12, 0));
        return record;
    }

    private static class FakeHistoryDao implements HistoryDao {

        private List<UnifiedHistoryRecordVo> records = List.of();
        private long total;
        private String lastType;
        private String lastKeyword;
        private LocalDateTime lastStartDateTime;
        private LocalDateTime lastEndDateTime;
        private Integer lastOffset;
        private Integer lastPageSize;

        @Override
        public List<UnifiedHistoryRecordVo> selectUnifiedHistory(Long userId, String type, String keyword,
                LocalDateTime startDateTime, LocalDateTime endDateTime, Integer offset, Integer pageSize) {
            this.lastType = type;
            this.lastKeyword = keyword;
            this.lastStartDateTime = startDateTime;
            this.lastEndDateTime = endDateTime;
            this.lastOffset = offset;
            this.lastPageSize = pageSize;
            return records;
        }

        @Override
        public long countUnifiedHistory(Long userId, String type, String keyword,
                LocalDateTime startDateTime, LocalDateTime endDateTime) {
            return total;
        }
    }
}
