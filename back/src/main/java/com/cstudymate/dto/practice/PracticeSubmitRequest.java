package com.cstudymate.dto.practice;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PracticeSubmitRequest {

    @NotBlank(message = "练习编号不能为空")
    private String practiceId;

    @NotBlank(message = "答案不能为空")
    @Size(max = 4000, message = "答案长度不能超过 4000 个字符")
    private String answer;
}
