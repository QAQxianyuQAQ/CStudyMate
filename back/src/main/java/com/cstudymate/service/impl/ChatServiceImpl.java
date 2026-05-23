package com.cstudymate.service.impl;

import com.cstudymate.common.constant.BusinessConstant;
import com.cstudymate.common.result.PageResult;
import com.cstudymate.infrastructure.ai.AiProvider;
import com.cstudymate.entity.ChatHistory;
import com.cstudymate.dao.ChatHistoryDao;
import com.cstudymate.dto.chat.ChatRequest;
import com.cstudymate.service.ChatService;
import com.cstudymate.vo.chat.AnswerStructureVo;
import com.cstudymate.vo.chat.ChatHistoryItemVo;
import com.cstudymate.vo.chat.ChatResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };

    private final AiProvider aiProvider;
    private final ChatHistoryDao chatHistoryDao;
    private final ObjectMapper objectMapper;
    private final PlatformTransactionManager transactionManager;

    @Override
    public ChatResponse ask(Long userId, ChatRequest request) {
        String question = normalizeText(request.getQuestion());
        String relatedTopic = normalizeText(request.getRelatedTopic());
        boolean useRag = Boolean.TRUE.equals(request.getUseRag());

        AnswerStructureVo answer = aiProvider.answer(request);
        if (answer == null) {
            answer = fallbackAnswer(question, null);
        }
        boolean fallback = isFallback(answer);
        List<String> sources = buildSources(relatedTopic, useRag, fallback);
        LocalDateTime now = LocalDateTime.now();
        Long chatId = saveHistory(userId, question, answer, sources, useRag, relatedTopic, fallback, now);
        log.info("保存问答历史成功，chatId={}, userId={}, useRag={}, fallback={}", chatId, userId, useRag, fallback);
        return new ChatResponse(chatId, question, answer, sources, fallback, now);
    }

    @Override
    public PageResult<ChatHistoryItemVo> listHistory(Long userId, Integer pageNo, Integer pageSize, String keyword) {
        int safePageNo = normalizePageNo(pageNo);
        int safePageSize = normalizePageSize(pageSize);
        int offset = (safePageNo - 1) * safePageSize;
        String trimmedKeyword = normalizeText(keyword);
        List<ChatHistoryItemVo> items = chatHistoryDao.selectPageByUserId(userId, trimmedKeyword, offset,
                safePageSize).stream()
                .map(this::toHistoryItem)
                .toList();
        long total = chatHistoryDao.countByUserId(userId, trimmedKeyword);
        return PageResult.of(safePageNo, safePageSize, total, items);
    }

    private Long saveHistory(Long userId, String question, AnswerStructureVo answer, List<String> sources,
            boolean useRag, String relatedTopic, boolean fallback, LocalDateTime now) {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        return transactionTemplate.execute(status -> {
            ChatHistory chatHistory = new ChatHistory();
            chatHistory.setUserId(userId);
            chatHistory.setQuestion(question);
            chatHistory.setAnswerJson(writeJson(answer));
            chatHistory.setSourcesJson(writeJson(sources));
            chatHistory.setUseRag(useRag);
            chatHistory.setRelatedTopic(relatedTopic);
            chatHistory.setFallback(fallback);
            chatHistory.setDeleted(false);
            chatHistory.setCreatedAt(now);
            chatHistory.setUpdatedAt(now);
            chatHistoryDao.insert(chatHistory);
            if (chatHistory.getId() == null) {
                throw new IllegalStateException("问答历史保存失败，未返回主键");
            }
            return chatHistory.getId();
        });
    }

    private ChatHistoryItemVo toHistoryItem(ChatHistory chatHistory) {
        return new ChatHistoryItemVo(
                chatHistory.getId(),
                chatHistory.getQuestion(),
                readAnswer(chatHistory.getAnswerJson()),
                readSources(chatHistory.getSourcesJson()),
                chatHistory.getUseRag(),
                chatHistory.getFallback(),
                chatHistory.getRelatedTopic(),
                chatHistory.getCreatedAt());
    }

    private AnswerStructureVo readAnswer(String answerJson) {
        if (!StringUtils.hasText(answerJson)) {
            return fallbackAnswer(null, null);
        }
        try {
            AnswerStructureVo answer = objectMapper.readValue(answerJson, AnswerStructureVo.class);
            if (answer.getPitfalls() == null) {
                answer.setPitfalls(Collections.emptyList());
            }
            if (!StringUtils.hasText(answer.getDefinition())
                    || !StringUtils.hasText(answer.getPrinciple())
                    || !StringUtils.hasText(answer.getExample())) {
                AnswerStructureVo fallback = fallbackAnswer(null, answerJson);
                fallback.setRawText(answerJson);
                return fallback;
            }
            return answer;
        } catch (JsonProcessingException exception) {
            log.warn("解析问答历史失败，使用兜底内容，message={}", exception.getMessage());
            return fallbackAnswer(null, answerJson);
        }
    }

    private List<String> readSources(String sourcesJson) {
        if (!StringUtils.hasText(sourcesJson)) {
            return Collections.emptyList();
        }
        try {
            List<String> sources = objectMapper.readValue(sourcesJson, STRING_LIST_TYPE);
            return sources == null ? Collections.emptyList() : sources;
        } catch (JsonProcessingException exception) {
            log.warn("解析问答来源失败，返回空列表，message={}", exception.getMessage());
            return Collections.emptyList();
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            log.error("问答历史序列化失败，valueType={}", value == null ? "null" : value.getClass().getSimpleName(),
                    exception);
            throw new IllegalStateException("问答历史序列化失败", exception);
        }
    }

    private boolean isFallback(AnswerStructureVo answer) {
        return answer == null || Boolean.TRUE.equals(answer.getLocalFallback());
    }

    private List<String> buildSources(String relatedTopic, boolean useRag, boolean fallback) {
        if (fallback) {
            return List.of("本地兜底");
        }
        if (useRag && StringUtils.hasText(relatedTopic)) {
            return List.of("RAG：" + relatedTopic);
        }
        return List.of("DeepSeek");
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

    private AnswerStructureVo fallbackAnswer(String question, String rawText) {
        String questionText = StringUtils.hasText(question) ? "问题：" + question + "。" : "";
        AnswerStructureVo answer = new AnswerStructureVo();
        answer.setDefinition("当前 AI 服务暂时不可用，先给出本地兜底讲解。");
        answer.setPrinciple(questionText + "可以从基础概念、语法规则、运行机制和常见边界条件四个角度理解。");
        answer.setExample("int main(void) {\n    return 0;\n}");
        answer.setPitfalls(List.of("如果需要更精细的讲解，可以重新提问。", "当前内容来自兜底逻辑，不是模型原始输出。"));
        answer.setRawText(StringUtils.hasText(rawText) ? rawText : "local_fallback");
        answer.setLocalFallback(true);
        return answer;
    }
}
