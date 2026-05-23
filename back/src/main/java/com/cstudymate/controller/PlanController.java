package com.cstudymate.controller;

import com.cstudymate.common.result.ApiResponse;
import com.cstudymate.common.result.PageResult;
import com.cstudymate.common.util.CurrentUserUtil;
import com.cstudymate.dto.plan.PlanGenerateRequest;
import com.cstudymate.service.PlanService;
import com.cstudymate.vo.plan.PlanHistoryItemVo;
import com.cstudymate.vo.plan.PlanResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/plan")
@RequiredArgsConstructor
public class PlanController {

    private final PlanService planService;

    @PostMapping("/generate")
    public ApiResponse<PlanResponse> generate(@Valid @RequestBody PlanGenerateRequest request) {
        return ApiResponse.success(planService.generate(CurrentUserUtil.getCurrentUserId(), request));
    }

    @GetMapping("/current")
    public ApiResponse<PlanResponse> current() {
        return ApiResponse.success(planService.getCurrent(CurrentUserUtil.getCurrentUserId()));
    }

    @GetMapping("/history")
    public ApiResponse<PageResult<PlanHistoryItemVo>> history(
            @RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return ApiResponse.success(planService.listHistory(CurrentUserUtil.getCurrentUserId(), pageNo, pageSize));
    }
}
