package com.cstudymate.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import com.cstudymate.common.result.PageResult;
import com.cstudymate.dao.ChatHistoryDao;
import com.cstudymate.dto.chat.ChatRequest;
import com.cstudymate.dto.plan.PlanGenerateRequest;
import com.cstudymate.dto.practice.PracticeGenerateRequest;
import com.cstudymate.dto.practice.PracticeSubmitRequest;
import com.cstudymate.entity.ChatHistory;
import com.cstudymate.entity.PracticeQuestion;
import com.cstudymate.infrastructure.ai.AiProvider;
import com.cstudymate.infrastructure.ai.PlanGenerationContext;
import com.cstudymate.infrastructure.ai.PracticeJudgeResult;
import com.cstudymate.infrastructure.ai.PracticeQuestionDraft;
import com.cstudymate.vo.chat.AnswerStructureVo;
import com.cstudymate.vo.chat.ChatHistoryItemVo;
import com.cstudymate.vo.chat.ChatResponse;
import com.cstudymate.vo.plan.PlanResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

class ChatServiceImplTest {

    private static final Long USER_ID = 1L;
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };

    private FakeAiProvider aiProvider;
    private FakeChatHistoryDao chatHistoryDao;
    private ChatServiceImpl chatService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        aiProvider = new FakeAiProvider();
        chatHistoryDao = new FakeChatHistoryDao();
        objectMapper = new ObjectMapper();
        chatService = new ChatServiceImpl(aiProvider, chatHistoryDao, objectMapper, new NoopTransactionManager());
    }

    @Test
    void askShouldNotMarkRawAiAnswerAsFallback() throws Exception {
        AnswerStructureVo rawAnswer = answer("模型已返回内容，但未完全符合结构化格式", "原始模型回答");
        rawAnswer.setRawText("DeepSeek 原始回答");
        rawAnswer.setLocalFallback(false);
        aiProvider.answer = rawAnswer;

        ChatResponse response = chatService.ask(USER_ID, request(true, "指针"));

        assertThat(response.getFallback()).isFalse();
        assertThat(response.getSources()).containsExactly("RAG：指针");
        ChatHistory saved = chatHistoryDao.items.get(0);
        assertThat(saved.getFallback()).isFalse();
        assertThat(objectMapper.readValue(saved.getSourcesJson(), STRING_LIST_TYPE)).containsExactly("RAG：指针");
    }

    @Test
    void askShouldMarkLocalFallbackWhenAiReturnsNull() throws Exception {
        aiProvider.answer = null;

        ChatResponse response = chatService.ask(USER_ID, request(false, null));

        assertThat(response.getFallback()).isTrue();
        assertThat(response.getAnswer().getLocalFallback()).isTrue();
        assertThat(response.getSources()).containsExactly("本地兜底");
        assertThat(chatHistoryDao.items.get(0).getFallback()).isTrue();
    }

    @Test
    void listHistoryShouldPreserveSavedFallbackFlag() {
        AnswerStructureVo answer = answer("定义", "原理");
        answer.setLocalFallback(false);
        ChatHistory history = new ChatHistory();
        history.setId(9L);
        history.setUserId(USER_ID);
        history.setQuestion("指针是什么？");
        history.setAnswerJson(writeJson(answer));
        history.setSourcesJson(writeJson(List.of("DeepSeek")));
        history.setUseRag(false);
        history.setFallback(false);
        chatHistoryDao.items.add(history);

        PageResult<ChatHistoryItemVo> page = chatService.listHistory(USER_ID, 1, 10, null);

        assertThat(page.getItems()).hasSize(1);
        assertThat(page.getItems().get(0).getFallback()).isFalse();
        assertThat(page.getItems().get(0).getAnswer().getLocalFallback()).isFalse();
    }

    private ChatRequest request(boolean useRag, String relatedTopic) {
        ChatRequest request = new ChatRequest();
        request.setQuestion("C 语言中指针是什么？");
        request.setUseRag(useRag);
        request.setRelatedTopic(relatedTopic);
        return request;
    }

    private AnswerStructureVo answer(String definition, String principle) {
        AnswerStructureVo answer = new AnswerStructureVo();
        answer.setDefinition(definition);
        answer.setPrinciple(principle);
        answer.setExample("int *p;");
        answer.setPitfalls(List.of("不要解引用野指针"));
        return answer;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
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

    private static class FakeAiProvider implements AiProvider {

        private AnswerStructureVo answer;

        @Override
        public AnswerStructureVo answer(ChatRequest request) {
            return answer;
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
            return null;
        }
    }

    private static class FakeChatHistoryDao implements ChatHistoryDao {

        private final List<ChatHistory> items = new ArrayList<>();
        private long nextId = 1L;

        @Override
        public int insert(ChatHistory chatHistory) {
            chatHistory.setId(nextId++);
            items.add(chatHistory);
            return 1;
        }

        @Override
        public List<ChatHistory> selectPageByUserId(Long userId, String keyword, Integer offset, Integer pageSize) {
            return items.stream().skip(offset).limit(pageSize).toList();
        }

        @Override
        public long countByUserId(Long userId, String keyword) {
            return items.size();
        }

        @Override
        public List<ChatHistory> selectRecentByUserId(Long userId, Integer limit) {
            return items.stream().limit(limit).toList();
        }
    }
}
