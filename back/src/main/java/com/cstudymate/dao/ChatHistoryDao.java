package com.cstudymate.dao;

import com.cstudymate.entity.ChatHistory;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ChatHistoryDao {

    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    @Insert("""
            INSERT INTO chat_history (
                user_id,
                question,
                answer_json,
                sources_json,
                use_rag,
                related_topic,
                fallback,
                deleted,
                created_at,
                updated_at
            ) VALUES (
                #{userId},
                #{question},
                #{answerJson},
                #{sourcesJson},
                #{useRag},
                #{relatedTopic},
                #{fallback},
                #{deleted},
                #{createdAt},
                #{updatedAt}
            )
            """)
    int insert(ChatHistory chatHistory);

    @Results(id = "ChatHistoryResultMap", value = {
            @Result(column = "id", property = "id", id = true),
            @Result(column = "user_id", property = "userId"),
            @Result(column = "question", property = "question"),
            @Result(column = "answer_json", property = "answerJson"),
            @Result(column = "sources_json", property = "sourcesJson"),
            @Result(column = "use_rag", property = "useRag"),
            @Result(column = "related_topic", property = "relatedTopic"),
            @Result(column = "fallback", property = "fallback"),
            @Result(column = "deleted", property = "deleted"),
            @Result(column = "created_at", property = "createdAt"),
            @Result(column = "updated_at", property = "updatedAt")
    })
    @Select("""
            <script>
            SELECT
                id,
                user_id,
                question,
                answer_json,
                sources_json,
                use_rag,
                related_topic,
                fallback,
                deleted,
                created_at,
                updated_at
            FROM chat_history
            WHERE user_id = #{userId}
              AND deleted = 0
            <if test="keyword != null and keyword != ''">
                AND question LIKE CONCAT('%', #{keyword}, '%')
            </if>
            ORDER BY created_at DESC, id DESC
            LIMIT #{offset}, #{pageSize}
            </script>
            """)
    List<ChatHistory> selectPageByUserId(@Param("userId") Long userId, @Param("keyword") String keyword,
            @Param("offset") Integer offset, @Param("pageSize") Integer pageSize);

    @Select("""
            <script>
            SELECT COUNT(1)
            FROM chat_history
            WHERE user_id = #{userId}
              AND deleted = 0
            <if test="keyword != null and keyword != ''">
                AND question LIKE CONCAT('%', #{keyword}, '%')
            </if>
            </script>
            """)
    long countByUserId(@Param("userId") Long userId, @Param("keyword") String keyword);

    @Results(id = "RecentChatHistoryResultMap", value = {
            @Result(column = "id", property = "id", id = true),
            @Result(column = "user_id", property = "userId"),
            @Result(column = "question", property = "question"),
            @Result(column = "answer_json", property = "answerJson"),
            @Result(column = "sources_json", property = "sourcesJson"),
            @Result(column = "use_rag", property = "useRag"),
            @Result(column = "related_topic", property = "relatedTopic"),
            @Result(column = "fallback", property = "fallback"),
            @Result(column = "deleted", property = "deleted"),
            @Result(column = "created_at", property = "createdAt"),
            @Result(column = "updated_at", property = "updatedAt")
    })
    @Select("""
            SELECT
                id,
                user_id,
                question,
                answer_json,
                sources_json,
                use_rag,
                related_topic,
                fallback,
                deleted,
                created_at,
                updated_at
            FROM chat_history
            WHERE user_id = #{userId}
              AND deleted = 0
            ORDER BY created_at DESC, id DESC
            LIMIT #{limit}
            """)
    List<ChatHistory> selectRecentByUserId(@Param("userId") Long userId, @Param("limit") Integer limit);
}
