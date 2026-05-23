package com.cstudymate.service.impl;

import com.cstudymate.common.constant.BusinessConstant;
import com.cstudymate.common.enums.DifficultyEnum;
import com.cstudymate.common.enums.ErrorCode;
import com.cstudymate.common.enums.QuestionTypeEnum;
import com.cstudymate.common.exception.BizException;
import com.cstudymate.common.result.PageResult;
import com.cstudymate.dao.PracticeQuestionDao;
import com.cstudymate.dao.PracticeSubmissionDao;
import com.cstudymate.dto.practice.PracticeGenerateRequest;
import com.cstudymate.dto.practice.PracticeSubmitRequest;
import com.cstudymate.entity.PracticeQuestion;
import com.cstudymate.entity.PracticeSubmission;
import com.cstudymate.infrastructure.ai.AiProvider;
import com.cstudymate.infrastructure.ai.PracticeJudgeResult;
import com.cstudymate.infrastructure.ai.PracticeQuestionDraft;
import com.cstudymate.service.PracticeService;
import com.cstudymate.vo.practice.PracticeGenerateResponse;
import com.cstudymate.vo.practice.PracticeHistoryItemVo;
import com.cstudymate.vo.practice.PracticeQuestionVo;
import com.cstudymate.vo.practice.PracticeSubmitResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Slf4j
@RequiredArgsConstructor
public class PracticeServiceImpl implements PracticeService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final int FULL_SCORE = 100;
    private static final int PASS_SCORE = 60;
    private static final DateTimeFormatter SESSION_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };

    private final PracticeQuestionDao practiceQuestionDao;
    private final PracticeSubmissionDao practiceSubmissionDao;
    private final ObjectMapper objectMapper;
    private final AiProvider aiProvider;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PracticeGenerateResponse generate(Long userId, PracticeGenerateRequest request) {
        String topic = normalizeRequiredText(request.getTopic(), "知识点不能为空");
        DifficultyEnum difficulty = request.getDifficulty();
        int count = request.getCount();
        List<QuestionTypeEnum> questionTypes = normalizeQuestionTypes(request.getQuestionTypes());
        LocalDateTime now = LocalDateTime.now();
        String sessionId = buildSessionId(now);
        List<PracticeQuestionDraft> drafts = buildQuestionDrafts(request, topic, difficulty, count, questionTypes);

        List<PracticeQuestion> questions = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            PracticeQuestionDraft draft = drafts.get(index);
            PracticeQuestion question = new PracticeQuestion();
            question.setPracticeId(buildPracticeId(now, index + 1));
            question.setSessionId(sessionId);
            question.setUserId(userId);
            question.setTopic(topic);
            question.setDifficulty(difficulty.name());
            question.setQuestionType(draft.questionType().name());
            question.setStem(draft.stem());
            question.setOptionsJson(writeJson(draft.options()));
            question.setCodeSnippet(draft.codeSnippet());
            question.setStandardAnswer(draft.standardAnswer());
            question.setDeleted(false);
            question.setCreatedAt(now);
            question.setUpdatedAt(now);
            questions.add(question);
        }

        practiceQuestionDao.insertBatch(questions);
        log.info("生成练习成功，userId={}, topic={}, difficulty={}, count={}", userId, topic, difficulty, count);
        return new PracticeGenerateResponse(sessionId, topic, difficulty,
                questions.stream().map(this::toQuestionVo).toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PracticeSubmitResponse submit(Long userId, PracticeSubmitRequest request) {
        PracticeQuestion question = practiceQuestionDao.selectByPracticeId(userId, request.getPracticeId());
        if (question == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "练习题不存在或无权访问");
        }

        String answer = normalizeRequiredText(request.getAnswer(), "答案不能为空");
        PracticeJudgeResult ruleEvaluation = evaluateByRule(question, answer);
        PracticeJudgeResult evaluation = aiProvider.judgePractice(question, request, ruleEvaluation);
        LocalDateTime now = LocalDateTime.now();

        PracticeSubmission submission = new PracticeSubmission();
        submission.setUserId(userId);
        submission.setPracticeId(question.getPracticeId());
        submission.setAnswer(answer);
        submission.setCorrect(Boolean.TRUE.equals(evaluation.correct()));
        submission.setScore(BigDecimal.valueOf(evaluation.score()).setScale(2, RoundingMode.HALF_UP));
        submission.setReason(evaluation.reason());
        submission.setImprovement(evaluation.improvement());
        submission.setWeakPointsJson(writeJson(safeWeakPoints(evaluation.correct(), evaluation.weakPoints(), question)));
        submission.setDeleted(false);
        submission.setCreatedAt(now);
        submission.setUpdatedAt(now);
        practiceSubmissionDao.insert(submission);

        log.info("提交练习成功，userId={}, practiceId={}, correct={}, score={}", userId, question.getPracticeId(),
                submission.getCorrect(), evaluation.score());
        return new PracticeSubmitResponse(submission.getId(), question.getPracticeId(), submission.getCorrect(),
                evaluation.score(), evaluation.reason(), evaluation.improvement(), question.getStandardAnswer(),
                safeWeakPoints(evaluation.correct(), evaluation.weakPoints(), question), now);
    }

    @Override
    public PageResult<PracticeHistoryItemVo> listHistory(Long userId, Integer pageNo, Integer pageSize) {
        int safePageNo = normalizePageNo(pageNo);
        int safePageSize = normalizePageSize(pageSize);
        int offset = (safePageNo - 1) * safePageSize;
        List<PracticeHistoryItemVo> items = practiceSubmissionDao.selectPageByUserId(userId, offset, safePageSize);
        long total = practiceSubmissionDao.countByUserId(userId);
        return PageResult.of(safePageNo, safePageSize, total, items);
    }

    @Override
    public PracticeQuestionVo getQuestion(Long userId, String practiceId) {
        PracticeQuestion question = practiceQuestionDao.selectByPracticeId(userId,
                normalizeRequiredText(practiceId, "练习编号不能为空"));
        if (question == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "练习题不存在或无权访问");
        }
        return toQuestionVo(question);
    }

    private PracticeQuestionVo toQuestionVo(PracticeQuestion question) {
        return new PracticeQuestionVo(
                question.getPracticeId(),
                question.getTopic(),
                DifficultyEnum.valueOf(question.getDifficulty()),
                QuestionTypeEnum.valueOf(question.getQuestionType()),
                question.getStem(),
                readStringList(question.getOptionsJson()),
                question.getCodeSnippet(),
                question.getCreatedAt());
    }

    private List<PracticeQuestionDraft> buildQuestionDrafts(PracticeGenerateRequest request, String topic,
            DifficultyEnum difficulty, int count, List<QuestionTypeEnum> questionTypes) {
        List<PracticeQuestionDraft> aiDrafts = sanitizeAiDrafts(aiProvider.generatePractice(request), topic,
                difficulty, questionTypes);
        List<PracticeQuestionDraft> drafts = new ArrayList<>(aiDrafts);
        Set<String> stems = new HashSet<>();
        drafts.forEach(draft -> stems.add(normalizeForMatch(draft.stem())));
        int templateIndex = 1;
        while (drafts.size() < count) {
            QuestionTypeEnum questionType = questionTypes.get(drafts.size() % questionTypes.size());
            PracticeQuestionDraft draft = buildFallbackDraft(topic, difficulty, questionType, templateIndex++);
            if (stems.add(normalizeForMatch(draft.stem()))) {
                drafts.add(draft);
            }
        }
        return drafts.stream().limit(count).toList();
    }

    private List<PracticeQuestionDraft> sanitizeAiDrafts(List<PracticeQuestionDraft> drafts, String topic,
            DifficultyEnum difficulty, List<QuestionTypeEnum> questionTypes) {
        if (drafts == null || drafts.isEmpty()) {
            return List.of();
        }
        List<PracticeQuestionDraft> result = new ArrayList<>();
        Set<String> stems = new HashSet<>();
        for (PracticeQuestionDraft draft : drafts) {
            if (draft == null || !StringUtils.hasText(draft.stem()) || !StringUtils.hasText(draft.standardAnswer())) {
                continue;
            }
            QuestionTypeEnum questionType = draft.questionType() == null ? questionTypes.get(0) : draft.questionType();
            if (!questionTypes.contains(questionType)) {
                questionType = questionTypes.get(result.size() % questionTypes.size());
            }
            String stem = draft.stem().trim();
            if (!stems.add(normalizeForMatch(stem))) {
                continue;
            }
            String codeSnippet = normalizeCodeSnippet(questionType, draft.codeSnippet(), topic);
            String standardAnswer = ensureAnswerMatchesQuestion(draft.standardAnswer(), stem, codeSnippet, topic,
                    difficulty);
            result.add(new PracticeQuestionDraft(questionType, stem,
                    draft.options() == null ? List.of() : draft.options(), codeSnippet, standardAnswer));
        }
        return result;
    }

    private String normalizeCodeSnippet(QuestionTypeEnum questionType, String codeSnippet, String topic) {
        if ((QuestionTypeEnum.CODE_READING.equals(questionType) || QuestionTypeEnum.DEBUGGING.equals(questionType))
                && !StringUtils.hasText(codeSnippet)) {
            return buildCodeSnippet(topic, QuestionTypeEnum.CODE_READING.equals(questionType));
        }
        return StringUtils.hasText(codeSnippet) ? codeSnippet.trim() : null;
    }

    private String ensureAnswerMatchesQuestion(String standardAnswer, String stem, String codeSnippet, String topic,
            DifficultyEnum difficulty) {
        StringBuilder builder = new StringBuilder(standardAnswer.trim());
        if (!normalizeForMatch(builder.toString()).contains(normalizeForMatch(topic))) {
            builder.append(" 本题考查 ").append(topic).append("。");
        }
        if (StringUtils.hasText(codeSnippet) && builder.length() < 30) {
            builder.append(" 需要结合代码逐步说明执行过程、输出结果或错误原因。");
        }
        builder.append(" 难度 ").append(difficulty.name()).append(" 下应说明关键依据。");
        return builder.toString();
    }

    private PracticeQuestionDraft buildFallbackDraft(String topic, DifficultyEnum difficulty,
            QuestionTypeEnum questionType, int index) {
        PracticeTemplate template = buildTemplate(topic, difficulty, questionType, index);
        return new PracticeQuestionDraft(questionType, template.stem(), template.options(), template.codeSnippet(),
                template.standardAnswer());
    }

    private PracticeJudgeResult evaluateByRule(PracticeQuestion question, String answer) {
        List<String> keywords = extractKeywords(question.getStandardAnswer(), question.getTopic());
        String normalizedAnswer = normalizeForMatch(answer);
        int hitCount = 0;
        for (String keyword : keywords) {
            if (normalizedAnswer.contains(normalizeForMatch(keyword))) {
                hitCount++;
            }
        }
        int score = calculateScore(question, answer, keywords, hitCount);
        boolean correct = score >= 75;
        List<String> weakPoints = correct ? Collections.emptyList() : List.of(question.getTopic(), question.getQuestionType());
        String reason = buildReason(score, hitCount, keywords.size(), question);
        String improvement = buildImprovement(score, question);
        return new PracticeJudgeResult(correct, score, reason, improvement, weakPoints);
    }

    private int calculateScore(PracticeQuestion question, String answer, List<String> keywords, int hitCount) {
        if (!StringUtils.hasText(answer)) {
            return 0;
        }
        if (keywords.isEmpty()) {
            return answer.trim().length() >= 20 ? PASS_SCORE : 40;
        }
        int keywordScore = (int) Math.round(hitCount * 65.0 / keywords.size());
        int lengthScore = answer.trim().length() >= minAnswerLength(question.getQuestionType()) ? 25 : 15;
        int effortScore = containsReasoningSignal(answer) ? 10 : 0;
        int baselineScore = answer.trim().length() >= 8 ? 35 : 20;
        int score = Math.max(baselineScore, keywordScore + lengthScore + effortScore);
        if (hitCount > 0 && answer.trim().length() >= 12) {
            score = Math.max(score, 62);
        }
        if (hitCount >= Math.max(1, keywords.size() / 2)) {
            score = Math.max(score, 75);
        }
        return Math.min(FULL_SCORE, score);
    }

    private boolean containsReasoningSignal(String answer) {
        return answer.contains("因为") || answer.contains("所以") || answer.contains("输出")
                || answer.contains("原因") || answer.contains("修改") || answer.contains("规则");
    }

    private List<String> safeWeakPoints(Boolean correct, List<String> weakPoints, PracticeQuestion question) {
        if (Boolean.TRUE.equals(correct)) {
            return Collections.emptyList();
        }
        if (weakPoints == null || weakPoints.isEmpty()) {
            return List.of(question.getTopic());
        }
        return weakPoints;
    }

    private int minAnswerLength(String questionType) {
        if (QuestionTypeEnum.CONCEPT.name().equals(questionType)) {
            return 20;
        }
        if (QuestionTypeEnum.CODE_READING.name().equals(questionType)) {
            return 12;
        }
        return 16;
    }

    private String buildReason(int score, int hitCount, int keywordCount, PracticeQuestion question) {
        if (score >= 85) {
            return "答案覆盖了 " + question.getTopic() + " 的主要判分点，关键概念和解释较完整。";
        }
        if (score >= PASS_SCORE) {
            return "答案命中了 " + hitCount + "/" + keywordCount + " 个关键点，但对 "
                    + question.getTopic() + " 的解释还不够完整。";
        }
        return "答案与参考要点匹配较少，建议先复盘 " + question.getTopic() + " 的基础规则后再作答。";
    }

    private String buildImprovement(int score, PracticeQuestion question) {
        if (score >= 85) {
            return "可以继续补充边界条件、代码运行过程或易错场景，让答案更严谨。";
        }
        if (score >= PASS_SCORE) {
            return "建议围绕参考答案补齐缺失关键词，并用一段小代码说明判断依据。";
        }
        return "建议先阅读题干和代码片段，明确题型要求，再按“概念、规则、示例、结论”组织答案。";
    }

    private List<String> extractKeywords(String standardAnswer, String topic) {
        List<String> keywords = new ArrayList<>();
        if (StringUtils.hasText(topic)) {
            keywords.add(topic);
        }
        if (!StringUtils.hasText(standardAnswer)) {
            return keywords;
        }
        for (String part : standardAnswer.split("[，。；;、\\s]+")) {
            String keyword = part.trim();
            if (keyword.length() >= 2 && keyword.length() <= 16 && !keywords.contains(keyword)) {
                keywords.add(keyword);
            }
        }
        return keywords.stream().limit(8).toList();
    }

    private PracticeTemplate buildTemplate(String topic, DifficultyEnum difficulty, QuestionTypeEnum questionType,
            int index) {
        return switch (questionType) {
            case CONCEPT -> buildConceptTemplate(topic, difficulty, index);
            case SHORT_ANSWER -> buildShortAnswerTemplate(topic, difficulty, index);
            case CODE_READING -> buildCodeReadingTemplate(topic, difficulty, index);
            case DEBUGGING -> buildDebuggingTemplate(topic, difficulty, index);
        };
    }

    private PracticeTemplate buildConceptTemplate(String topic, DifficultyEnum difficulty, int index) {
        String stem = "请说明“" + topic + "”在 C 语言中的核心概念，并结合一个容易混淆的点进行解释。";
        String answer = "应说明 " + topic + " 的定义、适用场景、语法规则，并指出常见误区。难度 "
                + difficulty.name() + " 下需要给出清晰边界和示例。";
        return new PracticeTemplate(stem, List.of(), null, answer);
    }

    private PracticeTemplate buildShortAnswerTemplate(String topic, DifficultyEnum difficulty, int index) {
        String stem = "围绕“" + topic + "”写出一个短答案：它解决什么问题，使用时需要注意什么？";
        String answer = topic + " 的短答案应包含用途、关键语法、注意事项和一个简短例子。";
        return new PracticeTemplate(stem, List.of(), null, answer);
    }

    private PracticeTemplate buildCodeReadingTemplate(String topic, DifficultyEnum difficulty, int index) {
        String code = buildCodeSnippet(topic, true);
        String stem = "阅读下面代码，写出输出结果或关键执行过程，并解释它体现了“" + topic + "”的哪条规则。";
        String answer = buildCodeReadingAnswer(topic);
        return new PracticeTemplate(stem, List.of(), code, answer);
    }

    private PracticeTemplate buildDebuggingTemplate(String topic, DifficultyEnum difficulty, int index) {
        String code = buildCodeSnippet(topic, false);
        String stem = "下面代码与“" + topic + "”相关。请指出问题、说明原因，并给出修改方式。";
        String answer = buildDebuggingAnswer(topic);
        return new PracticeTemplate(stem, List.of(), code, answer);
    }

    private String buildCodeSnippet(String topic, boolean readable) {
        String normalizedTopic = topic == null ? "" : topic;
        if (normalizedTopic.contains("指针")) {
            return readable
                    ? "int value = 10;\nint *p = &value;\nprintf(\"%d\", *p);"
                    : "int *p;\nprintf(\"%d\", *p);";
        }
        if (normalizedTopic.contains("数组")) {
            return readable
                    ? "int nums[3] = {1, 2, 3};\nprintf(\"%d\", nums[1]);"
                    : "int nums[3] = {1, 2, 3};\nprintf(\"%d\", nums[3]);";
        }
        if (normalizedTopic.contains("函数")) {
            return readable
                    ? "int add(int a, int b) {\n    return a + b;\n}\nprintf(\"%d\", add(2, 3));"
                    : "int add(int a, int b) {\n    int sum = a + b;\n}\nprintf(\"%d\", add(2, 3));";
        }
        if (normalizedTopic.contains("结构体")) {
            return readable
                    ? "struct Student { int age; } stu = {18};\nprintf(\"%d\", stu.age);"
                    : "struct Student { int age; } stu = {18};\nprintf(\"%d\", stu->age);";
        }
        if (normalizedTopic.contains("内存")) {
            return readable
                    ? "int *p = malloc(sizeof(int));\nif (p != NULL) {\n    *p = 10;\n    free(p);\n}"
                    : "int *p = malloc(sizeof(int));\n*p = 10;";
        }
        return readable
                ? "int x = 3;\nprintf(\"%d\", x + 1);"
                : "int x;\nprintf(\"%d\", x);";
    }

    private String buildCodeReadingAnswer(String topic) {
        String normalizedTopic = topic == null ? "" : topic;
        if (normalizedTopic.contains("指针")) {
            return "输出 10。p 保存 value 的地址，*p 表示解引用读取 value 的值。";
        }
        if (normalizedTopic.contains("数组")) {
            return "输出 2。数组下标从 0 开始，nums[1] 访问第二个元素。";
        }
        if (normalizedTopic.contains("函数")) {
            return "输出 5。函数 add 接收两个参数并返回它们的和。";
        }
        if (normalizedTopic.contains("结构体")) {
            return "输出 18。结构体变量使用点运算符访问成员。";
        }
        if (normalizedTopic.contains("内存")) {
            return "代码动态申请一个 int 空间，判空后写入 10，并在使用后 free 释放。";
        }
        return "应说明代码输出结果，并解释变量初始化、表达式计算和 printf 输出过程。";
    }

    private String buildDebuggingAnswer(String topic) {
        String normalizedTopic = topic == null ? "" : topic;
        if (normalizedTopic.contains("指针")) {
            return "问题是 p 未初始化就解引用。应让 p 指向有效变量或动态内存后再使用。";
        }
        if (normalizedTopic.contains("数组")) {
            return "问题是访问 nums[3] 越界。长度为 3 的数组合法下标是 0 到 2。";
        }
        if (normalizedTopic.contains("函数")) {
            return "问题是函数声明返回 int 却没有 return。应 return sum。";
        }
        if (normalizedTopic.contains("结构体")) {
            return "问题是 stu 是结构体变量不是指针，应使用 stu.age；只有结构体指针才用 ->。";
        }
        if (normalizedTopic.contains("内存")) {
            return "问题是 malloc 后没有判空且缺少 free。应判空、使用后释放，避免空指针和内存泄漏。";
        }
        return "应指出未初始化变量或边界错误，说明原因并给出修正代码。";
    }

    private List<QuestionTypeEnum> normalizeQuestionTypes(List<QuestionTypeEnum> questionTypes) {
        if (questionTypes == null || questionTypes.isEmpty()) {
            return List.of(QuestionTypeEnum.CONCEPT, QuestionTypeEnum.CODE_READING);
        }
        return questionTypes;
    }

    private String normalizeRequiredText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new BizException(ErrorCode.BAD_REQUEST, message);
        }
        return value.trim();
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

    private String buildSessionId(LocalDateTime now) {
        return "PRACTICE-SESSION-" + SESSION_TIME_FORMATTER.format(now) + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private String buildPracticeId(LocalDateTime now, int index) {
        return "PRACTICE-" + SESSION_TIME_FORMATTER.format(now) + "-" + String.format("%02d", index) + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            log.error("练习数据序列化失败，valueType={}", value == null ? "null" : value.getClass().getSimpleName(),
                    exception);
            throw new IllegalStateException("练习数据序列化失败", exception);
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
            log.warn("解析练习选项失败，返回空列表，message={}", exception.getMessage());
            return Collections.emptyList();
        }
    }

    private String normalizeForMatch(String value) {
        if (value == null) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    private record PracticeTemplate(String stem, List<String> options, String codeSnippet, String standardAnswer) {
    }

}
