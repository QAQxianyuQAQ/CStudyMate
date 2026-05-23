package com.cstudymate.controller;

import com.cstudymate.common.result.ApiResponse;
import com.cstudymate.common.result.PageResult;
import com.cstudymate.common.util.CurrentUserUtil;
import com.cstudymate.dto.practice.PracticeGenerateRequest;
import com.cstudymate.dto.practice.PracticeSubmitRequest;
import com.cstudymate.service.PracticeService;
import com.cstudymate.vo.practice.PracticeGenerateResponse;
import com.cstudymate.vo.practice.PracticeHistoryItemVo;
import com.cstudymate.vo.practice.PracticeQuestionVo;
import com.cstudymate.vo.practice.PracticeSubmitResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/practice")
@RequiredArgsConstructor
public class PracticeController {

    private final PracticeService practiceService;

    @PostMapping("/generate")
    public ApiResponse<PracticeGenerateResponse> generate(@Valid @RequestBody PracticeGenerateRequest request) {
        return ApiResponse.success(practiceService.generate(CurrentUserUtil.getCurrentUserId(), request));
    }

    @PostMapping("/submit")
    public ApiResponse<PracticeSubmitResponse> submit(@Valid @RequestBody PracticeSubmitRequest request) {
        return ApiResponse.success(practiceService.submit(CurrentUserUtil.getCurrentUserId(), request));
    }

    @GetMapping("/history")
    public ApiResponse<PageResult<PracticeHistoryItemVo>> history(
            @RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return ApiResponse.success(practiceService.listHistory(CurrentUserUtil.getCurrentUserId(), pageNo, pageSize));
    }

    @GetMapping("/questions/{practiceId}")
    public ApiResponse<PracticeQuestionVo> question(@PathVariable String practiceId) {
        return ApiResponse.success(practiceService.getQuestion(CurrentUserUtil.getCurrentUserId(), practiceId));
    }
}
