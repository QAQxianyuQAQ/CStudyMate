package com.cstudymate.dao;

import com.cstudymate.entity.PracticeQuestion;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PracticeQuestionDao {

    int insertBatch(@Param("questions") List<PracticeQuestion> questions);

    @Results(id = "PracticeQuestionResultMap", value = {
            @Result(column = "id", property = "id", id = true),
            @Result(column = "practice_id", property = "practiceId"),
            @Result(column = "session_id", property = "sessionId"),
            @Result(column = "user_id", property = "userId"),
            @Result(column = "topic", property = "topic"),
            @Result(column = "difficulty", property = "difficulty"),
            @Result(column = "question_type", property = "questionType"),
            @Result(column = "stem", property = "stem"),
            @Result(column = "options_json", property = "optionsJson"),
            @Result(column = "code_snippet", property = "codeSnippet"),
            @Result(column = "standard_answer", property = "standardAnswer"),
            @Result(column = "deleted", property = "deleted"),
            @Result(column = "created_at", property = "createdAt"),
            @Result(column = "updated_at", property = "updatedAt")
    })
    @Select("""
            SELECT
                id,
                practice_id,
                session_id,
                user_id,
                topic,
                difficulty,
                question_type,
                stem,
                options_json,
                code_snippet,
                standard_answer,
                deleted,
                created_at,
                updated_at
            FROM practice_questions
            WHERE user_id = #{userId}
              AND practice_id = #{practiceId}
              AND deleted = 0
            LIMIT 1
            """)
    PracticeQuestion selectByPracticeId(@Param("userId") Long userId, @Param("practiceId") String practiceId);
}
