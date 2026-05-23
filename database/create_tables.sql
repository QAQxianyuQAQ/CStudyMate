-- C 语言智能学伴系统数据库初始化脚本
-- 适用版本：MySQL 8.x
-- 说明：本脚本只创建数据库和核心业务表，不写入真实密钥、Token 或个人配置。

CREATE DATABASE IF NOT EXISTS `c_study_mate`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `c_study_mate`;

CREATE TABLE IF NOT EXISTS `users` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    `username` VARCHAR(64) NOT NULL COMMENT '用户名',
    `password_hash` VARCHAR(255) NOT NULL COMMENT '密码哈希',
    `nickname` VARCHAR(64) NOT NULL COMMENT '用户昵称',
    `avatar_url` VARCHAR(512) DEFAULT NULL COMMENT '头像地址',
    `roles_json` TEXT NOT NULL COMMENT '角色列表 JSON，例如 ["STUDENT"]',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '账号状态：1 启用，0 禁用',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除，1 已删除',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_users_username` (`username`),
    KEY `idx_users_created_at` (`created_at`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '用户基础信息表';

CREATE TABLE IF NOT EXISTS `chat_history` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `question` TEXT NOT NULL COMMENT '用户提问',
    `answer_json` TEXT NOT NULL COMMENT '结构化回答 JSON',
    `sources_json` TEXT DEFAULT NULL COMMENT '知识来源列表 JSON',
    `use_rag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否启用 RAG：0 否，1 是',
    `related_topic` VARCHAR(128) DEFAULT NULL COMMENT '关联知识点',
    `fallback` TINYINT NOT NULL DEFAULT 0 COMMENT '是否为兜底回答：0 否，1 是',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除，1 已删除',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_chat_history_user_created` (`user_id`, `created_at`),
    KEY `idx_chat_history_topic` (`related_topic`),
    CONSTRAINT `fk_chat_history_user_id`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'AI 问答历史表';

CREATE TABLE IF NOT EXISTS `practice_questions` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    `practice_id` VARCHAR(64) NOT NULL COMMENT '练习题业务编号',
    `session_id` VARCHAR(64) NOT NULL COMMENT '练习生成批次编号',
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `topic` VARCHAR(128) NOT NULL COMMENT '知识点',
    `difficulty` VARCHAR(32) NOT NULL COMMENT '难度：BASIC、MEDIUM、HARD',
    `question_type` VARCHAR(32) NOT NULL COMMENT '题型：CONCEPT、SHORT_ANSWER、CODE_READING、DEBUGGING',
    `stem` TEXT NOT NULL COMMENT '题干',
    `options_json` TEXT DEFAULT NULL COMMENT '选项 JSON',
    `code_snippet` TEXT DEFAULT NULL COMMENT '代码片段',
    `standard_answer` TEXT NOT NULL COMMENT '标准答案',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除，1 已删除',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_practice_questions_practice_id` (`practice_id`),
    KEY `idx_practice_questions_user_created` (`user_id`, `created_at`),
    KEY `idx_practice_questions_session_id` (`session_id`),
    KEY `idx_practice_questions_topic_difficulty` (`topic`, `difficulty`),
    CONSTRAINT `fk_practice_questions_user_id`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '练习题目表';

CREATE TABLE IF NOT EXISTS `practice_submissions` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `practice_id` VARCHAR(64) NOT NULL COMMENT '练习题业务编号',
    `answer` TEXT NOT NULL COMMENT '用户答案',
    `correct` TINYINT NOT NULL DEFAULT 0 COMMENT '是否正确：0 否，1 是',
    `score` DECIMAL(5, 2) NOT NULL DEFAULT 0.00 COMMENT '得分',
    `reason` TEXT NOT NULL COMMENT '判题原因',
    `improvement` TEXT NOT NULL COMMENT '改进建议',
    `weak_points_json` TEXT DEFAULT NULL COMMENT '薄弱点列表 JSON',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除，1 已删除',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_practice_submissions_user_created` (`user_id`, `created_at`),
    KEY `idx_practice_submissions_practice_id` (`practice_id`),
    KEY `idx_practice_submissions_user_practice` (`user_id`, `practice_id`),
    CONSTRAINT `fk_practice_submissions_user_id`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
    CONSTRAINT `fk_practice_submissions_practice_id`
        FOREIGN KEY (`practice_id`) REFERENCES `practice_questions` (`practice_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '练习提交记录表';

CREATE TABLE IF NOT EXISTS `proficiency_records` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `topic` VARCHAR(128) NOT NULL COMMENT '知识点',
    `correct_rate` DECIMAL(5, 4) NOT NULL DEFAULT 0.0000 COMMENT '正确率，范围 0 到 1',
    `question_count` INT NOT NULL DEFAULT 0 COMMENT '练习题量',
    `correct_count` INT NOT NULL DEFAULT 0 COMMENT '正确题量',
    `wrong_count` INT NOT NULL DEFAULT 0 COMMENT '错误题量',
    `score` DECIMAL(5, 2) NOT NULL DEFAULT 0.00 COMMENT '综合评分',
    `level` VARCHAR(32) NOT NULL DEFAULT 'WEAK' COMMENT '掌握等级：WEAK、NORMAL、GOOD、EXCELLENT',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_proficiency_records_user_topic` (`user_id`, `topic`),
    KEY `idx_proficiency_records_user_updated` (`user_id`, `updated_at`),
    CONSTRAINT `fk_proficiency_records_user_id`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '章节掌握度记录表';

CREATE TABLE IF NOT EXISTS `study_plans` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `version` INT NOT NULL COMMENT '计划版本号',
    `days` INT NOT NULL COMMENT '计划天数，范围 3 到 7',
    `generated_by` VARCHAR(32) NOT NULL COMMENT '生成方式：AI、RULE',
    `summary` VARCHAR(512) NOT NULL COMMENT '计划摘要',
    `weak_topics_json` TEXT DEFAULT NULL COMMENT '薄弱知识点 JSON',
    `plan_json` TEXT NOT NULL COMMENT '完整学习计划 JSON',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除，1 已删除',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_study_plans_user_version` (`user_id`, `version`),
    KEY `idx_study_plans_user_created` (`user_id`, `created_at`),
    CONSTRAINT `fk_study_plans_user_id`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '学习计划版本表';

CREATE TABLE IF NOT EXISTS `wrong_question_book` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `practice_id` VARCHAR(64) NOT NULL COMMENT '练习题业务编号',
    `topic` VARCHAR(128) NOT NULL COMMENT '知识点',
    `reason` TEXT NOT NULL COMMENT '错因说明',
    `review_status` VARCHAR(32) NOT NULL DEFAULT 'TODO' COMMENT '复盘状态：TODO、DONE',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除，1 已删除',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_wrong_question_book_user_practice` (`user_id`, `practice_id`),
    KEY `idx_wrong_question_book_user_created` (`user_id`, `created_at`),
    KEY `idx_wrong_question_book_topic` (`topic`),
    CONSTRAINT `fk_wrong_question_book_user_id`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
    CONSTRAINT `fk_wrong_question_book_practice_id`
        FOREIGN KEY (`practice_id`) REFERENCES `practice_questions` (`practice_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '错题本表';

INSERT INTO `users` (
    `username`,
    `password_hash`,
    `nickname`,
    `avatar_url`,
    `roles_json`,
    `status`
) VALUES (
    'test',
    '$2a$10$RLZqfW0UjTh5hUMPg53y0e7ATdD5CdIMwd/5Qtch0DMWiiyiYkSXC',
    '测试用户',
    '',
    '["STUDENT"]',
    1
) ON DUPLICATE KEY UPDATE
    `nickname` = VALUES(`nickname`),
    `avatar_url` = VALUES(`avatar_url`),
    `roles_json` = VALUES(`roles_json`),
    `status` = VALUES(`status`),
    `deleted` = 0;
