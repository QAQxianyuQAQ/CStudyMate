package com.cstudymate.service.impl;

import com.cstudymate.common.constant.BusinessConstant;
import com.cstudymate.common.enums.ErrorCode;
import com.cstudymate.common.enums.HistoryTypeEnum;
import com.cstudymate.common.exception.BizException;
import com.cstudymate.common.result.PageResult;
import com.cstudymate.dao.HistoryDao;
import com.cstudymate.service.HistoryService;
import com.cstudymate.vo.history.UnifiedHistoryItemVo;
import com.cstudymate.vo.history.UnifiedHistoryRecordVo;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@Slf4j
@RequiredArgsConstructor
public class HistoryServiceImpl implements HistoryService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final HistoryDao historyDao;
    private final ObjectMapper objectMapper;

    @Override
    public PageResult<UnifiedHistoryItemVo> listUnifiedHistory(Long userId, Integer pageNo, Integer pageSize,
            String type, String keyword, String startDate, String endDate) {
        int safePageNo = normalizePageNo(pageNo);
        int safePageSize = normalizePageSize(pageSize);
        int offset = (safePageNo - 1) * safePageSize;
        String normalizedType = normalizeType(type);
        String trimmedKeyword = normalizeText(keyword);
        LocalDateTime startDateTime = parseStartDate(startDate);
        LocalDateTime endDateTime = parseEndDate(endDate);

        List<UnifiedHistoryItemVo> items = historyDao.selectUnifiedHistory(userId, normalizedType, trimmedKeyword,
                startDateTime, endDateTime, offset, safePageSize)
                .stream()
                .map(this::toItem)
                .toList();
        long total = historyDao.countUnifiedHistory(userId, normalizedType, trimmedKeyword, startDateTime, endDateTime);
        return PageResult.of(safePageNo, safePageSize, total, items);
    }

    private UnifiedHistoryItemVo toItem(UnifiedHistoryRecordVo record) {
        return new UnifiedHistoryItemVo(
                record.getHistoryId(),
                HistoryTypeEnum.valueOf(record.getType()),
                record.getTitle(),
                record.getSummary(),
                record.getRelatedId(),
                readMetadata(record),
                record.getCreatedAt());
    }

    private Map<String, Object> readMetadata(UnifiedHistoryRecordVo record) {
        if (!StringUtils.hasText(record.getMetadataJson())) {
            return Collections.emptyMap();
        }
        try {
            Map<String, Object> metadata = objectMapper.readValue(record.getMetadataJson(), MAP_TYPE);
            return metadata == null ? Collections.emptyMap() : metadata;
        } catch (JsonProcessingException exception) {
            log.warn("解析历史记录扩展信息失败，historyId={}, message={}", record.getHistoryId(), exception.getMessage());
            return Collections.emptyMap();
        }
    }

    private String normalizeType(String type) {
        String normalizedType = normalizeText(type);
        if (normalizedType == null) {
            return null;
        }
        String upperType = normalizedType.toUpperCase(Locale.ROOT);
        try {
            HistoryTypeEnum.valueOf(upperType);
            return upperType;
        } catch (IllegalArgumentException exception) {
            throw new BizException(ErrorCode.BAD_REQUEST, "历史类型只能是 CHAT、PRACTICE 或 PLAN");
        }
    }

    private LocalDateTime parseStartDate(String value) {
        String text = normalizeText(value);
        if (text == null) {
            return null;
        }
        return parseDate(text).atStartOfDay();
    }

    private LocalDateTime parseEndDate(String value) {
        String text = normalizeText(value);
        if (text == null) {
            return null;
        }
        return parseDate(text).plusDays(1).atStartOfDay();
    }

    private LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException exception) {
            throw new BizException(ErrorCode.BAD_REQUEST, "日期格式应为 yyyy-MM-dd");
        }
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

    private String normalizeText(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
