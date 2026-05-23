package com.cstudymate.controller;

import com.cstudymate.common.result.ApiResponse;
import com.cstudymate.common.util.CurrentUserUtil;
import com.cstudymate.service.DiagnosisService;
import com.cstudymate.vo.diagnosis.ProficiencyResponse;
import com.cstudymate.vo.diagnosis.ProgressResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/plan")
@RequiredArgsConstructor
public class DiagnosisController {

    private final DiagnosisService diagnosisService;

    @GetMapping("/proficiency")
    public ApiResponse<ProficiencyResponse> proficiency(@RequestParam(required = false) String topic) {
        return ApiResponse.success(diagnosisService.getProficiency(CurrentUserUtil.getCurrentUserId(), topic));
    }

    @GetMapping("/progress")
    public ApiResponse<ProgressResponse> progress(@RequestParam(defaultValue = "7") Integer days) {
        return ApiResponse.success(diagnosisService.getProgress(CurrentUserUtil.getCurrentUserId(), days));
    }
}
