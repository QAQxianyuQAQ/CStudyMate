package com.cstudymate.dao;

import com.cstudymate.entity.StudyPlan;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface StudyPlanDao {

    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    @Insert("""
            INSERT INTO study_plans (
                user_id,
                version,
                days,
                generated_by,
                summary,
                weak_topics_json,
                plan_json,
                deleted,
                created_at,
                updated_at
            ) VALUES (
                #{userId},
                #{version},
                #{days},
                #{generatedBy},
                #{summary},
                #{weakTopicsJson},
                #{planJson},
                #{deleted},
                #{createdAt},
                #{updatedAt}
            )
            """)
    int insert(StudyPlan studyPlan);

    @Results(id = "StudyPlanResultMap", value = {
            @Result(column = "id", property = "id", id = true),
            @Result(column = "user_id", property = "userId"),
            @Result(column = "version", property = "version"),
            @Result(column = "days", property = "days"),
            @Result(column = "generated_by", property = "generatedBy"),
            @Result(column = "summary", property = "summary"),
            @Result(column = "weak_topics_json", property = "weakTopicsJson"),
            @Result(column = "plan_json", property = "planJson"),
            @Result(column = "deleted", property = "deleted"),
            @Result(column = "created_at", property = "createdAt"),
            @Result(column = "updated_at", property = "updatedAt")
    })
    @Select("""
            SELECT
                id,
                user_id,
                version,
                days,
                generated_by,
                summary,
                weak_topics_json,
                plan_json,
                deleted,
                created_at,
                updated_at
            FROM study_plans
            WHERE user_id = #{userId}
              AND deleted = 0
            ORDER BY version DESC, created_at DESC, id DESC
            LIMIT 1
            """)
    StudyPlan selectLatestByUserId(@Param("userId") Long userId);

    @Results(id = "StudyPlanPageResultMap", value = {
            @Result(column = "id", property = "id", id = true),
            @Result(column = "user_id", property = "userId"),
            @Result(column = "version", property = "version"),
            @Result(column = "days", property = "days"),
            @Result(column = "generated_by", property = "generatedBy"),
            @Result(column = "summary", property = "summary"),
            @Result(column = "weak_topics_json", property = "weakTopicsJson"),
            @Result(column = "plan_json", property = "planJson"),
            @Result(column = "deleted", property = "deleted"),
            @Result(column = "created_at", property = "createdAt"),
            @Result(column = "updated_at", property = "updatedAt")
    })
    @Select("""
            SELECT
                id,
                user_id,
                version,
                days,
                generated_by,
                summary,
                weak_topics_json,
                plan_json,
                deleted,
                created_at,
                updated_at
            FROM study_plans
            WHERE user_id = #{userId}
              AND deleted = 0
            ORDER BY created_at DESC, id DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<StudyPlan> selectPageByUserId(@Param("userId") Long userId,
            @Param("offset") Integer offset, @Param("pageSize") Integer pageSize);

    @Select("""
            SELECT COUNT(1)
            FROM study_plans
            WHERE user_id = #{userId}
              AND deleted = 0
            """)
    long countByUserId(@Param("userId") Long userId);

    @Update("""
            UPDATE study_plans
            SET plan_json = #{planJson},
                updated_at = #{updatedAt}
            WHERE id = #{id}
              AND user_id = #{userId}
              AND deleted = 0
            """)
    int updatePlanJsonByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId,
            @Param("planJson") String planJson, @Param("updatedAt") LocalDateTime updatedAt);
}
