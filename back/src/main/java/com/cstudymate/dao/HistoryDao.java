package com.cstudymate.dao;

import com.cstudymate.vo.history.UnifiedHistoryRecordVo;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface HistoryDao {

    List<UnifiedHistoryRecordVo> selectUnifiedHistory(@Param("userId") Long userId,
            @Param("type") String type,
            @Param("keyword") String keyword,
            @Param("startDateTime") LocalDateTime startDateTime,
            @Param("endDateTime") LocalDateTime endDateTime,
            @Param("offset") Integer offset,
            @Param("pageSize") Integer pageSize);

    long countUnifiedHistory(@Param("userId") Long userId,
            @Param("type") String type,
            @Param("keyword") String keyword,
            @Param("startDateTime") LocalDateTime startDateTime,
            @Param("endDateTime") LocalDateTime endDateTime);
}
