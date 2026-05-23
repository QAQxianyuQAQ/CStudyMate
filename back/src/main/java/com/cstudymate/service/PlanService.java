package com.cstudymate.service;

import com.cstudymate.common.result.PageResult;
import com.cstudymate.dto.plan.PlanGenerateRequest;
import com.cstudymate.vo.plan.PlanHistoryItemVo;
import com.cstudymate.vo.plan.PlanResponse;

public interface PlanService {

    PlanResponse generate(Long userId, PlanGenerateRequest request);

    PlanResponse getCurrent(Long userId);

    PageResult<PlanHistoryItemVo> listHistory(Long userId, Integer pageNo, Integer pageSize);
}
