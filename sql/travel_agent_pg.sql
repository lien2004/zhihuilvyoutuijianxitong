-- ============================================================
-- travel_agent 库：AI 模块专用（PostgreSQL 17）
-- 用途：Spring AI 对话记忆 + AI 会话/任务审计，与业务 MySQL 隔离
-- ============================================================

-- 1. Spring AI 1.1.8 官方对话记忆表（schema-postgresql.sql 原文）
CREATE TABLE IF NOT EXISTS SPRING_AI_CHAT_MEMORY (
    conversation_id VARCHAR(36) NOT NULL,
    content TEXT NOT NULL,
    type VARCHAR(10) NOT NULL CHECK (type IN ('USER', 'ASSISTANT', 'SYSTEM', 'TOOL')),
    "timestamp" TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS SPRING_AI_CHAT_MEMORY_CONVERSATION_ID_TIMESTAMP_IDX
ON SPRING_AI_CHAT_MEMORY(conversation_id, "timestamp");

-- 2. AI 会话表（对齐 MySQL chat_session 字段语义，前端列表展示用）
CREATE TABLE IF NOT EXISTS chat_session (
    session_id   BIGSERIAL PRIMARY KEY,
    user_id      INTEGER      NOT NULL,
    title        VARCHAR(100),
    agent_config_snapshot TEXT,
    status       SMALLINT     NOT NULL DEFAULT 1,
    create_time  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_session_user ON chat_session(user_id);

-- 3. Agent 任务审计表（对齐 MySQL agent_task）
CREATE TABLE IF NOT EXISTS agent_task (
    task_id      BIGSERIAL PRIMARY KEY,
    user_id      INTEGER      NOT NULL,
    session_id   BIGINT,
    task_type    VARCHAR(20)  NOT NULL DEFAULT 'qa',
    input_text   TEXT,
    output_text  TEXT,
    tools_used   TEXT,
    input_tokens INTEGER,
    output_tokens INTEGER,
    status       SMALLINT     NOT NULL DEFAULT 1,
    error_message VARCHAR(500),
    duration     NUMERIC(10,2),
    create_time  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_task_user ON agent_task(user_id);
CREATE INDEX IF NOT EXISTS idx_task_session ON agent_task(session_id);
