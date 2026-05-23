package com.cstudymate.infrastructure.ai;

import com.cstudymate.common.enums.DifficultyEnum;
import com.cstudymate.common.enums.PlanModeEnum;
import com.cstudymate.common.enums.PlanTaskTypeEnum;
import com.cstudymate.common.enums.QuestionTypeEnum;
import com.cstudymate.dto.chat.ChatRequest;
import com.cstudymate.entity.PracticeQuestion;
import com.cstudymate.vo.chat.AnswerStructureVo;
import com.cstudymate.dto.plan.PlanGenerateRequest;
import com.cstudymate.vo.plan.DailyPlanVo;
import com.cstudymate.vo.plan.PlanResponse;
import com.cstudymate.vo.plan.PlanTaskVo;
import com.cstudymate.dto.practice.PracticeGenerateRequest;
import com.cstudymate.dto.practice.PracticeSubmitRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@Slf4j
@RequiredArgsConstructor
public class DeepSeekClient implements AiProvider {

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private static final String CHAT_COMPLETIONS_PATH = "/chat/completions";
    private static final String LOCAL_FALLBACK_MARKER = "local_fallback";
    private static final int QUESTION_MAX_LENGTH = 2000;
    private static final int RAW_TEXT_MAX_LENGTH = 4000;
    private static final int PRACTICE_PROMPT_MAX_LENGTH = 3000;
    private static final int PLAN_PROMPT_MAX_LENGTH = 4200;
    private static final DateTimeFormatter PLAN_DATE_FORMATTER = DateTimeFormatter.ofPattern("MM-dd");
    private static final String SYSTEM_PROMPT = """
            你是 C 语言课程学习助手。
            必须紧扣用户的原始问题作答，不能复用通用模板，也不能只给泛泛的学习建议。
            如果用户问题变化，你的 definition、principle、example 和 pitfalls 都必须随问题变化。
            example 必须给出与原始问题直接相关的 C 语言代码或代码片段。
            只输出 JSON 对象，不要输出 Markdown、代码块围栏、前后缀解释或多余文本。
            必须返回且仅返回以下英文 key：
            definition：针对本问题的概念定义；
            principle：针对本问题的规则、原理或执行过程；
            example：针对本问题的 C 语言代码示例；
            pitfalls：针对本问题的常见误区列表。
            """;

    private final ObjectMapper objectMapper;

    @Value("${deepseek.base-url:https://api.deepseek.com}")
    private String baseUrl;

    @Value("${deepseek.api-key:}")
    private String apiKey;

    @Value("${deepseek.model:deepseek-chat}")
    private String model;

    @Value("${deepseek.timeout-seconds:30}")
    private Integer timeoutSeconds;

    @Override
    public AnswerStructureVo answer(ChatRequest request) {
        if (!StringUtils.hasText(apiKey)) {
            log.warn("未配置 DeepSeek API Key，返回本地兜底问答");
            return fallbackAnswer(request.getQuestion(), null);
        }
        try {
            String responseBody = sendChatCompletion(request);
            String content = extractContent(responseBody);
            if (!StringUtils.hasText(content)) {
                log.warn("DeepSeek 问答返回空内容，使用兜底问答");
                return fallbackAnswer(request.getQuestion(), responseBody);
            }
            AnswerStructureVo answer = parseAnswer(content, request.getQuestion(), content);
            if (answer == null) {
                return fallbackAnswer(request.getQuestion(), content);
            }
            log.info("DeepSeek 问答调用成功，questionLength={}", safeLength(request.getQuestion()));
            return answer;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            log.warn("DeepSeek 问答调用被中断，使用兜底问答，message={}", exception.getMessage());
            return fallbackAnswer(request.getQuestion(), exception.getMessage());
        } catch (Exception exception) {
            log.warn("DeepSeek 问答调用失败，使用兜底问答，message={}", exception.getMessage());
            return fallbackAnswer(request.getQuestion(), exception.getMessage());
        }
    }

    @Override
    public List<PracticeQuestionDraft> generatePractice(PracticeGenerateRequest request) {
        if (!StringUtils.hasText(apiKey)) {
            log.warn("未配置 DeepSeek API Key，练习出题返回空结果");
            return List.of();
        }
        try {
            String responseBody = sendPracticeCompletion(buildPracticeGeneratePrompt(request), 0.72, 3200);
            String content = extractContent(responseBody);
            List<PracticeQuestionDraft> drafts = parsePracticeDrafts(content, request);
            log.info("DeepSeek 练习出题成功，topic={}, count={}", request.getTopic(), drafts.size());
            return drafts;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            log.warn("DeepSeek 练习出题被中断，返回空结果，message={}", exception.getMessage());
            return List.of();
        } catch (Exception exception) {
            log.warn("DeepSeek 练习出题失败，返回空结果，message={}", exception.getMessage());
            return List.of();
        }
    }

    @Override
    public PracticeJudgeResult judgePractice(PracticeQuestion question, PracticeSubmitRequest request,
            PracticeJudgeResult fallbackResult) {
        if (!StringUtils.hasText(apiKey)) {
            log.warn("未配置 DeepSeek API Key，使用规则判题结果");
            return fallbackResult;
        }
        try {
            String responseBody = sendPracticeCompletion(buildPracticeJudgePrompt(question, request, fallbackResult),
                    0.25, 1400);
            String content = extractContent(responseBody);
            PracticeJudgeResult result = parsePracticeJudgeResult(content, fallbackResult);
            log.info("DeepSeek 练习判题成功，practiceId={}, score={}", question.getPracticeId(), result.score());
            return result;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            log.warn("DeepSeek 练习判题被中断，使用规则判题结果，message={}", exception.getMessage());
            return fallbackResult;
        } catch (Exception exception) {
            log.warn("DeepSeek 练习判题失败，使用规则判题结果，message={}", exception.getMessage());
            return fallbackResult;
        }
    }

    @Override
    public PlanResponse generatePlan(PlanGenerateRequest request, PlanGenerationContext context) {
        if (!StringUtils.hasText(apiKey)) {
            log.warn("未配置 DeepSeek API Key，学习计划返回空结果");
            return null;
        }
        try {
            String responseBody = sendPlanCompletion(buildPlanPrompt(request, context));
            String content = extractContent(responseBody);
            PlanResponse plan = parsePlanResponse(content, request);
            log.info("DeepSeek 学习计划生成成功，days={}, dailyPlanCount={}", request.getDays(),
                    plan == null || plan.getDailyPlans() == null ? 0 : plan.getDailyPlans().size());
            return plan;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            log.warn("DeepSeek 学习计划生成被中断，返回规则兜底，message={}", exception.getMessage());
            return null;
        } catch (Exception exception) {
            log.warn("DeepSeek 学习计划生成失败，返回规则兜底，message={}", exception.getMessage());
            return null;
        }
    }

    private String sendChatCompletion(ChatRequest request) throws Exception {
        return sendCompletion(buildRequestBody(request), resolveTimeoutSeconds());
    }

    private String sendPracticeCompletion(String prompt, double temperature, int maxTokens) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", List.of(
                Map.of("role", "system", "content", """
                        你是 C 语言课程练习系统。
                        必须只输出 JSON 对象，不要输出 Markdown、代码块围栏、解释性前后缀或多余文本。
                        出题必须严格围绕用户指定的 topic、difficulty、questionTypes。
                        批改必须宽容、公正，优先看学生是否掌握核心思想，不要机械要求与参考答案逐字一致。
                        """),
                Map.of("role", "user", "content", limit(prompt, PRACTICE_PROMPT_MAX_LENGTH))));
        body.put("temperature", temperature);
        body.put("max_tokens", maxTokens);
        body.put("response_format", Map.of("type", "json_object"));
        return sendCompletion(objectMapper.writeValueAsString(body), resolveTimeoutSeconds());
    }

    private String sendPlanCompletion(String prompt) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", List.of(
                Map.of("role", "system", "content", """
                        你是 C 语言课程学习计划教练。
                        必须根据用户最近提问、AI 解答解析、练习掌握度和用户指定重点生成个性化计划。
                        禁止输出套话模板，禁止每天只换知识点但任务完全一样。
                        每天必须有不同学习动作，并明确复盘哪类历史提问、练哪类题、整理什么错因。
                        只输出 JSON 对象，不要输出 Markdown、代码块围栏、解释性前后缀或多余文本。
                        """),
                Map.of("role", "user", "content", limit(prompt, PLAN_PROMPT_MAX_LENGTH))));
        body.put("temperature", 0.68);
        body.put("max_tokens", 2800);
        body.put("response_format", Map.of("type", "json_object"));
        return sendCompletion(objectMapper.writeValueAsString(body), resolvePlanTimeoutSeconds());
    }

    private String sendCompletion(String requestBody, int timeoutSecondsValue) throws Exception {
        HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(buildChatCompletionUrl()))
                .timeout(Duration.ofSeconds(timeoutSecondsValue))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = HTTP_CLIENT.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            log.warn("DeepSeek 接口返回非 2xx 状态，statusCode={}", response.statusCode());
            throw new IllegalStateException("DeepSeek 接口返回异常状态");
        }
        return response.body();
    }

    private String buildRequestBody(ChatRequest request) throws JsonProcessingException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", List.of(
                Map.of("role", "system", "content", SYSTEM_PROMPT),
                Map.of("role", "user", "content", buildUserPrompt(request))));
        body.put("temperature", 0.45);
        body.put("max_tokens", 1600);
        body.put("response_format", Map.of("type", "json_object"));
        return objectMapper.writeValueAsString(body);
    }

    private String buildUserPrompt(ChatRequest request) {
        String question = limit(request.getQuestion(), QUESTION_MAX_LENGTH);
        StringBuilder builder = new StringBuilder();
        builder.append("请只围绕下面这个原始问题生成结构化讲解。");
        builder.append("\n原始问题：").append(question);
        builder.append("\n输出要求：");
        builder.append("\n1. definition 必须点明该问题具体问的概念，不要写通用开场。");
        builder.append("\n2. principle 必须解释该问题涉及的具体语法规则、内存模型或执行过程。");
        builder.append("\n3. example 必须给出与该问题直接相关的 C 代码，不要固定返回 int main(void) 空模板。");
        builder.append("\n4. pitfalls 必须列出与该问题直接相关的误区。");
        if (StringUtils.hasText(request.getRelatedTopic())) {
            builder.append("\n用户选择的关联知识点仅作辅助，不得覆盖原始问题：")
                    .append(request.getRelatedTopic().trim());
        } else {
            builder.append("\n用户未选择关联知识点，请根据原始问题自行识别。");
        }
        builder.append("\n是否启用 RAG：").append(Boolean.TRUE.equals(request.getUseRag()) ? "是" : "否");
        return builder.toString();
    }

    private String buildPracticeGeneratePrompt(PracticeGenerateRequest request) {
        StringBuilder builder = new StringBuilder();
        builder.append("请生成 C 语言练习题，返回 JSON：");
        builder.append("{\"questions\":[{\"questionType\":\"CONCEPT|SHORT_ANSWER|CODE_READING|DEBUGGING\",");
        builder.append("\"stem\":\"题干\",\"options\":[],\"codeSnippet\":\"可为空\",\"standardAnswer\":\"参考答案\"}]}。");
        builder.append("\n硬性要求：");
        builder.append("\n1. 必须生成 ").append(request.getCount()).append(" 道题，题干不得重复，代码片段不得重复。");
        builder.append("\n2. 每道题的 standardAnswer 必须逐题对应 stem 和 codeSnippet，不能泛泛而谈。");
        builder.append("\n3. 题目必须适合大学生 C 语言学习，不能包含教师端、工程部署或非 C 语言内容。");
        builder.append("\n4. CODE_READING 必须给 codeSnippet 并要求写输出或执行过程。");
        builder.append("\n5. DEBUGGING 必须给有明确错误的 codeSnippet，并要求指出错误和修改。");
        builder.append("\n6. CONCEPT 与 SHORT_ANSWER 不要照抄同一句题干，要换考查角度。");
        builder.append("\n7. options 当前返回空数组，暂不生成选择题。");
        builder.append("\n参数：");
        builder.append("\ntopic=").append(request.getTopic());
        builder.append("\ndifficulty=").append(request.getDifficulty());
        builder.append("\nquestionTypes=").append(request.getQuestionTypes());
        builder.append("\ncount=").append(request.getCount());
        return builder.toString();
    }

    private String buildPracticeJudgePrompt(PracticeQuestion question, PracticeSubmitRequest request,
            PracticeJudgeResult fallbackResult) {
        StringBuilder builder = new StringBuilder();
        builder.append("请批改学生的 C 语言练习答案，返回 JSON：");
        builder.append("{\"isCorrect\":true|false,\"score\":0-100,\"reason\":\"判题原因\",");
        builder.append("\"improvement\":\"改进建议\",\"weakPoints\":[\"薄弱点\"]}。");
        builder.append("\n评分要求：");
        builder.append("\n1. 不要过于严苛，学生表达不同但核心思想正确，应给 80 分以上。");
        builder.append("\n2. 答案部分正确、方向合理但缺少细节，应给 60-79 分。");
        builder.append("\n3. 只有明显答非所问、关键概念错误或空泛时，才给 60 分以下。");
        builder.append("\n4. isCorrect 表示是否达到基本掌握，建议 score >= 75 时为 true。");
        builder.append("\n5. reason 必须解释学生答案中哪些点正确、哪些点缺失。");
        builder.append("\n6. improvement 必须给具体可操作建议，不能只说继续努力。");
        builder.append("\n题目信息：");
        builder.append("\ntopic=").append(question.getTopic());
        builder.append("\ndifficulty=").append(question.getDifficulty());
        builder.append("\nquestionType=").append(question.getQuestionType());
        builder.append("\nstem=").append(question.getStem());
        if (StringUtils.hasText(question.getCodeSnippet())) {
            builder.append("\ncodeSnippet=\n").append(question.getCodeSnippet());
        }
        builder.append("\nstandardAnswer=").append(question.getStandardAnswer());
        builder.append("\nstudentAnswer=").append(request.getAnswer());
        builder.append("\n规则判题初值：score=").append(fallbackResult.score())
                .append(", correct=").append(fallbackResult.correct())
                .append(", reason=").append(fallbackResult.reason());
        return builder.toString();
    }

    private String buildPlanPrompt(PlanGenerateRequest request, PlanGenerationContext context) {
        StringBuilder builder = new StringBuilder();
        builder.append("请为 C 语言学习者生成 ").append(request.getDays()).append(" 天学习计划，返回 JSON：");
        builder.append("{\"summary\":\"计划摘要\",\"weakTopics\":[\"知识点\"],");
        builder.append("\"dailyPlans\":[{\"dayIndex\":1,\"date\":\"MM-dd\",\"title\":\"当天标题\",");
        builder.append("\"objective\":\"当天学习目标\",\"reviewQuestion\":\"对应历史问题或诊断依据\",");
        builder.append("\"tasks\":[{\"type\":\"CHAT_REVIEW|PRACTICE|SUMMARY\",\"title\":\"任务标题\",");
        builder.append("\"topic\":\"知识点\",\"difficulty\":\"BASIC|MEDIUM|HARD\",\"targetCount\":1,");
        builder.append("\"estimatedMinutes\":20,\"completed\":false,\"reason\":\"为什么安排这个任务\"}]}]}。");
        builder.append("\n硬性要求：");
        builder.append("\n1. dailyPlans 必须刚好 ").append(request.getDays()).append(" 天，每天 2 到 3 个任务。");
        builder.append("\n2. summary 必须提到用户历史提问或练习薄弱点，不要写泛泛的学习宣言。");
        builder.append("\n3. CHAT_REVIEW 任务必须对应最近提问或问答解析中的概念，不要写“复习基础知识”这种空话。");
        builder.append("\n4. PRACTICE 任务必须说明题型倾向，如概念题、代码阅读题、纠错题或简答题。");
        builder.append("\n5. SUMMARY 任务必须说明要整理的错因、易错点或验证代码。");
        builder.append("\n6. 任务难度要结合 correctRate、wrongCount、score，不要一律 MEDIUM。");
        builder.append("\n7. 如果历史数据少，可以做起步计划，但仍要围绕 focusTopics。");
        builder.append("\n8. title 必须能直接显示在前端时间线上，不能为空，不能只写“学习任务”。");
        builder.append("\n9. task.title 应包含具体动作，例如“复盘数组名退化问题并写 sizeof 对比代码”。");
        builder.append("\n10. 只允许输出 dailyPlans，不要改名为 markdown、table 或纯文本。");
        builder.append("\n用户指定重点：").append(context.focusTopics());
        builder.append("\n练习掌握度：");
        if (context.topicSignals().isEmpty()) {
            builder.append("\n暂无练习诊断记录。");
        } else {
            for (TopicLearningSignal signal : context.topicSignals()) {
                builder.append("\n- topic=").append(signal.topic())
                        .append(", correctRate=").append(signal.correctRate())
                        .append(", questionCount=").append(signal.questionCount())
                        .append(", wrongCount=").append(signal.wrongCount())
                        .append(", score=").append(signal.score())
                        .append(", level=").append(signal.level());
            }
        }
        builder.append("\n最近问答解析：");
        if (context.chatSignals().isEmpty()) {
            builder.append("\n暂无问答历史。");
        } else {
            int index = 1;
            for (ChatLearningSignal signal : context.chatSignals()) {
                builder.append("\n").append(index++).append(". question=").append(limit(signal.question(), 180));
                builder.append("\n   relatedTopic=").append(signal.relatedTopic());
                builder.append("\n   definition=").append(limit(signal.definition(), 160));
                builder.append("\n   principle=").append(limit(signal.principle(), 240));
                builder.append("\n   pitfalls=").append(signal.pitfalls());
            }
        }
        return builder.toString();
    }

    private String extractContent(String responseBody) throws JsonProcessingException {
        JsonNode root = objectMapper.readTree(responseBody);
        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            return null;
        }
        JsonNode message = choices.get(0).path("message");
        String content = message.path("content").asText(null);
        return cleanModelContent(content);
    }

    private AnswerStructureVo parseAnswer(String content, String question, String rawText) {
        String cleanedContent = cleanModelContent(content);
        String jsonContent = extractJsonObject(cleanedContent);
        if (!StringUtils.hasText(jsonContent)) {
            log.warn("DeepSeek 问答结果不是 JSON，保留原始回答，questionLength={}", safeLength(question));
            return rawTextAnswer(question, cleanedContent);
        }
        try {
            JsonNode root = objectMapper.readTree(jsonContent);
            JsonNode answerNode = root.has("answer") && root.path("answer").isObject() ? root.path("answer") : root;
            AnswerStructureVo answer = new AnswerStructureVo();
            answer.setDefinition(readText(answerNode, "definition", "定义", "concept", "summary"));
            answer.setPrinciple(readText(answerNode, "principle", "原理", "explanation", "analysis"));
            answer.setExample(readText(answerNode, "example", "示例", "示例代码", "code", "codeExample"));
            answer.setPitfalls(readStringList(answerNode, "pitfalls", "易错点", "commonMistakes", "mistakes"));
            if (!StringUtils.hasText(answer.getDefinition())
                    || !StringUtils.hasText(answer.getPrinciple())
                    || !StringUtils.hasText(answer.getExample())) {
                log.warn("DeepSeek 问答 JSON 字段不完整，保留原始回答，questionLength={}", safeLength(question));
                return rawTextAnswer(question, cleanedContent);
            }
            if (answer.getPitfalls() == null) {
                answer.setPitfalls(List.of());
            }
            answer.setRawText(null);
            answer.setLocalFallback(false);
            return answer;
        } catch (Exception exception) {
            log.warn("DeepSeek 问答结果解析失败，保留原始回答，message={}", exception.getMessage());
            return rawTextAnswer(question, StringUtils.hasText(rawText) ? rawText : cleanedContent);
        }
    }

    private List<PracticeQuestionDraft> parsePracticeDrafts(String content, PracticeGenerateRequest request)
            throws JsonProcessingException {
        String jsonContent = extractJsonObject(cleanModelContent(content));
        if (!StringUtils.hasText(jsonContent)) {
            return List.of();
        }
        JsonNode root = objectMapper.readTree(jsonContent);
        JsonNode questionsNode = root.path("questions");
        if (!questionsNode.isArray()) {
            questionsNode = root.path("items");
        }
        if (!questionsNode.isArray()) {
            return List.of();
        }
        List<PracticeQuestionDraft> drafts = new ArrayList<>();
        for (JsonNode questionNode : questionsNode) {
            QuestionTypeEnum questionType = parseQuestionType(readText(questionNode, "questionType", "type"),
                    request);
            String stem = readText(questionNode, "stem", "question", "title");
            String standardAnswer = readText(questionNode, "standardAnswer", "answer", "referenceAnswer");
            if (!StringUtils.hasText(stem) || !StringUtils.hasText(standardAnswer)) {
                continue;
            }
            drafts.add(new PracticeQuestionDraft(
                    questionType,
                    stem,
                    readStringList(questionNode, "options"),
                    readText(questionNode, "codeSnippet", "code", "codeBlock"),
                    standardAnswer));
        }
        return drafts;
    }

    private PracticeJudgeResult parsePracticeJudgeResult(String content, PracticeJudgeResult fallbackResult)
            throws JsonProcessingException {
        String jsonContent = extractJsonObject(cleanModelContent(content));
        if (!StringUtils.hasText(jsonContent)) {
            return fallbackResult;
        }
        JsonNode root = objectMapper.readTree(jsonContent);
        Boolean correct = readBoolean(root, fallbackResult.correct(), "isCorrect", "correct");
        Integer score = normalizeScore(readInteger(root, fallbackResult.score(), "score"));
        String reason = readText(root, "reason", "analysis", "comment");
        String improvement = readText(root, "improvement", "suggestion", "advice");
        List<String> weakPoints = readStringList(root, "weakPoints", "weaknesses");
        if (!StringUtils.hasText(reason)) {
            reason = fallbackResult.reason();
        }
        if (!StringUtils.hasText(improvement)) {
            improvement = fallbackResult.improvement();
        }
        return new PracticeJudgeResult(correct, score, reason, improvement,
                weakPoints.isEmpty() ? fallbackResult.weakPoints() : weakPoints);
    }

    private PlanResponse parsePlanResponse(String content, PlanGenerateRequest request) throws JsonProcessingException {
        String jsonContent = extractJsonObject(cleanModelContent(content));
        if (!StringUtils.hasText(jsonContent)) {
            return null;
        }
        JsonNode root = objectMapper.readTree(jsonContent);
        JsonNode dailyPlansNode = findFirstArray(root, "dailyPlans", "plans", "timeline", "schedule", "days");
        if (!dailyPlansNode.isArray()) {
            return null;
        }
        List<DailyPlanVo> dailyPlans = new ArrayList<>();
        int dayIndex = 1;
        for (JsonNode dayNode : dailyPlansNode) {
            JsonNode tasksNode = findFirstArray(dayNode, "tasks", "taskList", "items", "actions");
            List<PlanTaskVo> tasks = parsePlanTasks(tasksNode, dayIndex);
            dailyPlans.add(new DailyPlanVo(
                    readInteger(dayNode, dayIndex, "dayIndex", "day", "index"),
                    readText(dayNode, "date", "dayDate", "dateLabel"),
                    readText(dayNode, "title", "name", "theme", "objective", "goal"),
                    tasks));
            dayIndex++;
        }
        return new PlanResponse(null, null, request.getDays(), PlanModeEnum.AI,
                readText(root, "summary", "overview", "reason"),
                readStringList(root, "weakTopics", "topics", "focusTopics"),
                dailyPlans,
                null);
    }

    private List<PlanTaskVo> parsePlanTasks(JsonNode tasksNode, int dayIndex) {
        if (!tasksNode.isArray()) {
            return List.of();
        }
        List<PlanTaskVo> tasks = new ArrayList<>();
        for (JsonNode taskNode : tasksNode) {
            PlanTaskTypeEnum type = parsePlanTaskType(readText(taskNode, "type", "taskType"));
            tasks.add(new PlanTaskVo(
                    readText(taskNode, "taskId", "id"),
                    type,
                    readText(taskNode, "title", "name", "action", "description", "reason"),
                    readText(taskNode, "topic", "knowledgePoint"),
                    parseDifficulty(readText(taskNode, "difficulty")),
                    readInteger(taskNode, type == PlanTaskTypeEnum.PRACTICE ? 4 : 1, "targetCount", "count", "amount"),
                    readInteger(taskNode, type == PlanTaskTypeEnum.PRACTICE ? 30 : 15,
                            "estimatedMinutes", "minutes", "duration"),
                    readBoolean(taskNode, false, "completed")));
        }
        return tasks;
    }

    private JsonNode findFirstArray(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode valueNode = node.path(fieldName);
            if (valueNode.isArray()) {
                return valueNode;
            }
        }
        return objectMapper.createArrayNode();
    }

    private PlanTaskTypeEnum parsePlanTaskType(String value) {
        if (StringUtils.hasText(value)) {
            try {
                return PlanTaskTypeEnum.valueOf(value.trim().toUpperCase());
            } catch (IllegalArgumentException exception) {
                log.warn("DeepSeek 返回未知计划任务类型，value={}", value);
            }
        }
        return PlanTaskTypeEnum.PRACTICE;
    }

    private DifficultyEnum parseDifficulty(String value) {
        if (StringUtils.hasText(value)) {
            try {
                return DifficultyEnum.valueOf(value.trim().toUpperCase());
            } catch (IllegalArgumentException exception) {
                log.warn("DeepSeek 返回未知任务难度，value={}", value);
            }
        }
        return DifficultyEnum.MEDIUM;
    }

    private QuestionTypeEnum parseQuestionType(String value, PracticeGenerateRequest request) {
        if (StringUtils.hasText(value)) {
            try {
                return QuestionTypeEnum.valueOf(value.trim().toUpperCase());
            } catch (IllegalArgumentException exception) {
                log.warn("DeepSeek 返回未知题型，value={}", value);
            }
        }
        if (request.getQuestionTypes() != null && !request.getQuestionTypes().isEmpty()) {
            return request.getQuestionTypes().get(0);
        }
        return QuestionTypeEnum.SHORT_ANSWER;
    }

    private Boolean readBoolean(JsonNode node, Boolean fallbackValue, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode valueNode = node.path(fieldName);
            if (valueNode.isBoolean()) {
                return valueNode.asBoolean();
            }
            if (valueNode.isTextual() && StringUtils.hasText(valueNode.asText())) {
                String text = valueNode.asText().trim().toLowerCase();
                if ("true".equals(text) || "正确".equals(text) || "yes".equals(text)) {
                    return true;
                }
                if ("false".equals(text) || "错误".equals(text) || "no".equals(text)) {
                    return false;
                }
            }
        }
        return fallbackValue;
    }

    private Integer readInteger(JsonNode node, Integer fallbackValue, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode valueNode = node.path(fieldName);
            if (valueNode.isNumber()) {
                return valueNode.asInt();
            }
            if (valueNode.isTextual() && valueNode.asText().trim().matches("\\d+")) {
                return Integer.valueOf(valueNode.asText().trim());
            }
        }
        return fallbackValue;
    }

    private Integer normalizeScore(Integer score) {
        if (score == null) {
            return 0;
        }
        if (score < 0) {
            return 0;
        }
        return Math.min(score, 100);
    }

    private String readText(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode valueNode = node.path(fieldName);
            if (valueNode.isTextual() && StringUtils.hasText(valueNode.asText())) {
                return valueNode.asText().trim();
            }
        }
        return null;
    }

    private List<String> readStringList(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode valueNode = node.path(fieldName);
            if (valueNode.isArray()) {
                List<String> values = new ArrayList<>();
                valueNode.forEach(item -> {
                    if (item.isTextual() && StringUtils.hasText(item.asText())) {
                        values.add(item.asText().trim());
                    }
                });
                return values;
            }
            if (valueNode.isTextual() && StringUtils.hasText(valueNode.asText())) {
                return splitPitfalls(valueNode.asText());
            }
        }
        return List.of();
    }

    private List<String> splitPitfalls(String text) {
        if (!StringUtils.hasText(text)) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (String item : text.split("[\\n；;]")) {
            String cleaned = item.replaceFirst("^\\s*[-*\\d.、]+\\s*", "").trim();
            if (StringUtils.hasText(cleaned)) {
                values.add(cleaned);
            }
        }
        return values.isEmpty() ? List.of(text.trim()) : values;
    }

    private AnswerStructureVo rawTextAnswer(String question, String rawText) {
        String answerText = StringUtils.hasText(rawText) ? rawText.trim() : "模型未返回有效内容";
        AnswerStructureVo answer = new AnswerStructureVo();
        answer.setDefinition("模型已返回内容，但未完全符合结构化格式，以下保留原始回答。");
        answer.setPrinciple(limit(answerText, 1200));
        answer.setExample(extractCodeSnippet(answerText, question));
        answer.setPitfalls(List.of("模型输出结构不稳定，已保留原始回答以避免丢失针对性内容。",
                "可以继续追问具体代码片段、报错信息或运行结果，获得更精确解释。"));
        answer.setRawText(limit(answerText, RAW_TEXT_MAX_LENGTH));
        answer.setLocalFallback(false);
        return answer;
    }

    private AnswerStructureVo fallbackAnswer(String question, String rawText) {
        String topic = inferTopic(question);
        AnswerStructureVo answer = new AnswerStructureVo();
        answer.setDefinition("当前 AI 服务暂时不可用，先给出关于“" + topic + "”的本地兜底讲解。");
        answer.setPrinciple(StringUtils.hasText(question)
                ? "问题：" + limit(question, 200) + "。应优先围绕 " + topic + " 的语法规则、内存影响和边界条件分析。"
                : "应优先从语法规则、内存影响和边界条件分析该知识点。");
        answer.setExample(buildFallbackExample(topic));
        answer.setPitfalls(buildFallbackPitfalls(topic));
        answer.setRawText(StringUtils.hasText(rawText) ? limit(rawText, RAW_TEXT_MAX_LENGTH) : LOCAL_FALLBACK_MARKER);
        answer.setLocalFallback(true);
        return answer;
    }

    private String cleanModelContent(String content) {
        if (!StringUtils.hasText(content)) {
            return null;
        }
        String trimmed = content.trim();
        if (trimmed.startsWith("```")) {
            int firstNewLine = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewLine >= 0 && lastFence > firstNewLine) {
                trimmed = trimmed.substring(firstNewLine + 1, lastFence).trim();
            }
        }
        return trimmed;
    }

    private String extractJsonObject(String content) {
        if (!StringUtils.hasText(content)) {
            return null;
        }
        String trimmed = content.trim();
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            return trimmed;
        }
        int startIndex = trimmed.indexOf('{');
        int endIndex = trimmed.lastIndexOf('}');
        if (startIndex >= 0 && endIndex > startIndex) {
            return trimmed.substring(startIndex, endIndex + 1);
        }
        return null;
    }

    private String extractCodeSnippet(String rawText, String question) {
        if (StringUtils.hasText(rawText)) {
            int fenceStart = rawText.indexOf("```");
            if (fenceStart >= 0) {
                int firstNewLine = rawText.indexOf('\n', fenceStart);
                int fenceEnd = rawText.indexOf("```", firstNewLine + 1);
                if (firstNewLine >= 0 && fenceEnd > firstNewLine) {
                    return rawText.substring(firstNewLine + 1, fenceEnd).trim();
                }
            }
        }
        return buildFallbackExample(inferTopic(question));
    }

    private String inferTopic(String question) {
        String text = question == null ? "" : question;
        if (text.contains("指针") || text.contains("地址") || text.contains("*")) {
            return "指针";
        }
        if (text.contains("数组") || text.contains("下标")) {
            return "数组";
        }
        if (text.contains("函数") || text.contains("参数") || text.contains("返回值")) {
            return "函数";
        }
        if (text.contains("结构体") || text.contains("struct")) {
            return "结构体";
        }
        if (text.contains("malloc") || text.contains("free") || text.contains("内存")) {
            return "动态内存";
        }
        if (text.contains("字符串") || text.contains("char")) {
            return "字符串";
        }
        if (text.contains("循环") || text.contains("for") || text.contains("while")) {
            return "循环控制";
        }
        return "C 语言基础";
    }

    private String buildFallbackExample(String topic) {
        return switch (topic) {
            case "指针" -> "int value = 10;\nint *ptr = &value;\nprintf(\"%d\\n\", *ptr);";
            case "数组" -> "int nums[3] = {1, 2, 3};\nprintf(\"%d\\n\", nums[0]);";
            case "函数" -> "int add(int a, int b) {\n    return a + b;\n}";
            case "结构体" -> "struct Student {\n    int id;\n    char name[20];\n};";
            case "动态内存" -> "int *p = malloc(sizeof(int));\nif (p != NULL) {\n    *p = 10;\n    free(p);\n}";
            case "字符串" -> "char name[] = \"C\";\nprintf(\"%s\\n\", name);";
            case "循环控制" -> "for (int i = 0; i < 3; i++) {\n    printf(\"%d\\n\", i);\n}";
            default -> "int main(void) {\n    printf(\"Hello, C!\\n\");\n    return 0;\n}";
        };
    }

    private List<String> buildFallbackPitfalls(String topic) {
        return switch (topic) {
            case "指针" -> List.of("不要解引用未初始化或已经释放的指针。", "注意指针变量保存的是地址，不是普通整数值。");
            case "数组" -> List.of("数组下标从 0 开始，越界访问会导致未定义行为。", "数组名在多数表达式中会退化为首元素地址。");
            case "函数" -> List.of("形参默认是值传递，函数内修改形参不会直接改变实参。", "返回局部变量地址会产生悬空指针。");
            case "结构体" -> List.of("结构体赋值是整体拷贝，指针成员仍然指向原地址。", "访问结构体指针成员应使用 -> 运算符。");
            case "动态内存" -> List.of("malloc 后必须判断是否为 NULL。", "free 后不要继续使用原指针指向的内存。");
            case "字符串" -> List.of("C 字符串必须以 '\\0' 结尾。", "字符数组容量要预留字符串结束符空间。");
            case "循环控制" -> List.of("注意循环边界，避免多执行或少执行一次。", "循环变量更新错误可能导致死循环。");
            default -> List.of("先确认语法规则，再结合内存和执行过程分析。", "不要只背结论，要用小代码验证边界条件。");
        };
    }

    private String buildChatCompletionUrl() {
        String normalizedBaseUrl = StringUtils.hasText(baseUrl) ? baseUrl.trim() : "https://api.deepseek.com";
        if (normalizedBaseUrl.endsWith("/")) {
            normalizedBaseUrl = normalizedBaseUrl.substring(0, normalizedBaseUrl.length() - 1);
        }
        if (normalizedBaseUrl.endsWith(CHAT_COMPLETIONS_PATH)) {
            return normalizedBaseUrl;
        }
        return normalizedBaseUrl + CHAT_COMPLETIONS_PATH;
    }

    private int resolveTimeoutSeconds() {
        if (timeoutSeconds == null || timeoutSeconds < 1) {
            return 30;
        }
        return timeoutSeconds;
    }

    private int resolvePlanTimeoutSeconds() {
        return resolveTimeoutSeconds() * 2;
    }

    private int safeLength(String value) {
        return value == null ? 0 : value.length();
    }

    private String limit(String value, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() <= maxLength) {
            return trimmed;
        }
        return trimmed.substring(0, maxLength);
    }
}
