-- ============================================================
-- 升级脚本 v1.1：AI 智能体配置 / 行为日志库 / 管理员信息 / 系统配置
-- 适用于已初始化 sql/travel_agent_db.sql 的存量库，直接在 MySQL 执行即可
-- ============================================================

-- ----------------------------
-- 1. AI 智能体配置表（标准智能体配置管理，多协议供应商）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `agent_config`  (
  `config_id` int NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `agent_key` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '智能体标识（英文唯一）',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '智能体名称',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '描述',
  `protocol` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'openai' COMMENT '接入协议：openai/ollama/anthropic',
  `base_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '模型服务地址',
  `api_key` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'API Key（BCrypt 不适用，明文存储请保证库安全）',
  `model` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '模型名称，如 qwen3.8-flash / glm-4.7 / llama3',
  `temperature` decimal(3, 2) NULL DEFAULT 0.70 COMMENT '温度：0-2，越高越发散',
  `top_p` decimal(3, 2) NULL DEFAULT 1.00 COMMENT '核采样：0-1',
  `max_tokens` int NULL DEFAULT 2048 COMMENT '最大生成 token 数',
  `system_prompt` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '系统提示词（空则使用平台内置 TravelGenius 提示词）',
  `is_default` tinyint NULL DEFAULT 0 COMMENT '是否默认智能体：0否 1是（全表仅一个）',
  `status` tinyint NULL DEFAULT 1 COMMENT '状态：0停用 1启用',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`config_id`) USING BTREE,
  UNIQUE INDEX `uk_agent_key`(`agent_key` ASC) USING BTREE,
  INDEX `idx_agent_default`(`is_default` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI智能体配置表' ROW_FORMAT = DYNAMIC;

-- 种子数据：将原 application.yml 中的网关配置迁移为默认智能体
INSERT INTO `agent_config` (`agent_key`, `name`, `description`, `protocol`, `base_url`, `api_key`, `model`, `temperature`, `top_p`, `max_tokens`, `is_default`, `status`)
SELECT 'travel-genius', 'TravelGenius 智慧游助手', '平台默认 AI 旅游助手智能体（OpenAI 兼容协议网关）', 'openai',
       'https://tokendance.space/gateway', 'sk-59259ae76f81c1c21b3cc06ebc037082f2c93e9427164ebc',
       'qwen3.8-flash', 0.70, 1.00, 2048, 1, 1
WHERE NOT EXISTS (SELECT 1 FROM `agent_config` WHERE `agent_key` = 'travel-genius');

-- ----------------------------
-- 2. 管理员表扩展：基本信息维护
-- ----------------------------
ALTER TABLE `admin`
  ADD COLUMN `nickname` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '昵称' AFTER `role`,
  ADD COLUMN `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮箱' AFTER `nickname`,
  ADD COLUMN `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '手机号' AFTER `email`,
  ADD COLUMN `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '头像URL' AFTER `phone`,
  ADD COLUMN `last_login_time` datetime NULL DEFAULT NULL COMMENT '最后登录时间' AFTER `avatar`,
  ADD COLUMN `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间' AFTER `last_login_time`;

-- ----------------------------
-- 3. 行为日志库：system_log 扩展（记录全平台写操作行为）
-- ----------------------------
ALTER TABLE `system_log`
  ADD COLUMN `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作用户名' AFTER `user_id`,
  ADD COLUMN `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '角色：user/admin/super' AFTER `username`,
  ADD COLUMN `uri` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '请求URI' AFTER `method`,
  ADD COLUMN `module` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '业务模块' AFTER `uri`,
  ADD COLUMN `action` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作类型' AFTER `module`,
  ADD COLUMN `duration_ms` int NULL DEFAULT NULL COMMENT '耗时（毫秒）' AFTER `params`,
  ADD COLUMN `status_code` tinyint NULL DEFAULT 1 COMMENT '结果：1成功 0失败' AFTER `duration_ms`,
  ADD COLUMN `error_message` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '失败原因' AFTER `status_code`,
  ADD INDEX `idx_log_module`(`module` ASC) USING BTREE,
  ADD INDEX `idx_log_action`(`action` ASC) USING BTREE;

-- ----------------------------
-- 4. 系统配置：新增登录过期时间等键
-- ----------------------------
INSERT INTO `system_config` (`config_key`, `config_value`, `description`)
SELECT 'login_expire_hours', '72', '登录 Token 有效期（小时），修改后新登录生效'
WHERE NOT EXISTS (SELECT 1 FROM `system_config` WHERE `config_key` = 'login_expire_hours');

INSERT INTO `system_config` (`config_key`, `config_value`, `description`)
SELECT 'register_enabled', 'true', '是否开放用户注册：true/false'
WHERE NOT EXISTS (SELECT 1 FROM `system_config` WHERE `config_key` = 'register_enabled');

INSERT INTO `system_config` (`config_key`, `config_value`, `description`)
SELECT 'site_name', '智慧旅游推荐系统', '系统名称'
WHERE NOT EXISTS (SELECT 1 FROM `system_config` WHERE `config_key` = 'site_name');
