package com.cstudymate.infrastructure.ai;

import com.cstudymate.dto.chat.ChatRequest;
import com.cstudymate.dto.plan.PlanGenerateRequest;
import com.cstudymate.dto.practice.PracticeGenerateRequest;
import com.cstudymate.dto.practice.PracticeSubmitRequest;
import com.cstudymate.entity.PracticeQuestion;
import com.cstudymate.vo.chat.AnswerStructureVo;
import com.cstudymate.vo.plan.PlanResponse;
import java.util.List;

public interface AiProvider {

    AnswerStructureVo answer(ChatRequest request);

    List<PracticeQuestionDraft> generatePractice(PracticeGenerateRequest request);

    PracticeJudgeResult judgePractice(PracticeQuestion question, PracticeSubmitRequest request,
            PracticeJudgeResult fallbackResult);

    PlanResponse generatePlan(PlanGenerateRequest request, PlanGenerationContext context);
}
