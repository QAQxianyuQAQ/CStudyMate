package com.cstudymate.common.result;

import java.util.Collections;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {

    private Integer pageNo;
    private Integer pageSize;
    private Long total;
    private List<T> items;

    public static <T> PageResult<T> of(Integer pageNo, Integer pageSize, Long total, List<T> items) {
        List<T> safeItems = items == null ? Collections.emptyList() : items;
        return new PageResult<>(pageNo, pageSize, total == null ? 0L : total, safeItems);
    }

    public static <T> PageResult<T> empty(Integer pageNo, Integer pageSize) {
        return new PageResult<>(pageNo, pageSize, 0L, Collections.emptyList());
    }
}
