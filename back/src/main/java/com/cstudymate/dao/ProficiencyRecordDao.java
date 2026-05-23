package com.cstudymate.dao;

import com.cstudymate.entity.ProficiencyRecord;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ProficiencyRecordDao {

    @Results(id = "ProficiencyRecordResultMap", value = {
            @Result(column = "id", property = "id", id = true),
            @Result(column = "user_id", property = "userId"),
            @Result(column = "topic", property = "topic"),
            @Result(column = "correct_rate", property = "correctRate"),
            @Result(column = "question_count", property = "questionCount"),
            @Result(column = "correct_count", property = "correctCount"),
            @Result(column = "wrong_count", property = "wrongCount"),
            @Result(column = "score", property = "score"),
            @Result(column = "level", property = "level"),
            @Result(column = "created_at", property = "createdAt"),
            @Result(column = "updated_at", property = "updatedAt")
    })
    @Select("""
            <script>
            SELECT
                id,
                user_id,
                topic,
                correct_rate,
                question_count,
                correct_count,
                wrong_count,
                score,
                level,
                created_at,
                updated_at
            FROM proficiency_records
            WHERE user_id = #{userId}
            <if test="topic != null and topic != ''">
                AND topic = #{topic}
            </if>
            ORDER BY score ASC, wrong_count DESC, updated_at DESC
            </script>
            """)
    List<ProficiencyRecord> selectByUserId(@Param("userId") Long userId, @Param("topic") String topic);

    @Insert("""
            INSERT INTO proficiency_records (
                user_id,
                topic,
                correct_rate,
                question_count,
                correct_count,
                wrong_count,
                score,
                level,
                created_at,
                updated_at
            ) VALUES (
                #{userId},
                #{topic},
                #{correctRate},
                #{questionCount},
                #{correctCount},
                #{wrongCount},
                #{score},
                #{level},
                #{createdAt},
                #{updatedAt}
            )
            ON DUPLICATE KEY UPDATE
                correct_rate = VALUES(correct_rate),
                question_count = VALUES(question_count),
                correct_count = VALUES(correct_count),
                wrong_count = VALUES(wrong_count),
                score = VALUES(score),
                level = VALUES(level),
                updated_at = VALUES(updated_at)
            """)
    int upsert(ProficiencyRecord record);
}
