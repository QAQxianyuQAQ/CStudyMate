package com.cstudymate.dao;

import com.cstudymate.common.vo.DailyTrendVo;
import com.cstudymate.entity.PracticeSubmission;
import com.cstudymate.vo.diagnosis.TopicPracticeStatVo;
import com.cstudymate.vo.practice.PracticeHistoryItemVo;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PracticeSubmissionDao {

    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    @Insert("""
            INSERT INTO practice_submissions (
                user_id,
                practice_id,
                answer,
                correct,
                score,
                reason,
                improvement,
                weak_points_json,
                deleted,
                created_at,
                updated_at
            ) VALUES (
                #{userId},
                #{practiceId},
                #{answer},
                #{correct},
                #{score},
                #{reason},
                #{improvement},
                #{weakPointsJson},
                #{deleted},
                #{createdAt},
                #{updatedAt}
            )
            """)
    int insert(PracticeSubmission submission);

    List<PracticeHistoryItemVo> selectPageByUserId(@Param("userId") Long userId,
            @Param("offset") Integer offset, @Param("pageSize") Integer pageSize);

    @Select("""
            SELECT COUNT(1)
            FROM practice_submissions
            WHERE user_id = #{userId}
              AND deleted = 0
            """)
    long countByUserId(@Param("userId") Long userId);

    List<TopicPracticeStatVo> selectTopicStats(@Param("userId") Long userId, @Param("topic") String topic);

    List<DailyTrendVo> selectDailyTrend(@Param("userId") Long userId, @Param("days") Integer days);
}
