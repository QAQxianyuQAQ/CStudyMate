package com.cstudymate.dao;

import com.cstudymate.vo.dashboard.DashboardTopicPracticeCountVo;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface DashboardDao {

    int countStudyDays(@Param("userId") Long userId);

    List<DashboardTopicPracticeCountVo> selectTodayPracticeCounts(@Param("userId") Long userId);
}
