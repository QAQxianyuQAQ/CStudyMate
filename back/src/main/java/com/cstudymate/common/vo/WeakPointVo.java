package com.cstudymate.common.vo;

import com.cstudymate.common.enums.PriorityEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WeakPointVo {

    private String topic;
    private Double correctRate;
    private Integer wrongCount;
    private PriorityEnum priority;
}
