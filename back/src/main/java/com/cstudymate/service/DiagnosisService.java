package com.cstudymate.service;

import com.cstudymate.vo.diagnosis.ProficiencyResponse;
import com.cstudymate.vo.diagnosis.ProgressResponse;

public interface DiagnosisService {

    ProficiencyResponse getProficiency(Long userId, String topic);

    ProgressResponse getProgress(Long userId, Integer days);
}
