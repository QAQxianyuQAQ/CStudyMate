package com.cstudymate.dao;

import com.cstudymate.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserDao {

    @Results(id = "UserResultMap", value = {
            @Result(column = "id", property = "id", id = true),
            @Result(column = "username", property = "username"),
            @Result(column = "password_hash", property = "passwordHash"),
            @Result(column = "nickname", property = "nickname"),
            @Result(column = "avatar_url", property = "avatarUrl"),
            @Result(column = "roles_json", property = "rolesJson"),
            @Result(column = "status", property = "status"),
            @Result(column = "deleted", property = "deleted"),
            @Result(column = "created_at", property = "createdAt"),
            @Result(column = "updated_at", property = "updatedAt")
    })
    @Select("""
            SELECT
                id,
                username,
                password_hash,
                nickname,
                avatar_url,
                roles_json,
                status,
                deleted,
                created_at,
                updated_at
            FROM users
            WHERE username = #{username}
              AND deleted = 0
            LIMIT 1
            """)
    User selectByUsername(@Param("username") String username);

    @Results(id = "UserResultMapById", value = {
            @Result(column = "id", property = "id", id = true),
            @Result(column = "username", property = "username"),
            @Result(column = "password_hash", property = "passwordHash"),
            @Result(column = "nickname", property = "nickname"),
            @Result(column = "avatar_url", property = "avatarUrl"),
            @Result(column = "roles_json", property = "rolesJson"),
            @Result(column = "status", property = "status"),
            @Result(column = "deleted", property = "deleted"),
            @Result(column = "created_at", property = "createdAt"),
            @Result(column = "updated_at", property = "updatedAt")
    })
    @Select("""
            SELECT
                id,
                username,
                password_hash,
                nickname,
                avatar_url,
                roles_json,
                status,
                deleted,
                created_at,
                updated_at
            FROM users
            WHERE id = #{id}
              AND deleted = 0
            LIMIT 1
            """)
    User selectById(@Param("id") Long id);
}
