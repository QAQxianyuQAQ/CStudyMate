package com.cstudymate.dao;

import com.cstudymate.entity.WrongQuestionBook;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;

@Mapper
public interface WrongQuestionBookDao {

    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    @Insert("""
            INSERT INTO wrong_question_book (
                user_id,
                practice_id,
                topic,
                reason,
                review_status,
                deleted,
                created_at,
                updated_at
            ) VALUES (
                #{userId},
                #{practiceId},
                #{topic},
                #{reason},
                #{reviewStatus},
                #{deleted},
                #{createdAt},
                #{updatedAt}
            )
            ON DUPLICATE KEY UPDATE
                topic = VALUES(topic),
                reason = VALUES(reason),
                review_status = VALUES(review_status),
                deleted = VALUES(deleted),
                updated_at = VALUES(updated_at)
            """)
    int insert(WrongQuestionBook wrongQuestionBook);
}
