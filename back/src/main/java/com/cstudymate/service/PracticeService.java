package com.cstudymate.service;

import com.cstudymate.common.result.PageResult;
import com.cstudymate.dto.practice.PracticeGenerateRequest;
import com.cstudymate.dto.practice.PracticeSubmitRequest;
import com.cstudymate.vo.practice.PracticeGenerateResponse;
import com.cstudymate.vo.practice.PracticeHistoryItemVo;
import com.cstudymate.vo.practice.PracticeQuestionVo;
import com.cstudymate.vo.practice.PracticeSubmitResponse;

public interface PracticeService {

    PracticeGenerateResponse generate(Long userId, PracticeGenerateRequest request);

    PracticeSubmitResponse submit(Long userId, PracticeSubmitRequest request);

    PageResult<PracticeHistoryItemVo> listHistory(Long userId, Integer pageNo, Integer pageSize);

    PracticeQuestionVo getQuestion(Long userId, String practiceId);
}
