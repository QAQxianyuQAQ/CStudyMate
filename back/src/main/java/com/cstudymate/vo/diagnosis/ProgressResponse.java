package com.cstudymate.vo.diagnosis;

import com.cstudymate.common.vo.DailyTrendVo;
import com.cstudymate.common.vo.WeakPointVo;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProgressResponse {

    private Integer totalQuestions;
    private Integer completedPracticeCount;
    private List<WeakPointVo> weakTopics;
    private List<DailyTrendVo> trend;
    private List<String> suggestions;
}
