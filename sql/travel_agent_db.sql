/*
 Navicat Premium Dump SQL

 Source Server         : localhost_3306
 Source Server Type    : MySQL
 Source Server Version : 80046 (8.0.46)
 Source Host           : localhost:3306
 Source Schema         : travel_agent_db

 Target Server Type    : MySQL
 Target Server Version : 80046 (8.0.46)
 File Encoding         : 65001

 Date: 01/09/2026 16:25:36
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for admin
-- ----------------------------
DROP TABLE IF EXISTS `admin`;
CREATE TABLE `admin`  (
  `admin_id` int NOT NULL AUTO_INCREMENT COMMENT '管理员ID',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '管理员用户名',
  `password` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '密码（BCrypt加密存储）',
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'admin' COMMENT '角色：super/admin',
  `nickname` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '昵称',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮箱',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '手机号',
  `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '头像URL',
  `last_login_time` datetime NULL DEFAULT NULL COMMENT '最后登录时间',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`admin_id`) USING BTREE,
  UNIQUE INDEX `uk_admin_username`(`username` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '管理员表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of admin
-- ----------------------------
INSERT INTO `admin` VALUES (1, 'admin', '$2a$10$67uwcbBhAK6VjsB1R3QIJutxjPyMXtVArpW6Gaz4iBPjUaKrR74eG', 'super', '超级管理员', NULL, NULL, NULL, NULL, '2026-09-01 10:50:22', '2026-09-01 10:50:22');

-- ----------------------------
-- Table structure for agent_config
-- ----------------------------
DROP TABLE IF EXISTS `agent_config`;
CREATE TABLE `agent_config`  (
  `config_id` int NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `agent_key` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '智能体标识（英文唯一）',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '智能体名称',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '描述',
  `protocol` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'openai' COMMENT '接入协议：openai/ollama/anthropic',
  `base_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '模型服务地址',
  `api_key` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'API Key',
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
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI智能体配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of agent_config
-- ----------------------------
INSERT INTO `agent_config` VALUES (1, 'travel-genius', 'TravelGenius 智慧游助手', '平台默认 AI 旅游助手智能体（OpenAI 兼容协议网关）', 'openai', 'https://tokendance.space/gateway', 'sk-59259ae76f81c1c21b3cc06ebc037082f2c93e9427164ebc', 'qwen3.8-flash', 0.70, 1.00, 2048, NULL, 1, 1, '2026-09-01 10:50:22', '2026-09-01 10:50:22');

-- ----------------------------
-- Table structure for agent_task
-- ----------------------------
DROP TABLE IF EXISTS `agent_task`;
CREATE TABLE `agent_task`  (
  `task_id` int NOT NULL AUTO_INCREMENT COMMENT '任务ID',
  `user_id` int NOT NULL COMMENT '用户ID',
  `session_id` int NULL DEFAULT NULL COMMENT '会话ID',
  `task_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '任务类型：recommendation/itinerary/search/qa',
  `input_text` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '输入内容',
  `output_text` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '输出内容',
  `tools_used` json NULL COMMENT '使用的工具列表（JSON数组）',
  `input_tokens` int NULL DEFAULT 0 COMMENT '输入token数',
  `output_tokens` int NULL DEFAULT 0 COMMENT '输出token数',
  `status` tinyint NULL DEFAULT 0 COMMENT '状态：0执行中 1成功 2失败',
  `error_msg` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '失败原因',
  `duration` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '耗时（秒）',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`task_id`) USING BTREE,
  INDEX `fk_task_user`(`user_id` ASC) USING BTREE,
  INDEX `fk_task_session`(`session_id` ASC) USING BTREE,
  INDEX `idx_task_type`(`task_type` ASC) USING BTREE,
  INDEX `idx_task_status`(`status` ASC) USING BTREE,
  CONSTRAINT `fk_task_session` FOREIGN KEY (`session_id`) REFERENCES `chat_session` (`session_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_task_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '智能体任务表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of agent_task
-- ----------------------------
INSERT INTO `agent_task` VALUES (1, 1, 1, 'search', '平台里有哪些北京的景点？帮我介绍一下', '为您找到了北京的热门景点，这里有两个非常符合您“历史古迹”偏好的好去处：\n\n1. **故宫博物院** 🏯\n   - 评分：4.9分\n   - 门票：60元\n   - 推荐理由：作为明清两代的皇家宫殿，这里不仅是历史的见证，更是建筑艺术的瑰宝。非常适合秋季漫步，感受红墙金叶的韵味。\n\n2. **八达岭长城** 🧱\n   - 评分：4.8分\n   - 门票：40元\n   - 推荐理由：“不到长城非好汉”！八达岭长城宏伟壮观，秋季登高望远，层林尽染，景色非常迷人。\n\n这两个景点都非常有历史文化底蕴，且消费适中，非常适合自由行游玩。您对哪个更感兴趣呢？', '[\"search_attractions\"]', 747, 924, 1, NULL, 162.58, '2026-09-01 14:34:22');
INSERT INTO `agent_task` VALUES (2, 1, 1, 'search', '那帮我找一家北京的酒店住，预算别太高', '为您找到了北京的一家酒店：\n\n🏨 **北京国贸大酒店**\n- 💰 价格：1280元/晚\n- ⭐ 评分：4.8分\n- 📍 地点：北京\n\n💡 温馨提示：这家酒店品质很高，但价格在1280元，可能略高于您“预算别太高”的预期。如果您觉得这个价格不太合适，我可以帮您尝试搜索其他特定区域或关键词的酒店，或者您也可以考虑青年旅舍等经济型住宿哦！', '[\"search_hotels\"]', 1096, 790, 1, NULL, 182.03, '2026-09-01 14:34:40');
INSERT INTO `agent_task` VALUES (3, 1, 1, 'itinerary', '最后帮我规划一份2天的成都行程，我喜欢熊猫', '太棒了！为您定制的成都2日游行程已经生成并保存啦（行程ID：4）🐼✨\n\n**📋 行程标题：成都2日游 · AI 智能定制**\n\n**🗓️ 第1天安排：**\n- 🐼 **成都大熊猫繁育研究基地**（游玩约3小时）\n  - 这里是您最喜欢的熊猫的家！可以近距离观看憨态可掬的大熊猫，非常适合秋季游览。\n- 🌊 **都江堰景区**（游玩约2小时）\n  - 探索这项伟大的古代水利工程，感受历史的厚重与自然的壮美，非常符合您的偏好。\n\n这份行程已经为您妥善保管，您可以随时在平台查看详情。祝您在成都玩得开心，好好享受与熊猫的亲密时光！🎉', '[\"create_itinerary\"]', 1375, 738, 1, NULL, 158.87, '2026-09-01 14:34:56');
INSERT INTO `agent_task` VALUES (4, 1, 2, 'itinerary', '帮我写一篇2天的西安旅游攻略，包含每天的景点安排和实用建议', '🍂 西安2日深度历史游攻略已为您准备好！结合您对历史古迹和自然风光的偏好，这份行程将带您穿越古今。\n\n📅 **行程概览**\n*   **第1天**：探秘秦陵 -> 梦回大唐\n*   **第2天**：皇家园林 -> 登临古城\n\n🗺️ **每日详细安排**\n\n**Day 1：震撼历史与盛唐夜景**\n1.  **秦始皇兵马俑博物馆** (3小时)\n    *   世界第八大奇迹，感受秦军千军万马的磅礴气势。\n2.  **大唐不夜城** (2小时)\n    *   夜晚灯光璀璨，仿佛穿越回盛唐长安，适合拍照打卡。\n3.  **大雁塔（大慈恩寺）** (2.5小时)\n    *   佛教文化圣地，可以登塔俯瞰西安夜景。\n\n**Day 2：皇家园林与古城沧桑**\n1.  **西安华清宫景区** (3小时)\n    *   秋季的华清宫别有一番韵味，不仅有皇家园林美景，还有深厚的历史故事。\n2.  **西安秦始皇帝陵博物院景区** (2小时)\n    *   深入了解秦始皇陵的历史背景与考古发现。\n3.  **西安城墙·碑林历史文化景区** (2.5小时)\n    *   在中国现存规模最大、保存最完整的古城墙上骑行或漫步，俯瞰西安风貌。\n\n💡 **实用小贴士**\n*   🍂 **秋季出行**：西安秋季早晚温差大，建议携带一件薄外套；此时天气干燥，记得多补水。\n*   🍜 **美食推荐**：别忘了品尝肉夹馍、羊肉泡馍、凉皮等特色美食。\n*   🚌 **交通建议**：市内景点建议使用地铁，方便快捷；去兵马俑和华清宫可乘坐游5路（306路）公交。\n*   🎫 **门票预约**：热门景点（尤其是兵马俑）建议提前在官方平台预约门票，以免跑空。\n\n祝您在古都西安拥有一段难忘的旅程！🎒✨', '[\"create_itinerary\"]', 835, 1550, 1, NULL, 297.01, '2026-09-01 16:01:35');

-- ----------------------------
-- Table structure for attraction
-- ----------------------------
DROP TABLE IF EXISTS `attraction`;
CREATE TABLE `attraction`  (
  `attraction_id` int NOT NULL AUTO_INCREMENT COMMENT '景点ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '景点名称',
  `destination_id` int NULL DEFAULT NULL COMMENT '目的地ID',
  `category_id` int NULL DEFAULT NULL COMMENT '分类ID',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '景点描述',
  `address` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '详细地址',
  `longitude` decimal(10, 6) NULL DEFAULT NULL COMMENT '经度',
  `latitude` decimal(10, 6) NULL DEFAULT NULL COMMENT '纬度',
  `ticket_price` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '门票价格',
  `open_time` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '开放时间',
  `rating` decimal(3, 1) NULL DEFAULT 0.0 COMMENT '评分：0.0-5.0',
  `image_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '主图URL',
  `tags` json NULL COMMENT '标签（亲子/网红/无障碍等）',
  `view_count` int NULL DEFAULT 0 COMMENT '浏览次数',
  `status` tinyint NULL DEFAULT 1 COMMENT '状态：0下架 1上架',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `want_count` int NULL DEFAULT 0 COMMENT '想去人数',
  PRIMARY KEY (`attraction_id`) USING BTREE,
  INDEX `idx_name`(`name` ASC) USING BTREE,
  INDEX `fk_attraction_destination`(`destination_id` ASC) USING BTREE,
  INDEX `fk_attraction_category`(`category_id` ASC) USING BTREE,
  CONSTRAINT `fk_attraction_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`category_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_attraction_destination` FOREIGN KEY (`destination_id`) REFERENCES `destination` (`destination_id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 366 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '景点表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of attraction
-- ----------------------------
INSERT INTO `attraction` VALUES (1, '故宫博物院', 1, 2, '北京故宫，旧称紫禁城，是中国明清两代的皇家宫殿，世界上现存规模最大、保存最为完整的木质结构古建筑群之一，馆藏文物186万余件，是了解中国古代宫廷文化的必游之地。', '北京市东城区景山前街4号', 116.397026, 39.918056, 60.00, '周二至周日 08:30-17:00（16:00停止入园）', 4.9, '/uploads/attractions/1.jpg', '[\"历史\", \"文化\", \"亲子\", \"必打卡\"]', 3203, 1, '2026-09-01 11:00:00', 409);
INSERT INTO `attraction` VALUES (2, '八达岭长城', 1, 2, '八达岭长城是明长城中保存最好、最具代表性的一段，地势险要、风光雄伟，是万里长城的精华所在，\"不到长城非好汉\"说的正是这里。', '北京市延庆区G6京藏高速58号出口', 116.024067, 40.354188, 40.00, '旺季 06:30-16:30', 4.8, NULL, '[\"历史\", \"徒步\", \"世界遗产\"]', 2860, 1, '2026-09-01 11:00:00', 392);
INSERT INTO `attraction` VALUES (3, '秦始皇兵马俑博物馆', 2, 4, '秦始皇兵马俑被誉为\"世界第八大奇迹\"，是秦始皇陵的陪葬坑，数千件陶俑陶马神态各异、栩栩如生，展现了两千多年前秦代的军事阵列与雕塑艺术。', '陕西省西安市临潼区秦陵路', 109.278491, 34.384431, 120.00, '08:30-17:00（16:30停止售票）', 4.9, NULL, '[\"历史\", \"世界遗产\", \"必打卡\"]', 2541, 1, '2026-09-01 11:00:00', 345);
INSERT INTO `attraction` VALUES (4, '大唐不夜城', 2, 2, '大唐不夜城以盛唐文化为背景，是一条集文化、旅游、商贸于一体的步行街区，夜晚灯光璀璨、演出不断，\"不倒翁小姐姐\"等网红演艺使其成为西安夜游首选。', '陕西省西安市雁塔区大雁塔脚下', 108.963797, 34.219617, 0.00, '全天开放（演出多为 19:00-22:30）', 4.7, NULL, '[\"夜景\", \"免费\", \"网红\"]', 2100, 1, '2026-09-01 11:00:00', 298);
INSERT INTO `attraction` VALUES (5, '成都大熊猫繁育研究基地', 3, 1, '成都大熊猫繁育研究基地是世界著名的大熊猫迁地保护、科研繁育基地，可以近距离观察大熊猫幼崽、观看熊猫进食与玩耍，是国内最受欢迎的亲子游目的地之一。', '四川省成都市成华区外北熊猫大道1375号', 104.147104, 30.732722, 55.00, '07:30-18:00', 4.8, NULL, '[\"亲子\", \"熊猫\", \"必打卡\"]', 2480, 1, '2026-09-01 11:00:00', 322);
INSERT INTO `attraction` VALUES (6, '都江堰景区', 3, 2, '都江堰是建于公元前256年的大型水利工程，至今仍在发挥防洪灌溉作用，是全世界迄今为止年代最久、唯一留存、以无坝引水为特征的宏大水利工程，被誉为\"世界水利文化的鼻祖\"。', '四川省成都市都江堰市公园路', 103.619842, 31.006785, 80.00, '08:00-18:00', 4.7, NULL, '[\"历史\", \"世界遗产\", \"水利工程\"]', 1560, 1, '2026-09-01 11:00:00', 231);
INSERT INTO `attraction` VALUES (7, '杭州西湖风景名胜区', 4, 1, '西湖三面环山、一面临市，\"欲把西湖比西子，淡妆浓抹总相宜\"。苏堤春晓、断桥残雪、雷峰夕照等西湖十景闻名遐迩，是中国首批国家重点风景名胜区和世界文化遗产。', '浙江省杭州市西湖区龙井路1号', 120.149389, 30.245843, 0.00, '全天开放', 4.9, '/uploads/attractions/7.jpg', '[\"免费\", \"湖泊\", \"漫步\", \"必打卡\"]', 3560, 1, '2026-09-01 11:00:00', 468);
INSERT INTO `attraction` VALUES (8, '灵隐寺', 4, 5, '灵隐寺始建于东晋，又名云林寺，是杭州最早的名刹，背靠北高峰、面朝飞来峰，古木参天、梵音袅袅，济公传说使其家喻户晓，是祈福朝拜胜地。', '浙江省杭州市西湖区灵隐路法云弄1号', 120.098748, 30.240802, 45.00, '06:30-18:00', 4.8, NULL, '[\"寺庙\", \"祈福\", \"文化\"]', 1890, 1, '2026-09-01 11:00:00', 245);
INSERT INTO `attraction` VALUES (9, '三亚亚龙湾', 5, 1, '亚龙湾号称\"天下第一湾\"，月牙形海湾绵延7公里，沙滩细腻洁白、海水清澈湛蓝，冬季水温也在22℃以上，是避寒度假、海滨休闲的绝佳选择。', '海南省三亚市吉阳区亚龙湾国家旅游度假区', 109.657638, 18.207599, 0.00, '全天开放', 4.8, NULL, '[\"海滩\", \"度假\", \"免费\"]', 1980, 1, '2026-09-01 11:00:00', 261);
INSERT INTO `attraction` VALUES (10, '蜈支洲岛', 5, 1, '蜈支洲岛是海南岛周围为数不多的有淡水资源和丰富植被的小岛，海水能见度高、珊瑚保护完好，是潜水观光、海上娱乐的首选之地，被誉为\"中国的马尔代夫\"。', '海南省三亚市吉阳区林旺镇海棠湾', 109.763900, 18.313700, 144.00, '08:00-17:30（登岛截止16:00）', 4.7, NULL, '[\"海岛\", \"潜水\", \"度假\"]', 1750, 1, '2026-09-01 11:00:00', 259);
INSERT INTO `attraction` VALUES (11, '大雁塔（大慈恩寺）', 2, 5, '大雁塔始建于唐永徽三年，是玄奘法师为保存由天竺经丝绸之路带回长安的经卷佛像主持修建的，是西安的标志性建筑，登塔可俯瞰曲江新区全景。', '陕西省西安市雁塔区慈恩路1号', 108.964000, 34.218000, 50.00, '08:00-17:30', 4.7, NULL, '[\"历史\", \"寺庙\", \"夜景\"]', 1650, 1, '2026-09-01 11:00:00', 207);
INSERT INTO `attraction` VALUES (14, '天坛公园', 1, 2, '明清两代帝王祭天、祈谷的场所，是中国现存最大的祭祀建筑群。主体建筑祈年殿是中国古代建筑艺术的杰作，整个建筑群体现了中国古代宇宙观念。', NULL, 116.410000, 39.880000, NULL, NULL, NULL, '/uploads/attractions/14.jpg', '[\"5A景区\", \"文化遗产\"]', 2834, 1, '2026-09-01 14:51:46', 356);
INSERT INTO `attraction` VALUES (15, '颐和园', 1, 2, '中国现存最大的皇家园林，以昆明湖、万寿山为基址，以杭州西湖为蓝本，汲取江南园林的设计手法而建成。被誉为“皇家园林博物馆”。', NULL, 116.280000, 40.000000, NULL, NULL, NULL, '/uploads/attractions/15.jpg', '[\"5A景区\", \"文化遗产\"]', 4007, 1, '2026-09-01 14:51:46', 507);
INSERT INTO `attraction` VALUES (16, '八达岭-慕田峪长城旅游区', 1, 2, '北京长城精华段，八达岭雄踞居庸关北口，慕田峪山势连绵、敌楼密集，是展示明长城军事防御体系和山地景观的代表性景区。', NULL, 116.570000, 40.430000, NULL, NULL, NULL, '/uploads/attractions/16.jpg', '[\"5A景区\", \"文化遗产\"]', 2488, 1, '2026-09-01 14:51:46', 340);
INSERT INTO `attraction` VALUES (17, '明十三陵景区', 1, 2, '明代十三位皇帝陵寝群，以长陵、定陵、昭陵和神道为核心，背靠天寿山，展现明代皇家陵寝制度与建筑格局。', NULL, 116.240000, 40.280000, NULL, NULL, NULL, '/uploads/attractions/17.jpg', '[\"5A景区\", \"文化遗产\"]', 3944, 1, '2026-09-01 14:51:46', 499);
INSERT INTO `attraction` VALUES (18, '恭王府景区', 1, 2, '清代规模最大的王府，曾先后作为和珅、永璘的宅邸。恭王府历经清王朝由鼎盛至衰亡的历史进程，故有“一座恭王府，半部清代史”的说法。', NULL, 116.390000, 39.940000, NULL, NULL, NULL, NULL, '[\"5A景区\", \"文化遗产\"]', 3259, 1, '2026-09-01 14:51:46', 429);
INSERT INTO `attraction` VALUES (19, '北京奥林匹克公园', 1, 1, '2008年北京奥运会的主场馆区，包含鸟巢（国家体育场）、水立方（国家游泳中心）等标志性建筑，是集体育、文化、休闲于一体的综合性公园。', NULL, 116.390000, 40.010000, NULL, NULL, NULL, '/uploads/attractions/19.jpg', '[\"5A景区\", \"现代建筑\"]', 1121, 1, '2026-09-01 14:51:46', 151);
INSERT INTO `attraction` VALUES (20, '圆明园遗址公园', 1, 2, '清代大型皇家园林，由圆明园、长春园和绮春园组成，被誉为“万园之园”。1860年遭英法联军焚毁，现为遗址公园和爱国主义教育基地。', NULL, 116.300000, 40.010000, NULL, NULL, NULL, '/uploads/attractions/20.jpg', '[\"5A景区\", \"文化遗产\"]', 2964, 1, '2026-09-01 14:51:46', 399);
INSERT INTO `attraction` VALUES (21, '北京大运河文化旅游景区', 7, 2, '大运河北京段沿线文化遗产，以大运河文化为主题，展现千年运河的历史风貌。', NULL, 116.710000, 39.890000, NULL, NULL, NULL, '/uploads/attractions/21.jpg', '[\"5A景区\", \"文化遗产\"]', 3541, 1, '2026-09-01 14:51:46', 474);
INSERT INTO `attraction` VALUES (22, '天津古文化街旅游区', 8, 2, '天津卫发祥地，以天后宫为中心，集古文化、民俗、商业于一体。', NULL, 117.190000, 39.140000, NULL, NULL, NULL, '/uploads/attractions/22.jpg', '[\"5A景区\", \"文化遗产\"]', 2315, 1, '2026-09-01 14:51:46', 320);
INSERT INTO `attraction` VALUES (23, '盘山风景名胜区', 9, 1, '位于天津市蓟州区，有“京东第一山”之誉。盘山景色以“五峰八石”、“三盘之胜”而著称，集幽林、古洞、奇峰、秀水于一身。', NULL, 117.280000, 40.100000, NULL, NULL, NULL, '/uploads/attractions/23.jpg', '[\"5A景区\", \"自然风光\"]', 700, 1, '2026-09-01 14:51:46', 104);
INSERT INTO `attraction` VALUES (24, '承德避暑山庄及周围寺庙景区', 10, 2, '清代皇家园林和外八庙建筑群，融合江南园林、北方山水和多民族宗教建筑风格，是清代政治、礼制和避暑生活的重要遗存。', NULL, 117.950000, 40.980000, NULL, NULL, NULL, NULL, '[\"5A景区\", \"文化遗产\"]', 1950, 1, '2026-09-01 14:51:46', 278);
INSERT INTO `attraction` VALUES (25, '保定白洋淀景区', 11, 1, '华北平原最大的淡水湖泊，有“北国江南”之称。抗战时期“雁翎队”的故事发生地，荷花芦苇构成独特水乡风光。', NULL, 115.970000, 38.940000, NULL, NULL, NULL, '/uploads/attractions/25.jpg', '[\"5A景区\", \"自然风光\"]', 1239, 1, '2026-09-01 14:51:46', 156);
INSERT INTO `attraction` VALUES (26, '秦皇岛山海关景区', 12, 2, '明长城东部的重要关隘，有“天下第一关”之称。山海关城东门是明长城东端的起点，与万里之外的嘉峪关遥相呼应。', NULL, 119.760000, 40.010000, NULL, NULL, NULL, '/uploads/attractions/26.jpg', '[\"5A景区\", \"文化遗产\"]', 3809, 1, '2026-09-01 14:51:46', 499);
INSERT INTO `attraction` VALUES (27, '保定野三坡景区', 11, 1, '位于太行山脉和燕山山脉交汇处，以“雄、险、奇、幽”的自然景观闻名。景区有百里峡、龙门天关、鱼谷洞等多个景点。', NULL, 115.390000, 39.670000, NULL, NULL, NULL, '/uploads/attractions/27.jpg', '[\"5A景区\", \"自然风光\"]', 1296, 1, '2026-09-01 14:51:46', 192);
INSERT INTO `attraction` VALUES (28, '石家庄西柏坡景区', 13, 2, '中国革命的圣地，曾是中共中央所在地。党中央在此指挥了辽沈、淮海、平津三大战役，召开了具有伟大历史意义的七届二中全会。', NULL, 113.940000, 38.340000, NULL, NULL, NULL, '/uploads/attractions/28.jpg', '[\"5A景区\", \"红色旅游\"]', 1263, 1, '2026-09-01 14:51:46', 160);
INSERT INTO `attraction` VALUES (29, '唐山清东陵景区', 14, 2, '中国现存规模最宏大、体系最完整、布局最得体的帝王陵墓建筑群之一。埋葬着5位皇帝、15位皇后等共161人。', NULL, 117.680000, 40.170000, NULL, NULL, NULL, '/uploads/attractions/29.jpg', '[\"5A景区\", \"文化遗产\"]', 1692, 1, '2026-09-01 14:51:46', 213);
INSERT INTO `attraction` VALUES (30, '邯郸娲皇宫景区', 15, 2, '中国规模最大、肇建时间最早的祀奉女娲的古建筑群。始建于北齐，依山就势而建，被誉为“华夏祖庙”。', NULL, 113.620000, 36.640000, NULL, NULL, NULL, '/uploads/attractions/30.jpg', '[\"5A景区\", \"文化遗产\"]', 3037, 1, '2026-09-01 14:51:46', 382);
INSERT INTO `attraction` VALUES (31, '保定白石山景区', 11, 1, '位于河北省涞源县，以大理岩峰林地貌著称。主峰海拔2096米，有“北方小黄山”之称。玻璃栈道为全国之最。', NULL, 114.700000, 39.220000, NULL, NULL, NULL, '/uploads/attractions/31.jpg', '[\"5A景区\", \"自然风光\"]', 928, 1, '2026-09-01 14:51:46', 122);
INSERT INTO `attraction` VALUES (32, '邯郸广府古城景区', 15, 2, '中国北方唯一的旱地水城和太极之乡，杨氏太极拳和武氏太极拳发源地。', NULL, 114.730000, 36.700000, NULL, NULL, NULL, '/uploads/attractions/32.jpg', '[\"5A景区\", \"文化遗产\"]', 3607, 1, '2026-09-01 14:51:46', 472);
INSERT INTO `attraction` VALUES (33, '保定清西陵景区', 11, 2, '清朝雍正、嘉庆、道光、光绪四位皇帝及后妃的陵寝所在地。陵区内松柏苍翠，古建宏伟，是中国保存最完整的皇家陵寝群之一。', NULL, 115.360000, 39.370000, NULL, NULL, NULL, '/uploads/attractions/33.jpg', '[\"5A景区\", \"文化遗产\"]', 2424, 1, '2026-09-01 14:51:46', 313);
INSERT INTO `attraction` VALUES (34, '承德金山岭长城景区', 10, 2, '万里长城最精华的一段，以视野开阔、敌楼密集著称。', NULL, 117.250000, 40.700000, NULL, NULL, NULL, '/uploads/attractions/34.jpg', '[\"5A景区\", \"文化遗产\"]', 2299, 1, '2026-09-01 14:51:46', 312);
INSERT INTO `attraction` VALUES (35, '唐山南湖·开滦旅游景区', 14, 1, '由采煤沉降区改造而成的城市生态公园，唐山生态转型典范。', NULL, 118.150000, 39.600000, NULL, NULL, NULL, '/uploads/attractions/35.jpg', '[\"5A景区\", \"现代建筑\"]', 653, 1, '2026-09-01 14:51:46', 97);
INSERT INTO `attraction` VALUES (36, '衡水湖旅游景区', 16, 1, '华北平原唯一保持完整生态系统的淡水湿地。', NULL, 115.640000, 37.620000, NULL, NULL, NULL, '/uploads/attractions/36.jpg', '[\"5A景区\", \"自然风光\"]', 280, 1, '2026-09-01 14:51:46', 75);
INSERT INTO `attraction` VALUES (37, '大同云冈石窟', 17, 2, '中国规模最大的古代石窟群之一，始凿于北魏时期。现存主要洞窟45个，大小窟龛252个，石雕造像51000余躯，为中国规模最大的古代石窟群之一。', NULL, 113.140000, 40.110000, NULL, NULL, NULL, '/uploads/attractions/37.jpg', '[\"5A景区\", \"文化遗产\"]', 2724, 1, '2026-09-01 14:51:46', 375);
INSERT INTO `attraction` VALUES (38, '忻州五台山风景名胜区', 18, 2, '中国佛教四大名山之首，文殊菩萨的道场。五台山寺院林立，现存完整寺院47处，以佛光寺和南禅寺的大殿为中国现存最古老的木结构建筑。', NULL, 113.590000, 38.970000, NULL, NULL, NULL, '/uploads/attractions/38.jpg', '[\"5A景区\", \"文化遗产\"]', 2724, 1, '2026-09-01 14:51:46', 354);
INSERT INTO `attraction` VALUES (39, '晋城皇城相府生态文化旅游区', 19, 2, '清文渊阁大学士兼吏部尚书陈廷敬的故居，是集明清两代城堡式建筑群于一体的官宦宅居古建筑群。', NULL, 112.580000, 35.510000, NULL, NULL, NULL, '/uploads/attractions/39.jpg', '[\"5A景区\", \"文化遗产\"]', 3947, 1, '2026-09-01 14:51:46', 499);
INSERT INTO `attraction` VALUES (40, '晋中绵山风景区', 20, 1, '中国清明节发源地，以介子推的故事闻名。', NULL, 111.960000, 36.910000, NULL, NULL, NULL, '/uploads/attractions/40.jpg', '[\"5A景区\", \"自然风光\"]', 541, 1, '2026-09-01 14:51:46', 93);
INSERT INTO `attraction` VALUES (41, '晋中平遥古城', 20, 2, '中国保存最为完好的四大古城之一，始建于西周宣王时期。古城较为完好地保留着明清时期的基本风貌，是中国古代城市的活样本。', NULL, 112.180000, 37.200000, NULL, NULL, NULL, '/uploads/attractions/41.jpg', '[\"5A景区\", \"文化遗产\"]', 2564, 1, '2026-09-01 14:51:46', 351);
INSERT INTO `attraction` VALUES (42, '忻州雁门关景区', 18, 2, '中华第一关，位于中国山西省忻州市代县县城以北约20公里处的雁门山中。是长城上的重要关隘，以“险”著称。', NULL, 112.880000, 39.180000, NULL, NULL, NULL, '/uploads/attractions/42.jpg', '[\"5A景区\", \"文化遗产\"]', 1979, 1, '2026-09-01 14:51:46', 285);
INSERT INTO `attraction` VALUES (43, '临汾洪洞大槐树寻根祭祖园', 21, 2, '全国以“寻根”和“祭祖”为主题的唯一民祭圣地。明初大移民的历史记忆，“问我祖先在何处，山西洪洞大槐树”。', NULL, 111.680000, 36.270000, NULL, NULL, NULL, '/uploads/attractions/43.jpg', '[\"5A景区\", \"文化遗产\"]', 3206, 1, '2026-09-01 14:51:46', 418);
INSERT INTO `attraction` VALUES (44, '长治太行山大峡谷八泉峡景区', 22, 1, '太行山峡谷景观代表，峡谷深切、峰壁对峙，兼有溪流、瀑布、栈道和高山峡谷游览体验。', NULL, 113.560000, 35.960000, NULL, NULL, NULL, '/uploads/attractions/44.jpg', '[\"5A景区\", \"自然风光\"]', 367, 1, '2026-09-01 14:51:46', 58);
INSERT INTO `attraction` VALUES (45, '临汾云丘山景区', 21, 1, '位于临汾市乡宁县，以奇峰、怪石、清溪、溶洞著称。云丘山拥有国内最大规模的冰洞群，被称为“河汾第一名胜”。', NULL, 111.020000, 35.750000, NULL, NULL, NULL, '/uploads/attractions/45.jpg', '[\"5A景区\", \"自然风光\"]', 1312, 1, '2026-09-01 14:51:46', 173);
INSERT INTO `attraction` VALUES (46, '黄河壶口瀑布旅游区', 21, 1, '黄河由300米宽骤缩为50米，千里黄河一壶收的壮丽景象。', NULL, 110.450000, 36.130000, NULL, NULL, NULL, '/uploads/attractions/46.jpg', '[\"5A景区\", \"自然风光\"]', 1359, 1, '2026-09-01 14:51:46', 179);
INSERT INTO `attraction` VALUES (47, '太原晋祠天龙山景区', 23, 2, '晋祠是中国现存最早的皇家园林，天龙山石窟以精美佛教造像著称。', NULL, 112.400000, 37.720000, NULL, NULL, NULL, '/uploads/attractions/47.jpg', '[\"5A景区\", \"文化遗产\"]', 3593, 1, '2026-09-01 14:51:46', 469);
INSERT INTO `attraction` VALUES (48, '晋中乔家大院景区', 20, 2, '清代商业金融资本家乔致庸的宅院，北方民居建筑明珠。', NULL, 112.440000, 37.410000, NULL, NULL, NULL, '/uploads/attractions/48.jpg', '[\"5A景区\", \"文化遗产\"]', 1845, 1, '2026-09-01 14:51:46', 263);
INSERT INTO `attraction` VALUES (49, '鄂尔多斯响沙湾景区', 24, 1, '中国最大的沙漠旅游区，因沙子会发出轰鸣声而得名。银肯响沙居中国各响沙之首，被誉为“响沙之王”。', NULL, 109.940000, 40.250000, NULL, NULL, NULL, '/uploads/attractions/49.jpg', '[\"5A景区\", \"自然风光\"]', 1359, 1, '2026-09-01 14:51:46', 190);
INSERT INTO `attraction` VALUES (50, '鄂尔多斯成吉思汗陵旅游区', 24, 2, '成吉思汗的衣冠冢，是蒙古族祭祀成吉思汗灵魂的地方。陵园占地约5.5公顷，建筑雄伟，具有浓郁的蒙古族特色。', NULL, 109.800000, 39.370000, NULL, NULL, NULL, '/uploads/attractions/50.jpg', '[\"5A景区\", \"文化遗产\"]', 1948, 1, '2026-09-01 14:51:46', 248);
INSERT INTO `attraction` VALUES (51, '呼伦贝尔中俄边境旅游区', 25, 1, '以满洲里国门、界碑和边境城市风貌为核心，融合中俄边境文化、草原风情和口岸旅游体验。', NULL, 117.350000, 49.630000, NULL, NULL, NULL, '/uploads/attractions/51.jpg', '[\"5A景区\", \"边境风情\"]', 1219, 1, '2026-09-01 14:51:46', 156);
INSERT INTO `attraction` VALUES (52, '兴安盟阿尔山-柴河旅游景区', 26, 1, '横跨大兴安岭南麓，以火山地貌、天池群、森林湿地和温泉资源著称，四季景观分明。', NULL, 120.290000, 46.970000, NULL, NULL, NULL, '/uploads/attractions/52.jpg', '[\"5A景区\", \"自然风光\"]', 516, 1, '2026-09-01 14:51:46', 66);
INSERT INTO `attraction` VALUES (53, '赤峰阿斯哈图石林景区', 27, 1, '世界罕见的花岗岩石林地貌。', NULL, 117.520000, 43.960000, NULL, NULL, NULL, '/uploads/attractions/53.jpg', '[\"5A景区\", \"自然风光\"]', 1327, 1, '2026-09-01 14:51:46', 206);
INSERT INTO `attraction` VALUES (54, '阿拉善盟胡杨林旅游区', 28, 1, '世界仅存三大胡杨林之一，总面积约26000公顷。每到金秋时节，胡杨林一片金黄，蔚为壮观，被誉为“最美胡杨林”。', NULL, 101.080000, 41.960000, NULL, NULL, NULL, '/uploads/attractions/54.jpg', '[\"5A景区\", \"自然风光\"]', 987, 1, '2026-09-01 14:51:46', 157);
INSERT INTO `attraction` VALUES (55, '呼伦贝尔大草原·莫尔格勒河景区', 25, 1, '天下第一曲水莫尔格勒河蜿蜒于呼伦贝尔大草原。', NULL, 119.710000, 49.460000, NULL, NULL, NULL, '/uploads/attractions/55.jpg', '[\"5A景区\", \"自然风光\"]', 752, 1, '2026-09-01 14:51:46', 101);
INSERT INTO `attraction` VALUES (56, '呼和浩特老牛湾黄河大峡谷旅游区', 29, 1, '黄河入晋第一湾，壮美的黄河峡谷和古朴的黄河人家。', NULL, 111.430000, 39.690000, NULL, NULL, NULL, '/uploads/attractions/56.jpg', '[\"5A景区\", \"自然风光\"]', 601, 1, '2026-09-01 14:51:46', 90);
INSERT INTO `attraction` VALUES (57, '沈阳植物园', 30, 1, '中国最大的城市植物园之一，占地面积约211公顷。园内汇集了国内外数千种植物，有百合塔、凤凰广场等标志性建筑。', NULL, 123.650000, 41.860000, NULL, NULL, NULL, '/uploads/attractions/57.jpg', '[\"5A景区\", \"园林景观\"]', 548, 1, '2026-09-01 14:51:46', 82);
INSERT INTO `attraction` VALUES (58, '大连老虎滩海洋公园·极地馆', 31, 3, '大连滨海主题景区，集合海洋动物展示、极地动物馆、海兽表演和海岸风光，是亲子和海洋科普旅游目的地。', NULL, 121.680000, 38.880000, NULL, NULL, NULL, '/uploads/attractions/58.jpg', '[\"5A景区\", \"主题乐园\"]', 740, 1, '2026-09-01 14:51:46', 114);
INSERT INTO `attraction` VALUES (59, '大连金石滩景区', 31, 1, '集地质奇观、海滨风光、主题于一体的综合旅游区。', NULL, 122.000000, 39.100000, NULL, NULL, NULL, '/uploads/attractions/59.jpg', '[\"5A景区\", \"自然风光\"]', 555, 1, '2026-09-01 14:51:46', 99);
INSERT INTO `attraction` VALUES (60, '本溪水洞景区', 32, 1, '世界最长的地下充水溶洞，已探明的地下暗河全长3000余米。洞内钟乳石形态各异，泛舟其中如入仙境。', NULL, 124.080000, 41.300000, NULL, NULL, NULL, '/uploads/attractions/60.jpg', '[\"5A景区\", \"自然风光\"]', 354, 1, '2026-09-01 14:51:46', 46);
INSERT INTO `attraction` VALUES (61, '鞍山千山风景名胜区', 33, 1, '位于辽宁省鞍山市东南，为长白山支脉。千山有“无峰不奇，无石不峭，无庙不古”之誉，以奇峰、岩松、古庙、梨花为四绝。', NULL, 123.140000, 41.030000, NULL, NULL, NULL, '/uploads/attractions/61.jpg', '[\"5A景区\", \"自然风光\"]', 1207, 1, '2026-09-01 14:51:46', 191);
INSERT INTO `attraction` VALUES (62, '盘锦红海滩风景廊道景区', 34, 1, '以碱蓬草形成的红色湿地景观闻名，秋季滩涂如红毯铺展，也是丹顶鹤、黑嘴鸥等鸟类栖息地。', NULL, 121.860000, 40.840000, NULL, NULL, NULL, '/uploads/attractions/62.jpg', '[\"5A景区\", \"自然风光\"]', 872, 1, '2026-09-01 14:51:46', 144);
INSERT INTO `attraction` VALUES (63, '本溪五女山景区', 32, 2, '高句丽开国都城遗址，世界文化遗产。', NULL, 125.390000, 41.300000, NULL, NULL, NULL, '/uploads/attractions/63.jpg', '[\"5A景区\", \"文化遗产\"]', 2705, 1, '2026-09-01 14:51:46', 351);
INSERT INTO `attraction` VALUES (64, '长白山景区', 35, 1, '中朝两国的界山，中华十大名山之一。长白山天池是中国最高、最深、最大的火山口湖，松花江、鸭绿江、图们江的发源地。', NULL, 128.080000, 42.050000, NULL, NULL, NULL, '/uploads/attractions/64.jpg', '[\"5A景区\", \"自然风光\"]', 540, 1, '2026-09-01 14:51:46', 70);
INSERT INTO `attraction` VALUES (65, '长春伪满皇宫博物院', 36, 2, '清朝末代皇帝爱新觉罗·溥仪充当伪满洲国傀儡皇帝时的宫殿。是中国比较完整的宫廷遗址之一。', NULL, 125.350000, 43.910000, NULL, NULL, NULL, '/uploads/attractions/65.jpg', '[\"5A景区\", \"文化遗产\"]', 3681, 1, '2026-09-01 14:51:46', 475);
INSERT INTO `attraction` VALUES (66, '长春净月潭景区', 36, 1, '亚洲最大的人工森林，因形似弯月而得名。', NULL, 125.460000, 43.800000, NULL, NULL, NULL, '/uploads/attractions/66.jpg', '[\"5A景区\", \"自然风光\"]', 1183, 1, '2026-09-01 14:51:46', 172);
INSERT INTO `attraction` VALUES (67, '延边敦化六鼎山文化旅游区', 37, 2, '位于长白山腹地，以金鼎大佛和佛教文化为核心。金鼎大佛高48米，是世界上最大的释迦牟尼佛坐像之一。', NULL, 128.240000, 43.320000, NULL, NULL, NULL, '/uploads/attractions/67.jpg', '[\"5A景区\", \"文化遗产\"]', 3792, 1, '2026-09-01 14:51:46', 512);
INSERT INTO `attraction` VALUES (68, '长春长影世纪城景区', 36, 3, '中国第一家世界级电影主题娱乐园。', NULL, 125.450000, 43.770000, NULL, NULL, NULL, '/uploads/attractions/68.jpg', '[\"5A景区\", \"主题乐园\"]', 1498, 1, '2026-09-01 14:51:46', 223);
INSERT INTO `attraction` VALUES (69, '长春世界雕塑园', 36, 1, '世界上最大的建于城市中的雕塑公园。汇集了来自216个国家和地区的400多位雕塑家的439件作品。', NULL, 125.330000, 43.820000, NULL, NULL, NULL, '/uploads/attractions/69.jpg', '[\"5A景区\", \"园林景观\"]', 1140, 1, '2026-09-01 14:51:46', 168);
INSERT INTO `attraction` VALUES (70, '通化高句丽文物古迹旅游景区', 38, 2, '世界文化遗产，以高句丽王城、王陵和贵族墓葬为主体。', NULL, 126.150000, 41.160000, NULL, NULL, NULL, '/uploads/attractions/70.jpg', '[\"5A景区\", \"文化遗产\"]', 3916, 1, '2026-09-01 14:51:46', 512);
INSERT INTO `attraction` VALUES (71, '松原查干湖景区', 39, 1, '中国十大淡水湖之一，冬季冰雪渔猎文化节闻名全国。', NULL, 124.430000, 45.200000, NULL, NULL, NULL, '/uploads/attractions/71.jpg', '[\"5A景区\", \"自然风光\"]', 1007, 1, '2026-09-01 14:51:46', 159);
INSERT INTO `attraction` VALUES (72, '白城大安嫩江湾旅游区', 40, 1, '嫩江流入吉林的第一个湾，以湿地风光和辽金文化著称。', NULL, 124.300000, 45.520000, NULL, NULL, NULL, '/uploads/attractions/72.jpg', '[\"5A景区\", \"自然风光\"]', 1416, 1, '2026-09-01 14:51:46', 195);
INSERT INTO `attraction` VALUES (73, '哈尔滨太阳岛景区', 41, 1, '位于松花江北岸，是哈尔滨的标志性景区。冬季的太阳岛国际雪雕艺术博览会闻名遐迩。', NULL, 126.600000, 45.790000, NULL, NULL, NULL, '/uploads/attractions/73.jpg', '[\"5A景区\", \"自然风光\"]', 1258, 1, '2026-09-01 14:51:46', 189);
INSERT INTO `attraction` VALUES (74, '牡丹江镜泊湖景区', 42, 1, '中国最大、世界第二大的高山堰塞湖。吊水楼瀑布是镜泊湖最著名的景观，湖光山色美不胜收。', NULL, 128.950000, 44.060000, NULL, NULL, NULL, '/uploads/attractions/74.jpg', '[\"5A景区\", \"自然风光\"]', 544, 1, '2026-09-01 14:51:46', 92);
INSERT INTO `attraction` VALUES (75, '黑河五大连池景区', 43, 1, '世界地质公园，以火山地貌和矿泉资源闻名。由14座新老期火山喷发形成5个串珠状湖泊，被誉为“天然火山博物馆”。', NULL, 126.260000, 48.710000, NULL, NULL, NULL, '/uploads/attractions/75.jpg', '[\"5A景区\", \"自然风光\"]', 1348, 1, '2026-09-01 14:51:46', 193);
INSERT INTO `attraction` VALUES (76, '伊春林海奇石景区', 44, 1, '小兴安岭森林生态景区，以花岗岩奇石、原始林海和溪谷景观为特色，展现北方森林康养风貌。', NULL, 129.450000, 48.450000, NULL, NULL, NULL, '/uploads/attractions/76.jpg', '[\"5A景区\", \"自然风光\"]', 1008, 1, '2026-09-01 14:51:46', 136);
INSERT INTO `attraction` VALUES (77, '大兴安岭北极村旅游景区', 45, 1, '中国最北端旅游村镇之一，以极昼、极光、界江风光和最北邮局等地理标志体验闻名。', NULL, 122.360000, 53.480000, NULL, NULL, NULL, '/uploads/attractions/77.jpg', '[\"5A景区\", \"自然风光\"]', 794, 1, '2026-09-01 14:51:46', 118);
INSERT INTO `attraction` VALUES (78, '鸡西虎头旅游景区', 46, 1, '位于乌苏里江畔，集虎头要塞遗址、边境江岸风光和二战历史遗存于一体，兼具红色教育与界江观光。', NULL, 133.660000, 46.000000, NULL, NULL, NULL, '/uploads/attractions/78.jpg', '[\"5A景区\", \"自然风光\"]', 749, 1, '2026-09-01 14:51:46', 118);
INSERT INTO `attraction` VALUES (79, '齐齐哈尔扎龙生态旅游区', 47, 1, '中国最大的以鹤类为主的珍稀水禽自然保护区，丹顶鹤故乡。', NULL, 124.240000, 47.200000, NULL, NULL, NULL, '/uploads/attractions/79.jpg', '[\"5A景区\", \"自然风光\"]', 1161, 1, '2026-09-01 14:51:46', 168);
INSERT INTO `attraction` VALUES (80, '东方明珠广播电视塔', 48, 1, '陆家嘴地标建筑，集城市观光、广播电视发射、展览和娱乐功能于一体，可俯瞰黄浦江两岸天际线。', NULL, 121.500000, 31.240000, NULL, NULL, NULL, '/uploads/attractions/80.jpg', '[\"5A景区\", \"现代建筑\"]', 762, 1, '2026-09-01 14:51:46', 97);
INSERT INTO `attraction` VALUES (81, '上海野生动物园', 48, 3, '中国首座国家级野生动物园，汇集了世界各地代表性动物200余种、上万余头（只）。', NULL, 121.720000, 31.060000, NULL, NULL, NULL, '/uploads/attractions/81.jpg', '[\"5A景区\", \"主题乐园\"]', 1424, 1, '2026-09-01 14:51:46', 197);
INSERT INTO `attraction` VALUES (82, '上海科技馆', 48, 4, '中国重要的科普教育基地，设有地壳探秘、生物万象、智慧之光等11个主题展区，拥有IMAX球幕影院。', NULL, 121.540000, 31.220000, NULL, NULL, NULL, '/uploads/attractions/82.jpg', '[\"5A景区\", \"博物馆\"]', 737, 1, '2026-09-01 14:51:46', 103);
INSERT INTO `attraction` VALUES (83, '中共一大·二大·四大纪念馆景区', 48, 2, '串联中共一大、二大、四大相关纪念场馆，展示中国共产党早期组织创建、纲领形成和城市革命活动历程。', NULL, 121.480000, 31.220000, NULL, NULL, NULL, '/uploads/attractions/83.jpg', '[\"5A景区\", \"红色旅游\"]', 513, 1, '2026-09-01 14:51:46', 102);
INSERT INTO `attraction` VALUES (84, '西沙明珠湖景区', 48, 1, '位于崇明岛，以湖泊湿地生态为核心。', NULL, 121.260000, 31.750000, NULL, NULL, NULL, '/uploads/attractions/84.jpg', '[\"5A景区\", \"自然风光\"]', 1452, 1, '2026-09-01 14:51:46', 218);
INSERT INTO `attraction` VALUES (85, '苏州园林（拙政园·留园·虎丘）', 49, 2, '中国古典园林的代表，拙政园是苏州最大的古典园林，留园以建筑布局精巧著称，虎丘有“吴中第一名胜”之誉。', NULL, 120.630000, 31.320000, NULL, NULL, NULL, '/uploads/attractions/85.jpg', '[\"5A景区\", \"文化遗产\"]', 1706, 1, '2026-09-01 14:51:46', 241);
INSERT INTO `attraction` VALUES (86, '苏州周庄古镇景区', 49, 2, '中国第一水乡，始建于1086年。镇内保存了大量明清建筑，以沈厅、张厅最为著名，“小桥流水人家”的典型江南水乡。', NULL, 120.850000, 31.110000, NULL, NULL, NULL, '/uploads/attractions/86.jpg', '[\"5A景区\", \"文化遗产\"]', 2784, 1, '2026-09-01 14:51:46', 377);
INSERT INTO `attraction` VALUES (87, '南京钟山风景名胜区-中山陵园风景区', 50, 2, '包含中山陵、明孝陵、灵谷寺等众多名胜古迹。中山陵是孙中山先生的陵墓，明孝陵是明太祖朱元璋的陵墓。', NULL, 118.850000, 32.050000, NULL, NULL, NULL, '/uploads/attractions/87.jpg', '[\"5A景区\", \"文化遗产\"]', 2299, 1, '2026-09-01 14:51:46', 308);
INSERT INTO `attraction` VALUES (88, '无锡影视基地三国水浒城景区', 51, 3, '中央电视台为拍摄《三国演义》和《水浒传》而建的影视基地。依山傍水，景色秀丽。', NULL, 120.230000, 31.480000, NULL, NULL, NULL, '/uploads/attractions/88.jpg', '[\"5A景区\", \"主题乐园\"]', 324, 1, '2026-09-01 14:51:46', 57);
INSERT INTO `attraction` VALUES (89, '无锡灵山大佛景区', 51, 2, '灵山大佛高88米，世界最高露天青铜释迦牟尼立像。', NULL, 120.100000, 31.430000, NULL, NULL, NULL, '/uploads/attractions/89.jpg', '[\"5A景区\", \"文化遗产\"]', 1646, 1, '2026-09-01 14:51:46', 227);
INSERT INTO `attraction` VALUES (90, '苏州同里古镇景区', 49, 2, '江南六大古镇之一，始建于宋代。镇内家家临水，户户通舟，以退思园最为著名，被列入世界文化遗产。', NULL, 120.720000, 31.150000, NULL, NULL, NULL, '/uploads/attractions/90.jpg', '[\"5A景区\", \"文化遗产\"]', 2333, 1, '2026-09-01 14:51:46', 307);
INSERT INTO `attraction` VALUES (91, '南京夫子庙-秦淮风光带', 50, 2, '以夫子庙古建筑群为中心，以十里内秦淮河为轴线。集古迹、园林、画舫、市街和民俗于一体。', NULL, 118.790000, 32.020000, NULL, NULL, NULL, '/uploads/attractions/91.jpg', '[\"5A景区\", \"文化遗产\"]', 2729, 1, '2026-09-01 14:51:46', 353);
INSERT INTO `attraction` VALUES (92, '常州环球恐龙城休闲旅游区', 52, 3, '中国最大的恐龙主题乐园，集恐龙谷温泉、恐龙城大剧场、迪诺水镇等于一体。', NULL, 120.000000, 31.820000, NULL, NULL, NULL, '/uploads/attractions/92.jpg', '[\"5A景区\", \"主题乐园\"]', 964, 1, '2026-09-01 14:51:46', 136);
INSERT INTO `attraction` VALUES (93, '扬州瘦西湖风景区', 53, 1, '“两堤花柳全依水，一路楼台直到山”的湖上园林。瘦西湖以“瘦”为特征，是扬州雍容华贵的象征。', NULL, 119.420000, 32.410000, NULL, NULL, NULL, '/uploads/attractions/93.jpg', '[\"5A景区\", \"自然风光\"]', 1049, 1, '2026-09-01 14:51:46', 132);
INSERT INTO `attraction` VALUES (94, '南通濠河风景区', 54, 1, '国内保存最完整的古护城河之一，全长约10公里。濠河环绕南通老城区，被誉为“城市的翡翠项链”。', NULL, 120.870000, 32.010000, NULL, NULL, NULL, '/uploads/attractions/94.jpg', '[\"5A景区\", \"自然风光\"]', 855, 1, '2026-09-01 14:51:46', 147);
INSERT INTO `attraction` VALUES (95, '泰州溱湖旅游景区', 55, 1, '以溱湖为主体的湿地公园，溱潼会船节闻名。', NULL, 120.080000, 32.610000, NULL, NULL, NULL, '/uploads/attractions/95.jpg', '[\"5A景区\", \"自然风光\"]', 925, 1, '2026-09-01 14:51:46', 151);
INSERT INTO `attraction` VALUES (96, '苏州金鸡湖景区', 49, 1, '中国最大的城市湖泊公园，以现代都市风貌著称。', NULL, 120.700000, 31.310000, NULL, NULL, NULL, '/uploads/attractions/96.jpg', '[\"5A景区\", \"现代建筑\"]', 562, 1, '2026-09-01 14:51:46', 87);
INSERT INTO `attraction` VALUES (97, '镇江三山景区（金山·焦山·北固山）', 56, 1, '金山以“水漫金山”的传说闻名，焦山以碑林著称，北固山以甘露寺为胜，三山遥相呼应。', NULL, 119.420000, 32.220000, NULL, NULL, NULL, '/uploads/attractions/97.jpg', '[\"5A景区\", \"自然风光\"]', 1138, 1, '2026-09-01 14:51:46', 159);
INSERT INTO `attraction` VALUES (98, '无锡鼋头渚景区', 51, 1, '太湖风景名胜区的精华所在，有“太湖第一名胜”之称。鼋头渚樱花谷是中国最大的樱花观赏地之一。', NULL, 120.230000, 31.520000, NULL, NULL, NULL, '/uploads/attractions/98.jpg', '[\"5A景区\", \"自然风光\"]', 1201, 1, '2026-09-01 14:51:46', 183);
INSERT INTO `attraction` VALUES (99, '苏州吴中太湖旅游区', 49, 1, '以太湖山水为主体，包含东山、西山、光福等景区。碧螺春茶的原产地，太湖风光的精华所在。', NULL, 120.460000, 31.150000, NULL, NULL, NULL, '/uploads/attractions/99.jpg', '[\"5A景区\", \"自然风光\"]', 1092, 1, '2026-09-01 14:51:46', 171);
INSERT INTO `attraction` VALUES (100, '苏州沙家浜·虞山尚湖旅游区', 49, 1, '沙家浜以芦苇荡闻名，因京剧《沙家浜》而名扬天下。虞山尚湖以山水相依著称。', NULL, 120.710000, 31.670000, NULL, NULL, NULL, '/uploads/attractions/100.jpg', '[\"5A景区\", \"自然风光\"]', 358, 1, '2026-09-01 14:51:46', 81);
INSERT INTO `attraction` VALUES (101, '常州天目湖景区', 52, 1, '以山水湖泊和生态休闲著称，涵盖天目湖山水园、南山竹海等区域，湖光、竹海和温泉度假资源丰富。', NULL, 119.430000, 31.320000, NULL, NULL, NULL, '/uploads/attractions/101.jpg', '[\"5A景区\", \"自然风光\"]', 916, 1, '2026-09-01 14:51:46', 149);
INSERT INTO `attraction` VALUES (102, '镇江茅山景区', 56, 2, '道教名山之一，以茅山道院、九霄万福宫和山林景观闻名，兼具宗教文化与抗战历史记忆。', NULL, 119.320000, 31.780000, NULL, NULL, NULL, '/uploads/attractions/102.jpg', '[\"5A景区\", \"文化遗产\"]', 2647, 1, '2026-09-01 14:51:46', 357);
INSERT INTO `attraction` VALUES (103, '淮安周恩来故里景区', 57, 2, '以周恩来纪念馆、故居和童年读书处等为核心，系统展示周恩来生平事迹和淮安人文风貌。', NULL, 119.150000, 33.510000, NULL, NULL, NULL, '/uploads/attractions/103.jpg', '[\"5A景区\", \"红色旅游\"]', 704, 1, '2026-09-01 14:51:46', 114);
INSERT INTO `attraction` VALUES (104, '盐城中华麋鹿园景区', 58, 1, '位于黄海湿地，保护和展示麋鹿种群及滨海湿地生态，是观赏麋鹿、候鸟和海岸湿地的重要基地。', NULL, 120.820000, 32.980000, NULL, NULL, NULL, '/uploads/attractions/104.jpg', '[\"5A景区\", \"自然风光\"]', 573, 1, '2026-09-01 14:51:46', 84);
INSERT INTO `attraction` VALUES (105, '徐州云龙湖景区', 59, 1, '徐州城市山水名片，以云龙湖水域、云龙山和滨湖休闲空间构成，兼具自然景观与城市公园体验。', NULL, 117.150000, 34.240000, NULL, NULL, NULL, '/uploads/attractions/105.jpg', '[\"5A景区\", \"自然风光\"]', 553, 1, '2026-09-01 14:51:46', 91);
INSERT INTO `attraction` VALUES (106, '连云港花果山景区', 60, 1, '《西游记》中花果山的原型，有“东海第一胜境”之称。主峰玉女峰海拔624.4米，是江苏省最高峰。', NULL, 119.280000, 34.650000, NULL, NULL, NULL, '/uploads/attractions/106.jpg', '[\"5A景区\", \"自然风光\"]', 848, 1, '2026-09-01 14:51:46', 139);
INSERT INTO `attraction` VALUES (107, '常州春秋淹城旅游区', 52, 2, '中国最古老最完整的地面城池遗址，建于春秋时期。', NULL, 119.920000, 31.700000, NULL, NULL, NULL, '/uploads/attractions/107.jpg', '[\"5A景区\", \"文化遗产\"]', 3548, 1, '2026-09-01 14:51:46', 463);
INSERT INTO `attraction` VALUES (108, '无锡惠山古镇景区', 51, 2, '以祠堂文化为核心的江南古镇，保存118处古祠堂。', NULL, 120.270000, 31.580000, NULL, NULL, NULL, '/uploads/attractions/108.jpg', '[\"5A景区\", \"文化遗产\"]', 3300, 1, '2026-09-01 14:51:46', 452);
INSERT INTO `attraction` VALUES (109, '宿迁洪泽湖湿地景区', 61, 1, '中国第四大淡水湖洪泽湖的湿地保护区。', NULL, 118.330000, 33.250000, NULL, NULL, NULL, '/uploads/attractions/109.jpg', '[\"5A景区\", \"自然风光\"]', 1082, 1, '2026-09-01 14:51:46', 153);
INSERT INTO `attraction` VALUES (110, '连云港连岛景区', 60, 1, '江苏省最大的海岛。', NULL, 119.440000, 34.770000, NULL, NULL, NULL, '/uploads/attractions/110.jpg', '[\"5A景区\", \"自然风光\"]', 1366, 1, '2026-09-01 14:51:46', 180);
INSERT INTO `attraction` VALUES (111, '温州雁荡山风景名胜区', 62, 1, '中国十大名山之一，以奇峰怪石、古洞石室、飞瀑流泉著称。素有“海上名山”、“寰中绝胜”之誉。', NULL, 121.030000, 28.370000, NULL, NULL, NULL, '/uploads/attractions/111.jpg', '[\"5A景区\", \"自然风光\"]', 785, 1, '2026-09-01 14:51:46', 131);
INSERT INTO `attraction` VALUES (112, '舟山普陀山风景名胜区', 63, 2, '中国佛教四大名山之一，观音菩萨的道场。普陀山四面环海，以“海天佛国”著称。', NULL, 122.390000, 30.000000, NULL, NULL, NULL, '/uploads/attractions/112.jpg', '[\"5A景区\", \"文化遗产\"]', 1855, 1, '2026-09-01 14:51:46', 247);
INSERT INTO `attraction` VALUES (113, '杭州千岛湖风景名胜区', 4, 1, '为建设新安江水电站拦蓄而成的人工湖，拥有1078个翠岛。湖水清澈，水质达国家一级标准，被誉为“天下第一秀水”。', NULL, 119.060000, 29.550000, NULL, NULL, NULL, '/uploads/attractions/113.jpg', '[\"5A景区\", \"自然风光\"]', 927, 1, '2026-09-01 14:51:46', 136);
INSERT INTO `attraction` VALUES (114, '嘉兴乌镇古镇旅游区', 64, 2, '江南水乡古镇代表，分东栅、西栅等街区，保存传统民居、桥梁河道和水乡生活场景。', NULL, 120.480000, 30.750000, NULL, NULL, NULL, '/uploads/attractions/114.jpg', '[\"5A景区\", \"文化遗产\"]', 2877, 1, '2026-09-01 14:51:46', 374);
INSERT INTO `attraction` VALUES (115, '宁波溪口-滕头旅游景区', 65, 2, '溪口是蒋介石的故里，有蒋氏故居等民国历史遗迹。滕头是全球生态500佳，以生态农业闻名。', NULL, 121.210000, 29.680000, NULL, NULL, NULL, '/uploads/attractions/115.jpg', '[\"5A景区\", \"文化遗产\"]', 2320, 1, '2026-09-01 14:51:46', 300);
INSERT INTO `attraction` VALUES (116, '金华横店影视城景区', 66, 3, '亚洲最大的影视拍摄基地，被称为“中国好莱坞”。建有秦王宫、清明上河图、明清宫苑等跨越千年的影视拍摄场景。', NULL, 120.310000, 29.130000, NULL, NULL, NULL, '/uploads/attractions/116.jpg', '[\"5A景区\", \"主题乐园\"]', 781, 1, '2026-09-01 14:51:46', 105);
INSERT INTO `attraction` VALUES (117, '嘉兴南湖旅游区', 64, 2, '中共一大的闭幕地，中国共产党的诞生地。南湖红船是中国共产党梦想起航的地方。', NULL, 120.750000, 30.750000, NULL, NULL, NULL, '/uploads/attractions/117.jpg', '[\"5A景区\", \"红色旅游\"]', 925, 1, '2026-09-01 14:51:46', 123);
INSERT INTO `attraction` VALUES (118, '杭州西溪湿地旅游区', 4, 1, '中国首个国家湿地公园，一曲溪流一曲烟。', NULL, 120.060000, 30.260000, NULL, NULL, NULL, '/uploads/attractions/118.jpg', '[\"5A景区\", \"自然风光\"]', 782, 1, '2026-09-01 14:51:46', 111);
INSERT INTO `attraction` VALUES (119, '绍兴鲁迅故里·沈园景区', 67, 2, '鲁迅先生诞生和少年时期生活的地方。沈园是宋代著名园林，因陆游与唐婉的爱情故事闻名。', NULL, 120.580000, 29.990000, NULL, NULL, NULL, '/uploads/attractions/119.jpg', '[\"5A景区\", \"文化遗产\"]', 3970, 1, '2026-09-01 14:51:46', 503);
INSERT INTO `attraction` VALUES (120, '衢州根宫佛国文化旅游区', 68, 2, '以大型根雕艺术和佛教文化展示为核心，依托山水园林布局，呈现根艺造像、禅意景观和民俗文化。', NULL, 118.390000, 29.140000, NULL, NULL, NULL, '/uploads/attractions/120.jpg', '[\"5A景区\", \"文化遗产\"]', 3892, 1, '2026-09-01 14:51:46', 520);
INSERT INTO `attraction` VALUES (121, '湖州南浔古镇景区', 69, 2, '中国历史文化名镇，素有“文化之邦”、“诗书之乡”之称。南浔古镇以丝绸业闻名，中西合璧的建筑独具特色。', NULL, 120.440000, 30.880000, NULL, NULL, NULL, '/uploads/attractions/121.jpg', '[\"5A景区\", \"文化遗产\"]', 3550, 1, '2026-09-01 14:51:46', 469);
INSERT INTO `attraction` VALUES (122, '台州天台山景区', 70, 2, '佛教天台宗的发源地，道教南宗的祖庭。国清寺是中国佛教天台宗的根本道场。', NULL, 121.050000, 29.230000, NULL, NULL, NULL, '/uploads/attractions/122.jpg', '[\"5A景区\", \"文化遗产\"]', 2073, 1, '2026-09-01 14:51:46', 285);
INSERT INTO `attraction` VALUES (123, '台州神仙居景区', 70, 1, '以火山流纹岩地貌为特色，有“神仙居之奇，在于峰奇、石奇、洞奇”之说。如意桥是世界最大高空悬挑玻璃桥。', NULL, 120.610000, 28.690000, NULL, NULL, NULL, '/uploads/attractions/123.jpg', '[\"5A景区\", \"自然风光\"]', 934, 1, '2026-09-01 14:51:46', 133);
INSERT INTO `attraction` VALUES (124, '嘉兴西塘古镇旅游景区', 64, 2, '生活着的千年古镇，以廊棚和古弄著称。', NULL, 120.890000, 30.940000, NULL, NULL, NULL, '/uploads/attractions/124.jpg', '[\"5A景区\", \"文化遗产\"]', 3214, 1, '2026-09-01 14:51:46', 402);
INSERT INTO `attraction` VALUES (125, '衢州江郎山·廿八都旅游区', 68, 1, '江郎山以三爿石著称，廿八都是保存完好的古驿站。', NULL, 118.480000, 28.290000, NULL, NULL, NULL, '/uploads/attractions/125.jpg', '[\"5A景区\", \"自然风光\"]', 826, 1, '2026-09-01 14:51:46', 139);
INSERT INTO `attraction` VALUES (126, '宁波天一阁·月湖景区', 65, 2, '天一阁是中国现存最古老的私人藏书楼。', NULL, 121.540000, 29.870000, NULL, NULL, NULL, '/uploads/attractions/126.jpg', '[\"5A景区\", \"文化遗产\"]', 3354, 1, '2026-09-01 14:51:46', 434);
INSERT INTO `attraction` VALUES (127, '丽水缙云仙都景区', 71, 1, '以峰岩奇绝、山水神秀为特色。鼎湖峰高170.8米，被誉为“天下第一峰”，是轩辕黄帝炼丹升天之地。', NULL, 120.130000, 28.690000, NULL, NULL, NULL, '/uploads/attractions/127.jpg', '[\"5A景区\", \"自然风光\"]', 1126, 1, '2026-09-01 14:51:46', 150);
INSERT INTO `attraction` VALUES (128, '温州刘伯温故里景区', 62, 2, '明朝开国元勋刘伯温的故乡。', NULL, 119.990000, 27.880000, NULL, NULL, NULL, '/uploads/attractions/128.jpg', '[\"5A景区\", \"文化遗产\"]', 3126, 1, '2026-09-01 14:51:46', 392);
INSERT INTO `attraction` VALUES (129, '台州台州府城文化旅游区', 70, 2, '以江南长城和紫阳古街闻名。', NULL, 121.120000, 28.850000, NULL, NULL, NULL, '/uploads/attractions/129.jpg', '[\"5A景区\", \"文化遗产\"]', 1570, 1, '2026-09-01 14:51:46', 215);
INSERT INTO `attraction` VALUES (130, '丽水云和梯田景区', 71, 1, '拥有1000多年历史的梯田群，跨越高山、丘谷三个梯度。云雾缭绕中层层叠叠的梯田如诗如画。', NULL, 119.490000, 28.050000, NULL, NULL, NULL, '/uploads/attractions/130.jpg', '[\"5A景区\", \"自然风光\"]', 356, 1, '2026-09-01 14:51:46', 54);
INSERT INTO `attraction` VALUES (131, '金华双龙风景旅游区', 66, 1, '以双龙洞为代表的溶洞景区，卧舟入洞为全国独有。', NULL, 119.640000, 29.180000, NULL, NULL, NULL, '/uploads/attractions/131.jpg', '[\"5A景区\", \"自然风光\"]', 801, 1, '2026-09-01 14:51:46', 131);
INSERT INTO `attraction` VALUES (132, '黄山风景区', 72, 1, '中国山岳景观代表，以奇松、怪石、云海、温泉和冬雪著称，兼具自然美学和徽州文化影响。', NULL, 118.160000, 30.140000, NULL, NULL, NULL, '/uploads/attractions/132.jpg', '[\"5A景区\", \"自然风光\"]', 1437, 1, '2026-09-01 14:51:46', 184);
INSERT INTO `attraction` VALUES (133, '池州九华山风景区', 73, 2, '中国佛教四大名山之一，地藏菩萨的道场。九华山以佛教文化和自然美景著称，现存古寺庙99座。', NULL, 117.810000, 30.490000, NULL, NULL, NULL, '/uploads/attractions/133.jpg', '[\"5A景区\", \"文化遗产\"]', 1972, 1, '2026-09-01 14:51:46', 258);
INSERT INTO `attraction` VALUES (134, '安庆天柱山风景区', 74, 1, '古称皖山，安徽省简称皖由此而来。', NULL, 116.460000, 30.740000, NULL, NULL, NULL, '/uploads/attractions/134.jpg', '[\"5A景区\", \"自然风光\"]', 681, 1, '2026-09-01 14:51:46', 88);
INSERT INTO `attraction` VALUES (135, '黄山皖南古村落（西递·宏村）', 72, 2, '徽派古村落代表，白墙黛瓦、祠堂民居和水系布局保存完整，展现皖南宗族聚落与传统建筑艺术。', NULL, 118.000000, 29.900000, NULL, NULL, NULL, '/uploads/attractions/135.jpg', '[\"5A景区\", \"文化遗产\"]', 3649, 1, '2026-09-01 14:51:46', 478);
INSERT INTO `attraction` VALUES (136, '六安天堂寨旅游景区', 75, 1, '位于大别山腹地，有“植物的王国、动物的乐园、圣水的故乡”之称。主峰天堂寨海拔1729.13米。', NULL, 115.780000, 31.140000, NULL, NULL, NULL, '/uploads/attractions/136.jpg', '[\"5A景区\", \"自然风光\"]', 1497, 1, '2026-09-01 14:51:46', 205);
INSERT INTO `attraction` VALUES (137, '宣城绩溪龙川景区', 76, 2, '胡姓聚族而居的古村落，已有一千六百余年历史。龙川胡氏宗祠被誉为“江南第一祠”。', NULL, 118.670000, 30.080000, NULL, NULL, NULL, '/uploads/attractions/137.jpg', '[\"5A景区\", \"文化遗产\"]', 3330, 1, '2026-09-01 14:51:46', 443);
INSERT INTO `attraction` VALUES (138, '阜阳八里河景区', 77, 1, '位于淮河中游南岸，是皖北平原上的一颗明珠。景区由“世界风光”、“锦绣中华”、“碧波游览”等区域组成。', NULL, 116.300000, 32.570000, NULL, NULL, NULL, '/uploads/attractions/138.jpg', '[\"5A景区\", \"自然风光\"]', 1342, 1, '2026-09-01 14:51:46', 205);
INSERT INTO `attraction` VALUES (139, '黄山古徽州文化旅游区', 72, 2, '以徽州古城、棠樾牌坊群为代表，集中展示徽文化。', NULL, 118.440000, 29.860000, NULL, NULL, NULL, '/uploads/attractions/139.jpg', '[\"5A景区\", \"文化遗产\"]', 1705, 1, '2026-09-01 14:51:46', 242);
INSERT INTO `attraction` VALUES (140, '合肥三河古镇景区', 78, 2, '中国历史文化名镇，距今已有2500多年历史。因丰乐河、杭埠河、小南河三水流贯其间而得名。', NULL, 117.240000, 31.510000, NULL, NULL, NULL, '/uploads/attractions/140.jpg', '[\"5A景区\", \"文化遗产\"]', 2036, 1, '2026-09-01 14:51:46', 287);
INSERT INTO `attraction` VALUES (141, '芜湖方特旅游区', 79, 3, '中国规模最大的高科技主题乐园之一，包含欢乐世界、梦幻王国、东方神画和水上乐园四个园区。', NULL, 118.460000, 31.360000, NULL, NULL, NULL, '/uploads/attractions/141.jpg', '[\"5A景区\", \"主题乐园\"]', 718, 1, '2026-09-01 14:51:46', 125);
INSERT INTO `attraction` VALUES (142, '六安万佛湖风景区', 75, 1, '以人工湖为主体的水利风景区，湖中有60多个岛屿。', NULL, 116.770000, 31.310000, NULL, NULL, NULL, '/uploads/attractions/142.jpg', '[\"5A景区\", \"自然风光\"]', 665, 1, '2026-09-01 14:51:46', 83);
INSERT INTO `attraction` VALUES (143, '马鞍山采石矶景区', 80, 1, '长江三大名矶之首，因李白多次登临留下千古名篇而闻名。翠螺山临江而立，峭壁千寻。', NULL, 118.460000, 31.660000, NULL, NULL, NULL, '/uploads/attractions/143.jpg', '[\"5A景区\", \"自然风光\"]', 972, 1, '2026-09-01 14:51:46', 136);
INSERT INTO `attraction` VALUES (144, '滁州琅琊山景区', 81, 1, '醉翁之意不在酒，欧阳修《醉翁亭记》诞生地。', NULL, 118.290000, 32.280000, NULL, NULL, NULL, '/uploads/attractions/144.jpg', '[\"5A景区\", \"自然风光\"]', 1366, 1, '2026-09-01 14:51:46', 203);
INSERT INTO `attraction` VALUES (145, '厦门鼓浪屿风景名胜区', 82, 2, '“海上花园”鼓浪屿面积仅1.91平方公里，却汇集了不同风格的建筑，被称为“万国建筑博览”。2017年列入世界文化遗产。', NULL, 118.070000, 24.440000, NULL, NULL, NULL, '/uploads/attractions/145.jpg', '[\"5A景区\", \"文化遗产\"]', 3563, 1, '2026-09-01 14:51:46', 482);
INSERT INTO `attraction` VALUES (146, '南平武夷山风景名胜区', 83, 1, '世界自然与文化双遗产，中国丹霞地貌的典型代表。武夷山是朱子理学的发源地，大红袍的原产地。', NULL, 117.960000, 27.660000, NULL, NULL, NULL, '/uploads/attractions/146.jpg', '[\"5A景区\", \"自然与文化双遗产\"]', 2707, 1, '2026-09-01 14:51:46', 345);
INSERT INTO `attraction` VALUES (147, '三明泰宁风景旅游区', 84, 1, '以丹霞地貌、峡谷湖泊和古城文化闻名，包含大金湖、寨下大峡谷等景观，山水和地质景观兼具。', NULL, 117.130000, 26.920000, NULL, NULL, NULL, '/uploads/attractions/147.jpg', '[\"5A景区\", \"自然风光\"]', 1114, 1, '2026-09-01 14:51:46', 142);
INSERT INTO `attraction` VALUES (148, '福建土楼（永定·南靖）旅游景区', 85, 2, '世界文化遗产，是中国传统民居建筑的奇葩。土楼以生土夯筑，兼具防御和居住功能，被誉为“东方古城堡”。', NULL, 117.080000, 24.630000, NULL, NULL, NULL, '/uploads/attractions/148.jpg', '[\"5A景区\", \"文化遗产\"]', 3846, 1, '2026-09-01 14:51:46', 516);
INSERT INTO `attraction` VALUES (149, '宁德白水洋-鸳鸯溪旅游区', 86, 1, '拥有世界唯一的“浅水广场”——平底基岩河床。鸳鸯溪是中国唯一的鸳鸯猕猴自然保护区。', NULL, 119.120000, 27.050000, NULL, NULL, NULL, '/uploads/attractions/149.jpg', '[\"5A景区\", \"自然风光\"]', 1274, 1, '2026-09-01 14:51:46', 166);
INSERT INTO `attraction` VALUES (150, '泉州清源山风景名胜区', 87, 1, '泉州十八景之一，以老君岩最负盛名。老君岩是中国现存最大的道教石雕造像。', NULL, 118.610000, 24.940000, NULL, NULL, NULL, '/uploads/attractions/150.jpg', '[\"5A景区\", \"自然风光\"]', 227, 1, '2026-09-01 14:51:46', 39);
INSERT INTO `attraction` VALUES (151, '宁德太姥山旅游区', 86, 1, '海上仙都，以花岗岩峰林岩洞著称。', NULL, 120.180000, 27.120000, NULL, NULL, NULL, '/uploads/attractions/151.jpg', '[\"5A景区\", \"自然风光\"]', 1012, 1, '2026-09-01 14:51:46', 157);
INSERT INTO `attraction` VALUES (152, '福州三坊七巷景区', 88, 2, '中国都市仅存的一块“里坊制度活化石”，自晋、唐形成起，便是贵族和士大夫的聚居地。走出了林则徐、严复等大量历史名人。', NULL, 119.300000, 26.080000, NULL, NULL, NULL, '/uploads/attractions/152.jpg', '[\"5A景区\", \"文化遗产\"]', 2111, 1, '2026-09-01 14:51:46', 303);
INSERT INTO `attraction` VALUES (153, '龙岩古田旅游区', 85, 2, '中国共产党建军史上的里程碑，1929年古田会议在此召开，确立了“思想建党、政治建军”的原则。', NULL, 116.880000, 25.300000, NULL, NULL, NULL, '/uploads/attractions/153.jpg', '[\"5A景区\", \"红色旅游\"]', 280, 1, '2026-09-01 14:51:46', 61);
INSERT INTO `attraction` VALUES (154, '莆田湄洲岛妈祖文化旅游区', 89, 2, '妈祖文化的发源地，全世界妈祖信众的朝圣中心。', NULL, 119.150000, 25.090000, NULL, NULL, NULL, '/uploads/attractions/154.jpg', '[\"5A景区\", \"文化遗产\"]', 2516, 1, '2026-09-01 14:51:46', 326);
INSERT INTO `attraction` VALUES (155, '厦门园林植物园景区', 82, 1, '万石植物园，汇集热带亚热带植物6000多种。', NULL, 118.110000, 24.450000, NULL, NULL, NULL, '/uploads/attractions/155.jpg', '[\"5A景区\", \"园林景观\"]', 765, 1, '2026-09-01 14:51:46', 117);
INSERT INTO `attraction` VALUES (156, '龙岩冠豸山景区', 85, 1, '以丹霞地貌和客家文化著称。', NULL, 116.790000, 25.710000, NULL, NULL, NULL, '/uploads/attractions/156.jpg', '[\"5A景区\", \"自然风光\"]', 1487, 1, '2026-09-01 14:51:46', 218);
INSERT INTO `attraction` VALUES (157, '九江庐山风景名胜区', 90, 1, '“不识庐山真面目，只缘身在此山中”。以雄、奇、险、秀闻名，素有“匡庐奇秀甲天下”之誉。', NULL, 115.970000, 29.520000, NULL, NULL, NULL, '/uploads/attractions/157.jpg', '[\"5A景区\", \"自然与文化双遗产\"]', 2247, 1, '2026-09-01 14:51:46', 299);
INSERT INTO `attraction` VALUES (158, '吉安井冈山风景旅游区', 91, 2, '中国革命的摇篮，创建了中国第一个农村革命根据地。以“革命摇篮”和“绿色宝库”闻名于世。', NULL, 114.150000, 26.620000, NULL, NULL, NULL, '/uploads/attractions/158.jpg', '[\"5A景区\", \"红色旅游\"]', 1037, 1, '2026-09-01 14:51:46', 162);
INSERT INTO `attraction` VALUES (159, '上饶三清山风景名胜区', 92, 1, '世界自然遗产，以“奇峰怪石、古树名花、流泉飞瀑、云海雾涛”四绝著称。是道教名山，因玉京、玉虚、玉华三峰宛如道教三清而得名。', NULL, 118.070000, 28.900000, NULL, NULL, NULL, '/uploads/attractions/159.jpg', '[\"5A景区\", \"自然风光\"]', 528, 1, '2026-09-01 14:51:46', 92);
INSERT INTO `attraction` VALUES (160, '鹰潭龙虎山风景名胜区', 93, 1, '中国道教发源地，天师道祖庭。以丹霞地貌和古越族崖墓群闻名，“丹霞绝美、道教祖庭、古越之谜”三大特色。', NULL, 116.990000, 28.080000, NULL, NULL, NULL, '/uploads/attractions/160.jpg', '[\"5A景区\", \"自然与文化双遗产\"]', 2190, 1, '2026-09-01 14:51:46', 308);
INSERT INTO `attraction` VALUES (161, '上饶婺源江湾景区', 92, 2, '“中国最美乡村”婺源的代表景区，以徽派古村落和油菜花闻名。保存了大量明清古建筑。', NULL, 118.050000, 29.370000, NULL, NULL, NULL, '/uploads/attractions/161.jpg', '[\"5A景区\", \"文化遗产\"]', 2708, 1, '2026-09-01 14:51:46', 352);
INSERT INTO `attraction` VALUES (162, '景德镇古窑民俗博览区', 94, 2, '“千年瓷都”景德镇的核心景区，展示古代制瓷工艺。有历代古窑，可观赏手工制瓷全过程。', NULL, 117.180000, 29.280000, NULL, NULL, NULL, '/uploads/attractions/162.jpg', '[\"5A景区\", \"文化遗产\"]', 2971, 1, '2026-09-01 14:51:46', 378);
INSERT INTO `attraction` VALUES (163, '赣州瑞金共和国摇篮景区', 95, 2, '中华苏维埃共和国临时中央政府诞生地，被称为“红色故都”。瑞金是举世闻名的二万五千里长征出发地。', NULL, 116.000000, 25.880000, NULL, NULL, NULL, '/uploads/attractions/163.jpg', '[\"5A景区\", \"红色旅游\"]', 627, 1, '2026-09-01 14:51:46', 109);
INSERT INTO `attraction` VALUES (164, '宜春明月山旅游区', 96, 1, '以“奇峰险壑、温泉飞瀑、珍稀动植物和禅宗文化”为主要特色。富硒温泉闻名遐迩。', NULL, 114.260000, 27.600000, NULL, NULL, NULL, '/uploads/attractions/164.jpg', '[\"5A景区\", \"自然风光\"]', 1354, 1, '2026-09-01 14:51:46', 185);
INSERT INTO `attraction` VALUES (165, '抚州大觉山景区', 97, 1, '以“深山藏古寺、峡谷飘玉带”闻名。大觉山漂流全长3.6公里，落差188米，被誉为“亚洲第一漂”。', NULL, 117.160000, 27.690000, NULL, NULL, NULL, '/uploads/attractions/165.jpg', '[\"5A景区\", \"自然风光\"]', 790, 1, '2026-09-01 14:51:46', 124);
INSERT INTO `attraction` VALUES (166, '上饶龟峰景区', 92, 1, '以丹霞地貌著称，无山不龟，无石不龟。', NULL, 117.420000, 28.320000, NULL, NULL, NULL, '/uploads/attractions/166.jpg', '[\"5A景区\", \"自然风光\"]', 989, 1, '2026-09-01 14:51:46', 163);
INSERT INTO `attraction` VALUES (167, '南昌滕王阁旅游区', 98, 2, '江南三大名楼之一，因王勃《滕王阁序》闻名，临赣江而立，是南昌历史文化和城市景观地标。', NULL, 115.880000, 28.680000, NULL, NULL, NULL, '/uploads/attractions/167.jpg', '[\"5A景区\", \"文化遗产\"]', 2732, 1, '2026-09-01 14:51:46', 342);
INSERT INTO `attraction` VALUES (168, '萍乡武功山景区', 99, 1, '以高山草甸著称，户外徒步和露营热门目的地。', NULL, 114.160000, 27.470000, NULL, NULL, NULL, '/uploads/attractions/168.jpg', '[\"5A景区\", \"自然风光\"]', 1075, 1, '2026-09-01 14:51:46', 141);
INSERT INTO `attraction` VALUES (169, '九江庐山西海景区', 90, 1, '柘林湖大坝拦蓄修河而成的人工湖。', NULL, 115.470000, 29.200000, NULL, NULL, NULL, '/uploads/attractions/169.jpg', '[\"5A景区\", \"自然风光\"]', 910, 1, '2026-09-01 14:51:46', 145);
INSERT INTO `attraction` VALUES (170, '赣州三百山景区', 95, 1, '东江源头，以原始森林和温泉著称。', NULL, 115.430000, 25.000000, NULL, NULL, NULL, '/uploads/attractions/170.jpg', '[\"5A景区\", \"自然风光\"]', 1123, 1, '2026-09-01 14:51:46', 154);
INSERT INTO `attraction` VALUES (171, '上饶篁岭景区', 92, 2, '以晒秋民俗闻名的古村落。', NULL, 118.120000, 29.320000, NULL, NULL, NULL, '/uploads/attractions/171.jpg', '[\"5A景区\", \"文化遗产\"]', 3248, 1, '2026-09-01 14:51:46', 423);
INSERT INTO `attraction` VALUES (172, '泰安泰山风景名胜区', 100, 1, '五岳之首，世界自然与文化双遗产。“会当凌绝顶，一览众山小”。泰山自古以来就是中国最著名的山岳之一。', NULL, 117.110000, 36.260000, NULL, NULL, NULL, '/uploads/attractions/172.jpg', '[\"5A景区\", \"自然与文化双遗产\"]', 1545, 1, '2026-09-01 14:51:46', 198);
INSERT INTO `attraction` VALUES (173, '烟台蓬莱阁-三仙山-八仙过海旅游区', 101, 2, '以蓬莱阁古建筑群和海滨神仙文化为核心，融合八仙传说、滨海景观和古港历史。', NULL, 120.780000, 37.830000, NULL, NULL, NULL, '/uploads/attractions/173.jpg', '[\"5A景区\", \"文化遗产\"]', 3980, 1, '2026-09-01 14:51:46', 508);
INSERT INTO `attraction` VALUES (174, '济宁曲阜明故城（三孔）旅游区', 102, 2, '孔庙、孔府、孔林合称“三孔”，是中国历代纪念孔子、推崇儒学的表征。以丰厚的文化积淀、悠久的历史著称。', NULL, 116.990000, 35.600000, NULL, NULL, NULL, '/uploads/attractions/174.jpg', '[\"5A景区\", \"文化遗产\"]', 3761, 1, '2026-09-01 14:51:46', 472);
INSERT INTO `attraction` VALUES (175, '青岛崂山景区', 103, 1, '“泰山虽云高，不如东海崂”。崂山是中国海岸线上的最高峰，有“海上名山第一”之称，道教名山。', NULL, 120.620000, 36.180000, NULL, NULL, NULL, '/uploads/attractions/175.jpg', '[\"5A景区\", \"自然风光\"]', 1387, 1, '2026-09-01 14:51:46', 189);
INSERT INTO `attraction` VALUES (176, '威海刘公岛景区', 104, 2, '北洋水师的诞生地和甲午战争的主战场。有“不沉的战舰”之称，是中国近代海军的摇篮和甲午战争纪念地。', NULL, 122.190000, 37.500000, NULL, NULL, NULL, '/uploads/attractions/176.jpg', '[\"5A景区\", \"文化遗产\"]', 2867, 1, '2026-09-01 14:51:46', 389);
INSERT INTO `attraction` VALUES (177, '烟台龙口南山景区', 101, 2, '以历史文化为底蕴，集宗教文化、历史文化、滨海文化于一体。南山大佛高38.66米，是世界上最大的锡青铜坐佛。', NULL, 120.480000, 37.570000, NULL, NULL, NULL, '/uploads/attractions/177.jpg', '[\"5A景区\", \"文化遗产\"]', 1556, 1, '2026-09-01 14:51:46', 224);
INSERT INTO `attraction` VALUES (178, '济南天下第一泉景区', 105, 1, '以趵突泉为核心，“泉城”济南的标志性景观。趵突泉位列济南七十二名泉之首，被誉为“天下第一泉”。', NULL, 117.020000, 36.660000, NULL, NULL, NULL, '/uploads/attractions/178.jpg', '[\"5A景区\", \"自然风光\"]', 766, 1, '2026-09-01 14:51:46', 109);
INSERT INTO `attraction` VALUES (179, '枣庄台儿庄古城景区', 106, 2, '“天下第一庄”，因台儿庄大战闻名中外。古城重建后保留了大战遗迹，是京杭大运河沿线最后一座“活着的古城”。', NULL, 117.740000, 34.560000, NULL, NULL, NULL, '/uploads/attractions/179.jpg', '[\"5A景区\", \"文化遗产\"]', 2678, 1, '2026-09-01 14:51:46', 353);
INSERT INTO `attraction` VALUES (180, '沂蒙山景区', 107, 1, '世界著名养生长寿圣地，以蒙山和沂山为主体。蒙山主峰龟蒙顶海拔1156米，为山东第二高峰。', NULL, 117.980000, 35.560000, NULL, NULL, NULL, '/uploads/attractions/180.jpg', '[\"5A景区\", \"自然风光\"]', 768, 1, '2026-09-01 14:51:46', 108);
INSERT INTO `attraction` VALUES (181, '潍坊青州古城景区', 108, 2, '古九州之一，有7000余年的发展史。城内保存了大量古建筑，有“海岱惟青州”之美誉。', NULL, 118.480000, 36.680000, NULL, NULL, NULL, '/uploads/attractions/181.jpg', '[\"5A景区\", \"文化遗产\"]', 2222, 1, '2026-09-01 14:51:46', 284);
INSERT INTO `attraction` VALUES (182, '威海华夏城景区', 104, 3, '以展示东方古典文化为主的大型文化景区。由矿坑生态修复而成，被誉为“矿坑上的华夏城”。', NULL, 122.120000, 37.420000, NULL, NULL, NULL, '/uploads/attractions/182.jpg', '[\"5A景区\", \"主题乐园\"]', 1343, 1, '2026-09-01 14:51:46', 201);
INSERT INTO `attraction` VALUES (183, '东营黄河口生态旅游区', 109, 1, '黄河入海口湿地，新生湿地和野生鸟类天堂。', NULL, 118.990000, 37.760000, NULL, NULL, NULL, '/uploads/attractions/183.jpg', '[\"5A景区\", \"自然风光\"]', 313, 1, '2026-09-01 14:51:46', 69);
INSERT INTO `attraction` VALUES (184, '临沂萤火虫水洞·地下大峡谷旅游区', 107, 1, '以萤火虫水洞和地下大峡谷闻名。', NULL, 118.450000, 35.720000, NULL, NULL, NULL, '/uploads/attractions/184.jpg', '[\"5A景区\", \"自然风光\"]', 1234, 1, '2026-09-01 14:51:46', 162);
INSERT INTO `attraction` VALUES (185, '济宁微山湖旅游区', 102, 1, '中国北方最大淡水湖，以铁道游击队的故事和万亩荷花著称。', NULL, 117.280000, 34.680000, NULL, NULL, NULL, '/uploads/attractions/185.jpg', '[\"5A景区\", \"自然风光\"]', 1133, 1, '2026-09-01 14:51:46', 170);
INSERT INTO `attraction` VALUES (186, '青岛奥帆海洋文化旅游区', 103, 1, '2008年北京奥运会帆船比赛场地，以奥帆中心为核心，结合海洋文化和青岛特色。', NULL, 120.390000, 36.060000, NULL, NULL, NULL, '/uploads/attractions/186.jpg', '[\"5A景区\", \"现代建筑\"]', 464, 1, '2026-09-01 14:51:46', 59);
INSERT INTO `attraction` VALUES (187, '淄博周村古商城景区', 110, 2, '中国活着的古商业建筑博物馆。', NULL, 117.840000, 36.800000, NULL, NULL, NULL, '/uploads/attractions/187.jpg', '[\"5A景区\", \"文化遗产\"]', 1578, 1, '2026-09-01 14:51:46', 235);
INSERT INTO `attraction` VALUES (188, '郑州嵩山少林景区', 111, 2, '以少林寺、塔林和嵩山山岳景观为核心，是禅宗文化、少林武术和中岳历史遗产的集中展示地。', NULL, 112.950000, 34.490000, NULL, NULL, NULL, '/uploads/attractions/188.jpg', '[\"5A景区\", \"文化遗产\"]', 2224, 1, '2026-09-01 14:51:46', 306);
INSERT INTO `attraction` VALUES (189, '洛阳龙门石窟', 112, 2, '世界文化遗产，中国四大石窟之一。始凿于北魏孝文帝年间，现存窟龛2345个，造像10万余尊，碑刻题记2800余品。', NULL, 112.480000, 34.560000, NULL, NULL, NULL, '/uploads/attractions/189.jpg', '[\"5A景区\", \"文化遗产\"]', 2387, 1, '2026-09-01 14:51:46', 323);
INSERT INTO `attraction` VALUES (190, '焦作云台山-神农山-青天河风景名胜区', 113, 1, '以云台山世界地质公园为主体，拥有亚洲最高落差瀑布——云台天瀑（落差314米）。红石峡丹崖碧水，堪称一绝。', NULL, 113.430000, 35.420000, NULL, NULL, NULL, '/uploads/attractions/190.jpg', '[\"5A景区\", \"自然风光\"]', 1321, 1, '2026-09-01 14:51:46', 204);
INSERT INTO `attraction` VALUES (191, '安阳殷墟景区', 114, 2, '中国商代晚期的都城遗址，是中国历史上第一个有文献可考、并为考古学和甲骨文所证实的都城。', NULL, 114.320000, 36.120000, NULL, NULL, NULL, '/uploads/attractions/191.jpg', '[\"5A景区\", \"文化遗产\"]', 3761, 1, '2026-09-01 14:51:46', 473);
INSERT INTO `attraction` VALUES (192, '洛阳白云山景区', 112, 1, '位于伏牛山腹地，海拔1500米以上的山峰37座。白云山有“中国最美的地方”之称。', NULL, 111.840000, 33.670000, NULL, NULL, NULL, '/uploads/attractions/192.jpg', '[\"5A景区\", \"自然风光\"]', 1113, 1, '2026-09-01 14:51:46', 157);
INSERT INTO `attraction` VALUES (193, '开封清明上河园', 115, 3, '以宋代张择端名画《清明上河图》为蓝本的大型宋代文化主题公园。再现了汴京的繁华盛景。', NULL, 114.340000, 34.810000, NULL, NULL, NULL, '/uploads/attractions/193.jpg', '[\"5A景区\", \"主题乐园\"]', 1402, 1, '2026-09-01 14:51:46', 215);
INSERT INTO `attraction` VALUES (194, '平顶山尧山-中原大佛景区', 116, 1, '尧山以温泉和原始森林著称，中原大佛高208米。', NULL, 112.270000, 33.720000, NULL, NULL, NULL, '/uploads/attractions/194.jpg', '[\"5A景区\", \"自然风光\"]', 871, 1, '2026-09-01 14:51:46', 134);
INSERT INTO `attraction` VALUES (195, '洛阳老君山-鸡冠洞旅游区', 112, 1, '道教名山，传为老子归隐修炼之地。', NULL, 111.570000, 33.780000, NULL, NULL, NULL, '/uploads/attractions/195.jpg', '[\"5A景区\", \"自然风光\"]', 1249, 1, '2026-09-01 14:51:46', 164);
INSERT INTO `attraction` VALUES (196, '洛阳龙潭大峡谷景区', 112, 1, '以红岩嶂谷群地质地貌著称。', NULL, 111.990000, 34.960000, NULL, NULL, NULL, '/uploads/attractions/196.jpg', '[\"5A景区\", \"自然风光\"]', 834, 1, '2026-09-01 14:51:46', 108);
INSERT INTO `attraction` VALUES (197, '南阳西峡恐龙遗迹园-老界岭旅游区', 117, 1, '串联恐龙蛋化石遗迹和伏牛山老界岭生态景观，兼具地质科普、森林避暑和山地观光。', NULL, 111.690000, 33.230000, NULL, NULL, NULL, '/uploads/attractions/197.jpg', '[\"5A景区\", \"自然风光\"]', 225, 1, '2026-09-01 14:51:46', 64);
INSERT INTO `attraction` VALUES (198, '驻马店嵖岈山旅游景区', 118, 1, '以花岗岩峰林和奇石景观著称，山体造型丰富，被称为中原盆景，也因影视取景增添了文化辨识度。', NULL, 113.740000, 33.120000, NULL, NULL, NULL, '/uploads/attractions/198.jpg', '[\"5A景区\", \"自然风光\"]', 1022, 1, '2026-09-01 14:51:46', 137);
INSERT INTO `attraction` VALUES (199, '安阳红旗渠-太行大峡谷旅游景区', 114, 2, '以人工天河红旗渠和太行峡谷景观为核心，展现艰苦奋斗精神、悬崖水利工程和北太行山水风貌。', NULL, 113.760000, 36.360000, NULL, NULL, NULL, '/uploads/attractions/199.jpg', '[\"5A景区\", \"红色旅游\"]', 337, 1, '2026-09-01 14:51:46', 58);
INSERT INTO `attraction` VALUES (200, '商丘芒砀山汉文化旅游景区', 119, 2, '以汉代梁国王陵墓群和刘邦斩蛇起义传说著称。', NULL, 116.520000, 34.170000, NULL, NULL, NULL, '/uploads/attractions/200.jpg', '[\"5A景区\", \"文化遗产\"]', 2648, 1, '2026-09-01 14:51:46', 344);
INSERT INTO `attraction` VALUES (201, '新乡八里沟景区', 120, 1, '太行山水之精华，以“北方水世界，太行山水魂”著称。八里沟瀑布落差180米，是太行山区落差最大的瀑布。', NULL, 113.570000, 35.610000, NULL, NULL, NULL, '/uploads/attractions/201.jpg', '[\"5A景区\", \"自然风光\"]', 1018, 1, '2026-09-01 14:51:46', 144);
INSERT INTO `attraction` VALUES (202, '信阳鸡公山景区', 121, 1, '中国四大避暑胜地之一，位于大别山北麓。鸡公山报晓峰形如雄鸡报晓，故名鸡公山。', NULL, 114.080000, 31.810000, NULL, NULL, NULL, '/uploads/attractions/202.jpg', '[\"5A景区\", \"自然风光\"]', 1280, 1, '2026-09-01 14:51:46', 164);
INSERT INTO `attraction` VALUES (203, '周口太昊伏羲陵文化旅游区', 122, 2, '三皇之首太昊伏羲氏的陵庙，天下第一陵。', NULL, 114.900000, 33.730000, NULL, NULL, NULL, '/uploads/attractions/203.jpg', '[\"5A景区\", \"文化遗产\"]', 2955, 1, '2026-09-01 14:51:46', 379);
INSERT INTO `attraction` VALUES (204, '新乡宝泉旅游区', 120, 1, '以碧水丹崖著称。', NULL, 113.480000, 35.450000, NULL, NULL, NULL, '/uploads/attractions/204.jpg', '[\"5A景区\", \"自然风光\"]', 545, 1, '2026-09-01 14:51:46', 105);
INSERT INTO `attraction` VALUES (205, '武汉黄鹤楼公园', 123, 2, '“故人西辞黄鹤楼，烟花三月下扬州”。江南三大名楼之首，始建于三国时期。', NULL, 114.310000, 30.540000, NULL, NULL, NULL, '/uploads/attractions/205.jpg', '[\"5A景区\", \"文化遗产\"]', 2834, 1, '2026-09-01 14:51:46', 391);
INSERT INTO `attraction` VALUES (206, '宜昌三峡大坝-屈原故里旅游区', 124, 1, '世界最大的水利枢纽工程，坝顶高程185米，坝长2309.5米。屈原故里展示了楚文化。', NULL, 111.040000, 30.830000, NULL, NULL, NULL, '/uploads/attractions/206.jpg', '[\"5A景区\", \"现代建筑\"]', 1287, 1, '2026-09-01 14:51:46', 191);
INSERT INTO `attraction` VALUES (207, '宜昌三峡人家风景区', 124, 1, '以三峡民俗文化和自然风光为主题。', NULL, 111.160000, 30.790000, NULL, NULL, NULL, '/uploads/attractions/207.jpg', '[\"5A景区\", \"自然风光\"]', 699, 1, '2026-09-01 14:51:46', 90);
INSERT INTO `attraction` VALUES (208, '十堰武当山风景名胜区', 125, 1, '中国道教圣地，太极拳的发源地。以“五岳之冠”闻名于世，古建筑群被列入世界文化遗产。', NULL, 111.060000, 32.460000, NULL, NULL, NULL, '/uploads/attractions/208.jpg', '[\"5A景区\", \"自然与文化双遗产\"]', 3805, 1, '2026-09-01 14:51:46', 478);
INSERT INTO `attraction` VALUES (209, '恩施神农溪纤夫文化旅游区', 126, 1, '以纤夫拉纤和峡谷风光著称。', NULL, 110.320000, 31.090000, NULL, NULL, NULL, '/uploads/attractions/209.jpg', '[\"5A景区\", \"自然风光\"]', 733, 1, '2026-09-01 14:51:46', 96);
INSERT INTO `attraction` VALUES (210, '神农架生态旅游区', 127, 1, '中国唯一以“林区”命名的行政区，以原始森林、金丝猴和“野人”之谜闻名。世界自然遗产地。', NULL, 110.250000, 31.470000, NULL, NULL, NULL, '/uploads/attractions/210.jpg', '[\"5A景区\", \"自然风光\"]', 1371, 1, '2026-09-01 14:51:46', 184);
INSERT INTO `attraction` VALUES (211, '武汉东湖生态旅游风景区', 123, 1, '中国大型城中湖景区，串联听涛、磨山、落雁等片区，以湖泊湿地、樱花观赏和楚文化景观闻名。', NULL, 114.410000, 30.550000, NULL, NULL, NULL, '/uploads/attractions/211.jpg', '[\"5A景区\", \"自然风光\"]', 556, 1, '2026-09-01 14:51:46', 80);
INSERT INTO `attraction` VALUES (212, '宜昌清江画廊景区', 124, 1, '“八百里清江美如画，三百里画廊在长阳”。清江是土家族的母亲河，沿途风光如画。', NULL, 111.140000, 30.470000, NULL, NULL, NULL, '/uploads/attractions/212.jpg', '[\"5A景区\", \"自然风光\"]', 1069, 1, '2026-09-01 14:51:46', 147);
INSERT INTO `attraction` VALUES (213, '武汉木兰文化生态旅游区', 123, 2, '以木兰文化为主题的综合性旅游区。', NULL, 114.350000, 31.080000, NULL, NULL, NULL, '/uploads/attractions/213.jpg', '[\"5A景区\", \"文化遗产\"]', 1522, 1, '2026-09-01 14:51:46', 227);
INSERT INTO `attraction` VALUES (214, '恩施大峡谷景区', 126, 1, '被誉为“东方科罗拉多”，全长108公里。以“雄、奇、秀、幽、险”著称，有“一炷香”等标志性景观。', NULL, 109.190000, 30.400000, NULL, NULL, NULL, '/uploads/attractions/214.jpg', '[\"5A景区\", \"自然风光\"]', 877, 1, '2026-09-01 14:51:46', 133);
INSERT INTO `attraction` VALUES (215, '咸宁三国赤壁古战场景区', 128, 2, '以赤壁之战历史文化为主题，依长江而建，包含摩崖石刻、古战场遗址和三国文化景观。', NULL, 113.630000, 29.880000, NULL, NULL, NULL, '/uploads/attractions/215.jpg', '[\"5A景区\", \"文化遗产\"]', 2198, 1, '2026-09-01 14:51:46', 281);
INSERT INTO `attraction` VALUES (216, '襄阳古隆中景区', 129, 2, '三顾茅庐和隆中对的发生地。', NULL, 112.040000, 32.010000, NULL, NULL, NULL, '/uploads/attractions/216.jpg', '[\"5A景区\", \"文化遗产\"]', 2421, 1, '2026-09-01 14:51:46', 306);
INSERT INTO `attraction` VALUES (217, '恩施腾龙洞景区', 126, 1, '世界特级溶洞之一。', NULL, 108.990000, 30.330000, NULL, NULL, NULL, '/uploads/attractions/217.jpg', '[\"5A景区\", \"自然风光\"]', 976, 1, '2026-09-01 14:51:46', 157);
INSERT INTO `attraction` VALUES (218, '宜昌三峡大瀑布景区', 124, 1, '三峡地区最大的瀑布。', NULL, 111.320000, 30.940000, NULL, NULL, NULL, '/uploads/attractions/218.jpg', '[\"5A景区\", \"自然风光\"]', 751, 1, '2026-09-01 14:51:46', 99);
INSERT INTO `attraction` VALUES (219, '荆门明显陵文化旅游景区', 130, 2, '明世宗嘉靖皇帝父母合葬陵寝，是明代帝陵制度的重要实物见证，陵区神道、宝城和山水格局保存较好。', NULL, 112.640000, 31.210000, NULL, NULL, NULL, '/uploads/attractions/219.jpg', '[\"5A景区\", \"文化遗产\"]', 1513, 1, '2026-09-01 14:51:46', 190);
INSERT INTO `attraction` VALUES (220, '黄冈麻城龟峰山景区', 131, 1, '以杜鹃花海闻名。', NULL, 115.230000, 31.090000, NULL, NULL, NULL, '/uploads/attractions/220.jpg', '[\"5A景区\", \"自然风光\"]', 626, 1, '2026-09-01 14:51:46', 107);
INSERT INTO `attraction` VALUES (221, '张家界武陵源-天门山旅游区', 132, 1, '世界自然遗产，以独特的石英砂岩峰林地貌闻名。“三千翠微峰，八百琉璃水”，《阿凡达》取景地。天门山有世界最长高山客运索道。', NULL, 110.440000, 29.400000, NULL, NULL, NULL, '/uploads/attractions/221.jpg', '[\"5A景区\", \"自然风光\"]', 679, 1, '2026-09-01 14:51:46', 108);
INSERT INTO `attraction` VALUES (222, '衡阳南岳衡山旅游区', 133, 1, '五岳之南岳，以“五岳独秀”、“中华寿岳”著称。祝融峰海拔1300.2米，为南岳最高峰。', NULL, 112.720000, 27.270000, NULL, NULL, NULL, '/uploads/attractions/222.jpg', '[\"5A景区\", \"自然与文化双遗产\"]', 3805, 1, '2026-09-01 14:51:46', 502);
INSERT INTO `attraction` VALUES (223, '湘潭韶山旅游区', 134, 2, '毛泽东同志的故乡，中国四大革命纪念地之一。毛泽东故居、滴水洞等景点每年吸引数百万游客。', NULL, 112.500000, 27.910000, NULL, NULL, NULL, '/uploads/attractions/223.jpg', '[\"5A景区\", \"红色旅游\"]', 1316, 1, '2026-09-01 14:51:46', 189);
INSERT INTO `attraction` VALUES (224, '岳阳岳阳楼-君山岛景区', 135, 2, '以岳阳楼、洞庭湖和君山岛为核心，因《岳阳楼记》闻名，兼具湖湘文化、名楼古建和湖岛风光。', NULL, 113.090000, 29.380000, NULL, NULL, NULL, '/uploads/attractions/224.jpg', '[\"5A景区\", \"文化遗产\"]', 2983, 1, '2026-09-01 14:51:46', 377);
INSERT INTO `attraction` VALUES (225, '长沙岳麓山-橘子洲旅游区', 136, 1, '岳麓山是南岳衡山72峰之尾峰，“停车坐爱枫林晚”之地。橘子洲是湘江中的冲积沙洲，毛泽东青年艺术雕塑矗立于此。', NULL, 112.960000, 28.200000, NULL, NULL, NULL, '/uploads/attractions/225.jpg', '[\"5A景区\", \"自然风光\"]', 444, 1, '2026-09-01 14:51:46', 82);
INSERT INTO `attraction` VALUES (226, '长沙花明楼景区', 136, 2, '刘少奇同志的故居所在地，全国重点文物保护单位。', NULL, 112.640000, 28.040000, NULL, NULL, NULL, '/uploads/attractions/226.jpg', '[\"5A景区\", \"红色旅游\"]', 673, 1, '2026-09-01 14:51:46', 85);
INSERT INTO `attraction` VALUES (227, '郴州东江湖旅游区', 137, 1, '“人间天上一湖水，万千景象在其中”。东江湖水质清澈，小东江晨雾如仙境，有“湘南洞庭”之称。', NULL, 113.260000, 25.930000, NULL, NULL, NULL, '/uploads/attractions/227.jpg', '[\"5A景区\", \"自然风光\"]', 535, 1, '2026-09-01 14:51:46', 70);
INSERT INTO `attraction` VALUES (228, '邵阳崀山景区', 138, 1, '中国丹霞地貌的代表，世界自然遗产。以“丹霞之魂，国之瑰宝”著称，辣椒峰、天一巷为标志性景观。', NULL, 110.790000, 26.320000, NULL, NULL, NULL, '/uploads/attractions/228.jpg', '[\"5A景区\", \"自然风光\"]', 454, 1, '2026-09-01 14:51:46', 69);
INSERT INTO `attraction` VALUES (229, '株洲炎帝陵景区', 139, 2, '中华民族始祖炎帝神农氏的陵寝。', NULL, 113.670000, 26.420000, NULL, NULL, NULL, '/uploads/attractions/229.jpg', '[\"5A景区\", \"文化遗产\"]', 2001, 1, '2026-09-01 14:51:46', 263);
INSERT INTO `attraction` VALUES (230, '常德桃花源旅游区', 140, 1, '陶渊明桃花源记原型地。', NULL, 111.440000, 28.780000, NULL, NULL, NULL, '/uploads/attractions/230.jpg', '[\"5A景区\", \"自然风光\"]', 468, 1, '2026-09-01 14:51:46', 85);
INSERT INTO `attraction` VALUES (231, '湘西矮寨·十八洞·德夯大峡谷景区', 141, 1, '矮寨大桥是世界跨峡谷最大的钢桁梁悬索桥。十八洞村是“精准扶贫”首倡地。', NULL, 109.580000, 28.340000, NULL, NULL, NULL, '/uploads/attractions/231.jpg', '[\"5A景区\", \"自然风光\"]', 779, 1, '2026-09-01 14:51:46', 112);
INSERT INTO `attraction` VALUES (232, '湘西凤凰古城旅游区', 141, 2, '中国最美小城，以苗族文化和吊脚楼建筑闻名。', NULL, 109.610000, 27.950000, NULL, NULL, NULL, '/uploads/attractions/232.jpg', '[\"5A景区\", \"文化遗产\"]', 2057, 1, '2026-09-01 14:51:46', 290);
INSERT INTO `attraction` VALUES (233, '广州长隆旅游度假区', 142, 3, '中国最受欢迎的旅游度假区之一，包含长隆欢乐世界、长隆野生动物世界、长隆水上乐园等。', NULL, 113.320000, 23.000000, NULL, NULL, NULL, '/uploads/attractions/233.jpg', '[\"5A景区\", \"主题乐园\"]', 991, 1, '2026-09-01 14:51:46', 126);
INSERT INTO `attraction` VALUES (234, '深圳华侨城旅游度假区', 143, 3, '包含世界之窗、锦绣中华、欢乐谷、东部华侨城等主题公园，是中国最具规模的文化旅游区之一。', NULL, 113.990000, 22.530000, NULL, NULL, NULL, '/uploads/attractions/234.jpg', '[\"5A景区\", \"主题乐园\"]', 1117, 1, '2026-09-01 14:51:46', 170);
INSERT INTO `attraction` VALUES (235, '广州白云山风景区', 142, 1, '“羊城第一秀”，由30多座山峰组成，主峰摩星岭海拔382米。是广州的“市肺”。', NULL, 113.300000, 23.180000, NULL, NULL, NULL, '/uploads/attractions/235.jpg', '[\"5A景区\", \"自然风光\"]', 1113, 1, '2026-09-01 14:51:46', 165);
INSERT INTO `attraction` VALUES (236, '梅州雁南飞茶田景区', 144, 1, '以茶文化为主题的生态旅游区，茶园面积达数千亩。群山环抱，茶田叠翠。', NULL, 116.370000, 24.380000, NULL, NULL, NULL, '/uploads/attractions/236.jpg', '[\"5A景区\", \"自然风光\"]', 717, 1, '2026-09-01 14:51:46', 127);
INSERT INTO `attraction` VALUES (237, '深圳观澜湖休闲旅游区', 143, 3, '世界最大的高尔夫球会。', NULL, 114.080000, 22.720000, NULL, NULL, NULL, '/uploads/attractions/237.jpg', '[\"5A景区\", \"主题乐园\"]', 1343, 1, '2026-09-01 14:51:46', 197);
INSERT INTO `attraction` VALUES (238, '清远连州地下河景区', 145, 1, '中国最长的地下河溶洞之一，暗河全长1500米。洞内钟乳石千姿百态，“地下银河”名不虚传。', NULL, 112.330000, 25.010000, NULL, NULL, NULL, '/uploads/attractions/238.jpg', '[\"5A景区\", \"自然风光\"]', 467, 1, '2026-09-01 14:51:46', 95);
INSERT INTO `attraction` VALUES (239, '韶关丹霞山景区', 146, 1, '世界自然遗产，丹霞地貌的命名地。以“色如渥丹，灿若明霞”的赤壁丹崖著称。', NULL, 113.730000, 25.030000, NULL, NULL, NULL, '/uploads/attractions/239.jpg', '[\"5A景区\", \"自然风光\"]', 704, 1, '2026-09-01 14:51:46', 100);
INSERT INTO `attraction` VALUES (240, '佛山西樵山景区', 147, 1, '广东四大名山之一，以火山地貌和观音文化闻名。南海观音像高61.9米，是世界上最高的观音坐像。', NULL, 112.980000, 22.910000, NULL, NULL, NULL, '/uploads/attractions/240.jpg', '[\"5A景区\", \"自然风光\"]', 619, 1, '2026-09-01 14:51:46', 109);
INSERT INTO `attraction` VALUES (241, '惠州罗浮山景区', 148, 1, '“岭南第一山”，道教十大洞天之第七洞天。葛洪在此炼丹著书，是中国道教名山。', NULL, 114.070000, 23.260000, NULL, NULL, NULL, '/uploads/attractions/241.jpg', '[\"5A景区\", \"自然风光\"]', 786, 1, '2026-09-01 14:51:46', 101);
INSERT INTO `attraction` VALUES (242, '佛山长鹿旅游休博园', 147, 3, '以岭南水乡文化为主题的旅游景区。', NULL, 113.290000, 22.880000, NULL, NULL, NULL, '/uploads/attractions/242.jpg', '[\"5A景区\", \"主题乐园\"]', 572, 1, '2026-09-01 14:51:46', 109);
INSERT INTO `attraction` VALUES (243, '阳江海陵岛大角湾海上丝路旅游区', 149, 1, '“南海一号”古沉船发现地，大角湾是中国最优质的海滨浴场之一。', NULL, 111.850000, 21.570000, NULL, NULL, NULL, '/uploads/attractions/243.jpg', '[\"5A景区\", \"自然风光\"]', 303, 1, '2026-09-01 14:51:46', 58);
INSERT INTO `attraction` VALUES (244, '中山孙中山故里旅游区', 150, 2, '孙中山先生的故乡，包含孙中山故居纪念馆、中山城等景点。', NULL, 113.530000, 22.450000, NULL, NULL, NULL, '/uploads/attractions/244.jpg', '[\"5A景区\", \"红色旅游\"]', 898, 1, '2026-09-01 14:51:46', 140);
INSERT INTO `attraction` VALUES (245, '惠州西湖风景名胜区', 148, 1, '苏东坡曾在此留下“日啖荔枝三百颗，不辞长作岭南人”的名句。以“五湖六桥八景”著称。', NULL, 114.390000, 23.090000, NULL, NULL, NULL, '/uploads/attractions/245.jpg', '[\"5A景区\", \"自然风光\"]', 785, 1, '2026-09-01 14:51:46', 135);
INSERT INTO `attraction` VALUES (246, '肇庆星湖风景名胜区', 151, 1, '由七星岩和鼎湖山两大景区组成。七星岩以峰林、溶洞、湖泊著称，鼎湖山是中国第一个国家级自然保护区。', NULL, 112.470000, 23.080000, NULL, NULL, NULL, '/uploads/attractions/246.jpg', '[\"5A景区\", \"自然风光\"]', 1028, 1, '2026-09-01 14:51:46', 150);
INSERT INTO `attraction` VALUES (247, '江门开平碉楼文化旅游区', 152, 2, '世界文化遗产，华侨文化的典型代表。', NULL, 112.570000, 22.350000, NULL, NULL, NULL, '/uploads/attractions/247.jpg', '[\"5A景区\", \"文化遗产\"]', 2782, 1, '2026-09-01 14:51:46', 387);
INSERT INTO `attraction` VALUES (248, '河源万绿湖风景区', 153, 1, '华南地区最大的人工湖。', NULL, 114.630000, 23.770000, NULL, NULL, NULL, '/uploads/attractions/248.jpg', '[\"5A景区\", \"自然风光\"]', 1288, 1, '2026-09-01 14:51:46', 172);
INSERT INTO `attraction` VALUES (249, '桂林漓江景区', 154, 1, '“桂林山水甲天下”，漓江风光是桂林山水的精华。从桂林至阳朔83公里水程，是世界上规模最大、风景最优美的岩溶山水游览区。', NULL, 110.430000, 25.150000, NULL, NULL, NULL, '/uploads/attractions/249.jpg', '[\"5A景区\", \"自然风光\"]', 554, 1, '2026-09-01 14:51:46', 85);
INSERT INTO `attraction` VALUES (250, '桂林独秀峰·靖江王城景区', 154, 2, '位于桂林城中，以明代靖江王府遗址和独秀峰为核心，融合桂林山水、科举文化和王城历史。', NULL, 110.300000, 25.280000, NULL, NULL, NULL, '/uploads/attractions/250.jpg', '[\"5A景区\", \"文化遗产\"]', 3741, 1, '2026-09-01 14:51:46', 473);
INSERT INTO `attraction` VALUES (251, '南宁青秀山风景旅游区', 155, 1, '“绿城”南宁的绿肺，有“山不高而秀，水不深而清”之称。以热带、亚热带植物景观为主。', NULL, 108.400000, 22.790000, NULL, NULL, NULL, '/uploads/attractions/251.jpg', '[\"5A景区\", \"自然风光\"]', 1306, 1, '2026-09-01 14:51:46', 182);
INSERT INTO `attraction` VALUES (252, '桂林两江四湖·象山景区', 154, 1, '象鼻山是桂林的城徽，因整座山形似一头驻足漓江边临流饮水的大象而得名。两江四湖构成了桂林市区的环城水系。', NULL, 110.300000, 25.270000, NULL, NULL, NULL, '/uploads/attractions/252.jpg', '[\"5A景区\", \"自然风光\"]', 772, 1, '2026-09-01 14:51:46', 134);
INSERT INTO `attraction` VALUES (253, '崇左德天跨国瀑布景区', 156, 1, '亚洲第一、世界第四大跨国瀑布。德天瀑布与越南板约瀑布相连，气势磅礴，蔚为壮观。', NULL, 106.730000, 22.850000, NULL, NULL, NULL, '/uploads/attractions/253.jpg', '[\"5A景区\", \"自然风光\"]', 1039, 1, '2026-09-01 14:51:46', 140);
INSERT INTO `attraction` VALUES (254, '百色起义纪念园', 157, 2, '1929年百色起义的发生地，包含百色起义纪念馆、红七军军部旧址等。', NULL, 106.640000, 23.900000, NULL, NULL, NULL, '/uploads/attractions/254.jpg', '[\"5A景区\", \"红色旅游\"]', 1382, 1, '2026-09-01 14:51:46', 193);
INSERT INTO `attraction` VALUES (255, '北海涠洲岛南湾鳄鱼山景区', 158, 1, '位于火山海岛涠洲岛，以火山口遗迹、海蚀地貌、南湾港湾和滨海风光为特色。', NULL, 109.100000, 21.010000, NULL, NULL, NULL, '/uploads/attractions/255.jpg', '[\"5A景区\", \"自然风光\"]', 993, 1, '2026-09-01 14:51:46', 154);
INSERT INTO `attraction` VALUES (256, '贺州黄姚古镇景区', 159, 2, '以喀斯特地貌和明清建筑群著称的古镇。', NULL, 111.210000, 24.240000, NULL, NULL, NULL, '/uploads/attractions/256.jpg', '[\"5A景区\", \"文化遗产\"]', 3860, 1, '2026-09-01 14:51:46', 491);
INSERT INTO `attraction` VALUES (257, '柳州程阳八寨景区', 160, 2, '侗族聚居地，以程阳风雨桥闻名。', NULL, 109.650000, 25.900000, NULL, NULL, NULL, '/uploads/attractions/257.jpg', '[\"5A景区\", \"文化遗产\"]', 1576, 1, '2026-09-01 14:51:46', 229);
INSERT INTO `attraction` VALUES (258, '崇左花山岩画景区', 156, 2, '世界文化遗产，战国至东汉时期骆越人留下的珍贵文化遗产。', NULL, 107.050000, 22.220000, NULL, NULL, NULL, '/uploads/attractions/258.jpg', '[\"5A景区\", \"文化遗产\"]', 2302, 1, '2026-09-01 14:51:46', 304);
INSERT INTO `attraction` VALUES (259, '三亚南山文化旅游区', 5, 2, '以佛教文化为主题，南山海上观音高108米，是世界上最高的海上观音像。', NULL, 109.210000, 18.300000, NULL, NULL, NULL, '/uploads/attractions/259.jpg', '[\"5A景区\", \"文化遗产\"]', 2782, 1, '2026-09-01 14:51:46', 374);
INSERT INTO `attraction` VALUES (260, '三亚南山大小洞天旅游区', 5, 1, '中国最南端的道家文化旅游胜地，以秀丽的海景、山景和石景号称琼崖第一山水名胜。', NULL, 109.160000, 18.300000, NULL, NULL, NULL, '/uploads/attractions/260.jpg', '[\"5A景区\", \"自然风光\"]', 621, 1, '2026-09-01 14:51:46', 118);
INSERT INTO `attraction` VALUES (261, '保亭呀诺达雨林文化旅游区', 161, 1, '中国唯一地处北纬18度的热带雨林，以热带雨林景观和黎苗族文化为特色。', NULL, 109.670000, 18.450000, NULL, NULL, NULL, '/uploads/attractions/261.jpg', '[\"5A景区\", \"自然风光\"]', 1223, 1, '2026-09-01 14:51:46', 155);
INSERT INTO `attraction` VALUES (262, '陵水分界洲岛旅游区', 162, 1, '海南岛南北气候的分界线，海水清澈度极高。是潜水和观赏珊瑚的绝佳去处。', NULL, 110.200000, 18.580000, NULL, NULL, NULL, '/uploads/attractions/262.jpg', '[\"5A景区\", \"自然风光\"]', 1456, 1, '2026-09-01 14:51:46', 192);
INSERT INTO `attraction` VALUES (263, '保亭槟榔谷黎苗文化旅游区', 161, 2, '以展示海南黎族和苗族文化为核心的景区。', NULL, 109.660000, 18.400000, NULL, NULL, NULL, '/uploads/attractions/263.jpg', '[\"5A景区\", \"文化遗产\"]', 3003, 1, '2026-09-01 14:51:46', 381);
INSERT INTO `attraction` VALUES (264, '三亚蜈支洲岛旅游区', 5, 1, '中国著名的潜水胜地，海水能见度6-27米。岛上植被丰富，被称为“中国的马尔代夫”。', NULL, 109.770000, 18.310000, NULL, NULL, NULL, '/uploads/attractions/264.jpg', '[\"5A景区\", \"自然风光\"]', 809, 1, '2026-09-01 14:51:46', 140);
INSERT INTO `attraction` VALUES (265, '三亚天涯海角游览区', 5, 1, '海南标志性景区，“天涯”、“海角”、“南天一柱”等巨石突兀，气势磅礴。', NULL, 109.350000, 18.290000, NULL, NULL, NULL, '/uploads/attractions/265.jpg', '[\"5A景区\", \"自然风光\"]', 780, 1, '2026-09-01 14:51:46', 115);
INSERT INTO `attraction` VALUES (266, '大足石刻景区', 163, 2, '世界文化遗产，以宝顶山、北山等石窟造像为代表，集中展现宋代石刻艺术和儒释道融合文化。', NULL, 105.790000, 29.750000, NULL, NULL, NULL, '/uploads/attractions/266.jpg', '[\"5A景区\", \"文化遗产\"]', 2668, 1, '2026-09-01 14:51:46', 342);
INSERT INTO `attraction` VALUES (267, '巫山小三峡-小小三峡', 164, 1, '依托大宁河峡谷景观，以龙门峡、巴雾峡、滴翠峡和小小三峡为核心，山峡幽深、水色清澈。', NULL, 109.900000, 31.230000, NULL, NULL, NULL, '/uploads/attractions/267.jpg', '[\"5A景区\", \"自然风光\"]', 1274, 1, '2026-09-01 14:51:46', 189);
INSERT INTO `attraction` VALUES (268, '武隆喀斯特旅游区', 165, 1, '世界自然遗产组成部分，以天生三桥、龙水峡地缝和仙女山等喀斯特地貌闻名，峡谷、天坑、草原景观丰富。', NULL, 107.780000, 29.370000, NULL, NULL, NULL, '/uploads/attractions/268.jpg', '[\"5A景区\", \"自然风光\"]', 1230, 1, '2026-09-01 14:51:46', 157);
INSERT INTO `attraction` VALUES (269, '酉阳桃花源景区', 166, 1, '以陶渊明《桃花源记》意境为主题，融合溶洞、峡谷、田园和土家民俗文化。', NULL, 108.750000, 28.860000, NULL, NULL, NULL, '/uploads/attractions/269.jpg', '[\"5A景区\", \"自然风光\"]', 827, 1, '2026-09-01 14:51:46', 110);
INSERT INTO `attraction` VALUES (270, '万盛黑山谷-龙鳞石海风景区', 167, 1, '集峡谷、森林、溪流和喀斯特石林于一体，黑山谷清幽深邃，龙鳞石海以石林纹理和地貌奇观见长。', NULL, 106.920000, 28.840000, NULL, NULL, NULL, '/uploads/attractions/270.jpg', '[\"5A景区\", \"自然风光\"]', 246, 1, '2026-09-01 14:51:46', 57);
INSERT INTO `attraction` VALUES (271, '南川金佛山景区', 168, 1, '世界自然遗产地之一，以喀斯特山地、原始森林、生物多样性和冬季雪景闻名。', NULL, 107.200000, 29.060000, NULL, NULL, NULL, '/uploads/attractions/271.jpg', '[\"5A景区\", \"自然风光\"]', 1151, 1, '2026-09-01 14:51:46', 172);
INSERT INTO `attraction` VALUES (272, '江津四面山景区', 169, 1, '以丹霞地貌、瀑布群和原始森林著称，望乡台瀑布、土地岩等景观展现山水峡谷特色。', NULL, 106.390000, 28.620000, NULL, NULL, NULL, '/uploads/attractions/272.jpg', '[\"5A景区\", \"自然风光\"]', 915, 1, '2026-09-01 14:51:46', 138);
INSERT INTO `attraction` VALUES (273, '云阳龙缸景区', 170, 1, '以深大天坑、绝壁峡谷和高空廊桥闻名，龙缸天坑形态险峻，是重庆山地峡谷景观代表。', NULL, 109.010000, 30.680000, NULL, NULL, NULL, '/uploads/attractions/273.jpg', '[\"5A景区\", \"自然风光\"]', 925, 1, '2026-09-01 14:51:46', 148);
INSERT INTO `attraction` VALUES (274, '彭水阿依河景区', 171, 1, '以苗族文化和峡谷漂流为特色。', NULL, 108.120000, 29.150000, NULL, NULL, NULL, '/uploads/attractions/274.jpg', '[\"5A景区\", \"自然风光\"]', 379, 1, '2026-09-01 14:51:46', 59);
INSERT INTO `attraction` VALUES (275, '黔江濯水景区', 172, 1, '以土家族和苗族文化为特色的古镇。', NULL, 108.760000, 29.310000, NULL, NULL, NULL, '/uploads/attractions/275.jpg', '[\"5A景区\", \"自然风光\"]', 222, 1, '2026-09-01 14:51:46', 67);
INSERT INTO `attraction` VALUES (276, '奉节白帝城·瞿塘峡景区', 173, 2, '朝辞白帝彩云间，三峡起点。', NULL, 109.570000, 31.050000, NULL, NULL, NULL, '/uploads/attractions/276.jpg', '[\"5A景区\", \"文化遗产\"]', 2835, 1, '2026-09-01 14:51:46', 356);
INSERT INTO `attraction` VALUES (277, '涪陵武陵山大裂谷景区', 174, 1, '以喀斯特地质奇观著称的峡谷。', NULL, 107.570000, 29.500000, NULL, NULL, NULL, '/uploads/attractions/277.jpg', '[\"5A景区\", \"自然风光\"]', 1071, 1, '2026-09-01 14:51:46', 144);
INSERT INTO `attraction` VALUES (278, '成都青城山-都江堰旅游景区', 3, 1, '青城山是中国道教发源地之一，以“青城天下幽”著称。都江堰是全世界迄今为止年代最久、唯一留存、仍在使用的以无坝引水为特征的宏大水利工程。', NULL, 103.610000, 31.000000, NULL, NULL, NULL, '/uploads/attractions/278.jpg', '[\"5A景区\", \"自然与文化双遗产\"]', 2170, 1, '2026-09-01 14:51:46', 278);
INSERT INTO `attraction` VALUES (279, '乐山峨眉山景区', 175, 1, '中国四大佛教名山之一，普贤菩萨的道场。以“峨眉天下秀”著称，金顶云海、日出、佛光为三绝。', NULL, 103.340000, 29.550000, NULL, NULL, NULL, '/uploads/attractions/279.jpg', '[\"5A景区\", \"自然与文化双遗产\"]', 3347, 1, '2026-09-01 14:51:46', 421);
INSERT INTO `attraction` VALUES (280, '阿坝九寨沟旅游景区', 176, 1, '世界自然遗产，以翠海、叠瀑、彩林、雪峰、蓝冰、藏情“六绝”著称。“九寨归来不看水”。', NULL, 103.920000, 33.270000, NULL, NULL, NULL, '/uploads/attractions/280.jpg', '[\"5A景区\", \"自然风光\"]', 590, 1, '2026-09-01 14:51:46', 107);
INSERT INTO `attraction` VALUES (281, '乐山乐山大佛景区', 175, 2, '世界文化与自然遗产重要组成，以依凌云山开凿的弥勒坐佛为核心，临岷江、青衣江、大渡河三江汇流处。', NULL, 103.770000, 29.540000, NULL, NULL, NULL, '/uploads/attractions/281.jpg', '[\"5A景区\", \"文化遗产\"]', 3725, 1, '2026-09-01 14:51:46', 503);
INSERT INTO `attraction` VALUES (282, '阿坝黄龙景区', 176, 1, '世界自然遗产，以彩池、雪山、峡谷、森林“四绝”著称。黄龙沟的钙华彩池世界罕见。', NULL, 103.830000, 32.740000, NULL, NULL, NULL, '/uploads/attractions/282.jpg', '[\"5A景区\", \"自然风光\"]', 839, 1, '2026-09-01 14:51:46', 114);
INSERT INTO `attraction` VALUES (283, '绵阳北川羌城旅游区', 177, 2, '“5·12”特大地震重建后形成的地震纪念地和羌族文化旅游区，包含地震遗址和羌族民俗文化。', NULL, 104.450000, 31.810000, NULL, NULL, NULL, '/uploads/attractions/283.jpg', '[\"5A景区\", \"文化遗产\"]', 2085, 1, '2026-09-01 14:51:46', 271);
INSERT INTO `attraction` VALUES (284, '阿坝汶川特别旅游区', 176, 2, '“5·12”汶川地震的核心区域，以地震遗址保护和重建展示为主要内容。', NULL, 103.380000, 30.890000, NULL, NULL, NULL, '/uploads/attractions/284.jpg', '[\"5A景区\", \"红色旅游\"]', 925, 1, '2026-09-01 14:51:46', 142);
INSERT INTO `attraction` VALUES (285, '南充阆中古城旅游景区', 178, 2, '中国保存较完整的古城之一，嘉陵江环绕，保留唐宋格局和明清街巷，兼具三国文化、科举文化和民俗风情。', NULL, 105.970000, 31.570000, NULL, NULL, NULL, '/uploads/attractions/285.jpg', '[\"5A景区\", \"文化遗产\"]', 2749, 1, '2026-09-01 14:51:46', 366);
INSERT INTO `attraction` VALUES (286, '广安邓小平故里旅游区', 179, 2, '邓小平同志的出生地和青少年时期生活的地方。包含邓小平故居、邓小平纪念馆等。', NULL, 106.640000, 30.520000, NULL, NULL, NULL, '/uploads/attractions/286.jpg', '[\"5A景区\", \"红色旅游\"]', 609, 1, '2026-09-01 14:51:46', 108);
INSERT INTO `attraction` VALUES (287, '广元剑门蜀道剑门关旅游景区', 180, 2, '一夫当关万夫莫开的剑门关。', NULL, 105.570000, 32.210000, NULL, NULL, NULL, '/uploads/attractions/287.jpg', '[\"5A景区\", \"文化遗产\"]', 3491, 1, '2026-09-01 14:51:46', 447);
INSERT INTO `attraction` VALUES (288, '南充朱德故里景区', 178, 2, '朱德元帅的出生地。', NULL, 106.600000, 31.460000, NULL, NULL, NULL, '/uploads/attractions/288.jpg', '[\"5A景区\", \"红色旅游\"]', 1371, 1, '2026-09-01 14:51:46', 211);
INSERT INTO `attraction` VALUES (289, '甘孜海螺沟景区', 181, 1, '以低海拔现代冰川著称，冰川舌伸入原始森林6公里。大冰瀑布高1080米、宽1100米，是世界最大的冰瀑布之一。', NULL, 102.010000, 29.580000, NULL, NULL, NULL, '/uploads/attractions/289.jpg', '[\"5A景区\", \"自然风光\"]', 930, 1, '2026-09-01 14:51:46', 120);
INSERT INTO `attraction` VALUES (290, '雅安碧峰峡旅游景区', 182, 1, '以峡谷瀑布、森林生态和大熊猫保护展示闻名，山谷幽深、植被丰茂，是雅安生态旅游代表。', NULL, 102.990000, 30.070000, NULL, NULL, NULL, '/uploads/attractions/290.jpg', '[\"5A景区\", \"自然风光\"]', 335, 1, '2026-09-01 14:51:46', 63);
INSERT INTO `attraction` VALUES (291, '巴中光雾山旅游景区', 183, 1, '亚洲最大的红叶观赏区。', NULL, 106.780000, 32.680000, NULL, NULL, NULL, '/uploads/attractions/291.jpg', '[\"5A景区\", \"自然风光\"]', 1286, 1, '2026-09-01 14:51:46', 176);
INSERT INTO `attraction` VALUES (292, '甘孜稻城亚丁旅游景区', 181, 1, '最后的香格里拉，以三座神山闻名。', NULL, 100.290000, 28.460000, NULL, NULL, NULL, '/uploads/attractions/292.jpg', '[\"5A景区\", \"自然风光\"]', 1324, 1, '2026-09-01 14:51:46', 179);
INSERT INTO `attraction` VALUES (293, '成都安仁古镇景区', 3, 2, '中国博物馆小镇，以刘氏庄园博物馆和建川博物馆聚落闻名。保存了大量民国时期建筑。', NULL, 103.620000, 30.510000, NULL, NULL, NULL, '/uploads/attractions/293.jpg', '[\"5A景区\", \"文化遗产\"]', 2710, 1, '2026-09-01 14:51:46', 358);
INSERT INTO `attraction` VALUES (294, '阿坝四姑娘山景区', 176, 1, '蜀山皇后，主峰幺妹峰海拔6250米。', NULL, 102.830000, 31.090000, NULL, NULL, NULL, '/uploads/attractions/294.jpg', '[\"5A景区\", \"自然风光\"]', 1265, 1, '2026-09-01 14:51:46', 176);
INSERT INTO `attraction` VALUES (295, '成都天台山景区', 3, 1, '以玩水著称的避暑胜地。', NULL, 103.130000, 30.280000, NULL, NULL, NULL, '/uploads/attractions/295.jpg', '[\"5A景区\", \"自然风光\"]', 852, 1, '2026-09-01 14:51:46', 137);
INSERT INTO `attraction` VALUES (296, '安顺黄果树风景名胜区', 184, 1, '以黄果树大瀑布为中心，瀑布高77.8米、宽101米，是中国最大的瀑布。周围分布着18个大小瀑布。', NULL, 105.670000, 25.990000, NULL, NULL, NULL, '/uploads/attractions/296.jpg', '[\"5A景区\", \"自然风光\"]', 268, 1, '2026-09-01 14:51:46', 54);
INSERT INTO `attraction` VALUES (297, '安顺龙宫风景名胜区', 184, 1, '以水旱溶洞、洞穴瀑布和喀斯特地貌为主要特色。龙宫中心的漩水塘是世界上最大的天然辐射性氡泉。', NULL, 105.890000, 26.110000, NULL, NULL, NULL, '/uploads/attractions/297.jpg', '[\"5A景区\", \"自然风光\"]', 1181, 1, '2026-09-01 14:51:46', 156);
INSERT INTO `attraction` VALUES (298, '毕节百里杜鹃景区', 185, 1, '世界上面积最大的原始杜鹃林带，总面积125.8平方公里。每年3-5月杜鹃花竞相开放，绵延百里。', NULL, 105.920000, 27.220000, NULL, NULL, NULL, '/uploads/attractions/298.jpg', '[\"5A景区\", \"自然风光\"]', 1003, 1, '2026-09-01 14:51:46', 148);
INSERT INTO `attraction` VALUES (299, '黔南荔波樟江景区', 186, 1, '世界自然遗产“中国南方喀斯特”的核心区域。以水上森林、鸳鸯湖、翠谷瀑布著称。', NULL, 107.760000, 25.280000, NULL, NULL, NULL, '/uploads/attractions/299.jpg', '[\"5A景区\", \"自然风光\"]', 1271, 1, '2026-09-01 14:51:46', 167);
INSERT INTO `attraction` VALUES (300, '贵阳青岩古镇景区', 187, 2, '贵州四大古镇之一，建于明洪武十年（1378年）。古镇依山就势，城墙用巨石筑于悬崖之上。', NULL, 106.690000, 26.330000, NULL, NULL, NULL, '/uploads/attractions/300.jpg', '[\"5A景区\", \"文化遗产\"]', 1578, 1, '2026-09-01 14:51:46', 211);
INSERT INTO `attraction` VALUES (301, '铜仁梵净山景区', 188, 1, '世界自然遗产，以佛教文化和原始生态著称。红云金顶海拔2336米，山峰一分为二，由天桥连接。', NULL, 108.720000, 27.880000, NULL, NULL, NULL, '/uploads/attractions/301.jpg', '[\"5A景区\", \"自然风光\"]', 547, 1, '2026-09-01 14:51:46', 72);
INSERT INTO `attraction` VALUES (302, '黔东南镇远古城景区', 189, 2, '中国历史文化名城，有2000多年历史。㵲阳河穿城而过，古城依山傍水，融多元文化于一体。', NULL, 108.420000, 27.050000, NULL, NULL, NULL, '/uploads/attractions/302.jpg', '[\"5A景区\", \"文化遗产\"]', 3258, 1, '2026-09-01 14:51:46', 424);
INSERT INTO `attraction` VALUES (303, '遵义赤水丹霞旅游区', 190, 1, '世界自然遗产“中国丹霞”的组成部分。赤水大瀑布高76米、宽80米，是长江流域第一大瀑布。', NULL, 105.950000, 28.400000, NULL, NULL, NULL, '/uploads/attractions/303.jpg', '[\"5A景区\", \"自然风光\"]', 1321, 1, '2026-09-01 14:51:46', 197);
INSERT INTO `attraction` VALUES (304, '毕节织金洞景区', 185, 1, '中国溶洞之王。', NULL, 105.880000, 26.770000, NULL, NULL, NULL, '/uploads/attractions/304.jpg', '[\"5A景区\", \"自然风光\"]', 867, 1, '2026-09-01 14:51:46', 137);
INSERT INTO `attraction` VALUES (305, '黔西南万峰林景区', 191, 1, '天下山峰何其多，唯有此处峰成林。', NULL, 104.920000, 25.010000, NULL, NULL, NULL, '/uploads/attractions/305.jpg', '[\"5A景区\", \"自然风光\"]', 1473, 1, '2026-09-01 14:51:46', 192);
INSERT INTO `attraction` VALUES (306, '昆明石林风景名胜区', 192, 1, '世界自然遗产，以喀斯特地貌（岩溶地貌）著称。石林以“雄、奇、险、秀、幽”著称，被誉为“天下第一奇观”。', NULL, 103.330000, 24.810000, NULL, NULL, NULL, '/uploads/attractions/306.jpg', '[\"5A景区\", \"自然风光\"]', 662, 1, '2026-09-01 14:51:46', 118);
INSERT INTO `attraction` VALUES (307, '丽江玉龙雪山景区', 193, 1, '北半球最南的大雪山，主峰扇子陡海拔5596米。雪山十三峰终年积雪，如一条矫健的玉龙。', NULL, 100.260000, 27.100000, NULL, NULL, NULL, '/uploads/attractions/307.jpg', '[\"5A景区\", \"自然风光\"]', 1291, 1, '2026-09-01 14:51:46', 194);
INSERT INTO `attraction` VALUES (308, '丽江古城景区', 193, 2, '世界文化遗产，始建于宋末元初。古城以四方街为中心，以红色角砾岩铺就街道，保存了浓郁的纳西族风情。', NULL, 100.240000, 26.870000, NULL, NULL, NULL, '/uploads/attractions/308.jpg', '[\"5A景区\", \"文化遗产\"]', 2558, 1, '2026-09-01 14:51:46', 336);
INSERT INTO `attraction` VALUES (309, '大理崇圣寺三塔文化旅游区', 194, 2, '大理国时期的皇家寺院，三塔鼎立是大理的标志性景观。主塔千寻塔高69.13米，建于唐代。', NULL, 100.140000, 25.700000, NULL, NULL, NULL, '/uploads/attractions/309.jpg', '[\"5A景区\", \"文化遗产\"]', 1515, 1, '2026-09-01 14:51:46', 213);
INSERT INTO `attraction` VALUES (310, '西双版纳热带植物园', 195, 1, '中国科学院植物园区之一，收集保存大量热带植物，集科学研究、物种保护和热带雨林观光于一体。', NULL, 101.270000, 21.920000, NULL, NULL, NULL, '/uploads/attractions/310.jpg', '[\"5A景区\", \"自然风光\"]', 369, 1, '2026-09-01 14:51:46', 76);
INSERT INTO `attraction` VALUES (311, '迪庆普达措国家公园', 196, 1, '中国大陆第一个国家公园，以碧塔海和属都湖为核心。集高原湖泊、草甸牧场、原始森林于一体。', NULL, 99.950000, 27.860000, NULL, NULL, NULL, '/uploads/attractions/311.jpg', '[\"5A景区\", \"自然风光\"]', 373, 1, '2026-09-01 14:51:46', 85);
INSERT INTO `attraction` VALUES (312, '昆明世博园景区', 192, 1, '1999年世界园艺博览会会址，集中展示各地园林园艺、民族建筑和植物景观，是昆明城市园林名片。', NULL, 102.760000, 25.080000, NULL, NULL, NULL, '/uploads/attractions/312.jpg', '[\"5A景区\", \"园林景观\"]', 559, 1, '2026-09-01 14:51:46', 90);
INSERT INTO `attraction` VALUES (313, '保山火山热海旅游区', 197, 1, '以腾冲火山群和热海地热景观为核心，可观赏火山锥、温泉喷气、热泉沸潭等地质奇观。', NULL, 98.440000, 24.950000, NULL, NULL, NULL, '/uploads/attractions/313.jpg', '[\"5A景区\", \"自然风光\"]', 1475, 1, '2026-09-01 14:51:46', 212);
INSERT INTO `attraction` VALUES (314, '文山普者黑景区', 198, 1, '以“水上田园、彝家水乡、荷花世界、岩溶湿地”著称。《爸爸去哪儿》和《三生三世十里桃花》取景地。', NULL, 104.130000, 24.110000, NULL, NULL, NULL, '/uploads/attractions/314.jpg', '[\"5A景区\", \"自然风光\"]', 298, 1, '2026-09-01 14:51:46', 75);
INSERT INTO `attraction` VALUES (315, '腾冲和顺古镇景区', 197, 2, '中国十大魅力名镇，中原文化和南亚文化交融。', NULL, 98.460000, 25.010000, NULL, NULL, NULL, '/uploads/attractions/315.jpg', '[\"5A景区\", \"文化遗产\"]', 3404, 1, '2026-09-01 14:51:46', 452);
INSERT INTO `attraction` VALUES (316, '拉萨布达拉宫景区', 199, 2, '世界文化遗产，坐落于拉萨市中心的红山之上。始建于公元7世纪，是世界上海拔最高的宫堡式建筑群。', NULL, 91.120000, 29.650000, NULL, NULL, NULL, '/uploads/attractions/316.jpg', '[\"5A景区\", \"文化遗产\"]', 3474, 1, '2026-09-01 14:51:46', 454);
INSERT INTO `attraction` VALUES (317, '拉萨大昭寺景区', 199, 2, '藏传佛教重要寺院，位于拉萨老城中心，供奉释迦牟尼佛像，八廓街环绕其外，是西藏宗教和民俗核心地标。', NULL, 91.130000, 29.650000, NULL, NULL, NULL, '/uploads/attractions/317.jpg', '[\"5A景区\", \"文化遗产\"]', 3158, 1, '2026-09-01 14:51:46', 415);
INSERT INTO `attraction` VALUES (318, '林芝巴松措景区', 200, 1, '藏传佛教红教的圣湖，湖面海拔3480米。湖水碧绿如玉，四周雪山环绕。', NULL, 93.970000, 30.010000, NULL, NULL, NULL, '/uploads/attractions/318.jpg', '[\"5A景区\", \"自然风光\"]', 768, 1, '2026-09-01 14:51:46', 98);
INSERT INTO `attraction` VALUES (319, '日喀则扎什伦布寺景区', 201, 2, '历代班禅驻锡之地，藏传佛教格鲁派六大寺院之一。', NULL, 88.870000, 29.270000, NULL, NULL, NULL, '/uploads/attractions/319.jpg', '[\"5A景区\", \"文化遗产\"]', 3868, 1, '2026-09-01 14:51:46', 511);
INSERT INTO `attraction` VALUES (320, '林芝雅鲁藏布大峡谷景区', 200, 1, '世界第一大峡谷，全长504.6公里，最深处6009米。以南迦巴瓦峰和雅鲁藏布江大拐弯最为壮观。', NULL, 94.940000, 29.610000, NULL, NULL, NULL, '/uploads/attractions/320.jpg', '[\"5A景区\", \"自然风光\"]', 1444, 1, '2026-09-01 14:51:46', 194);
INSERT INTO `attraction` VALUES (321, '西安秦始皇帝陵博物院景区', 2, 2, '以秦始皇兵马俑坑和陵园遗址为核心，展示秦代军阵、陶俑艺术和帝陵制度，是世界知名考古遗址博物馆。', NULL, 109.280000, 34.390000, NULL, NULL, NULL, '/uploads/attractions/321.jpg', '[\"5A景区\", \"文化遗产\"]', 3369, 1, '2026-09-01 14:51:46', 445);
INSERT INTO `attraction` VALUES (322, '西安华清宫景区', 2, 2, '依骊山而建，以温泉汤池、唐代宫苑遗址和西安事变旧址闻名，融合盛唐文化与近现代历史。', NULL, 109.220000, 34.360000, NULL, NULL, NULL, '/uploads/attractions/322.jpg', '[\"5A景区\", \"文化遗产\"]', 3741, 1, '2026-09-01 14:51:46', 507);
INSERT INTO `attraction` VALUES (323, '延安黄帝陵景区', 202, 2, '中华民族始祖轩辕黄帝的陵寝，被称为“天下第一陵”。是中华儿女祭拜祖先的重要场所。', NULL, 109.270000, 35.590000, NULL, NULL, NULL, '/uploads/attractions/323.jpg', '[\"5A景区\", \"文化遗产\"]', 2098, 1, '2026-09-01 14:51:46', 265);
INSERT INTO `attraction` VALUES (324, '西安大雁塔-大唐芙蓉园景区', 2, 2, '大雁塔是唐代高僧玄奘为保存经卷而建，是中国楼阁式砖塔的典型代表。大唐芙蓉园展示了盛唐文化。', NULL, 108.970000, 34.210000, NULL, NULL, NULL, '/uploads/attractions/324.jpg', '[\"5A景区\", \"文化遗产\"]', 2769, 1, '2026-09-01 14:51:46', 365);
INSERT INTO `attraction` VALUES (325, '渭南华山风景名胜区', 203, 1, '五岳之西岳，以“奇险天下第一山”著称。长空栈道、鹞子翻身等著名险道令人心惊。', NULL, 110.070000, 34.490000, NULL, NULL, NULL, '/uploads/attractions/325.jpg', '[\"5A景区\", \"自然风光\"]', 819, 1, '2026-09-01 14:51:46', 109);
INSERT INTO `attraction` VALUES (326, '宝鸡法门寺佛文化景区', 204, 2, '因安置释迦牟尼佛指骨舍利而成为佛教圣地。法门寺地宫出土了大量唐代珍贵文物。', NULL, 107.900000, 34.440000, NULL, NULL, NULL, '/uploads/attractions/326.jpg', '[\"5A景区\", \"文化遗产\"]', 3551, 1, '2026-09-01 14:51:46', 460);
INSERT INTO `attraction` VALUES (327, '商洛金丝峡景区', 205, 1, '秦岭峡谷地貌的典型代表，以窄、幽、秀、奇著称。峡谷全长10.5公里，集峰、石、洞、林、泉于一体。', NULL, 110.570000, 33.360000, NULL, NULL, NULL, '/uploads/attractions/327.jpg', '[\"5A景区\", \"自然风光\"]', 862, 1, '2026-09-01 14:51:46', 126);
INSERT INTO `attraction` VALUES (328, '宝鸡太白山旅游景区', 204, 1, '秦岭最高峰，海拔3771米。', NULL, 107.880000, 34.050000, NULL, NULL, NULL, '/uploads/attractions/328.jpg', '[\"5A景区\", \"自然风光\"]', 356, 1, '2026-09-01 14:51:46', 48);
INSERT INTO `attraction` VALUES (329, '西安城墙·碑林历史文化景区', 2, 2, '以明代西安城墙和碑林博物馆为核心，展示古都城防体系、碑刻书法和历史街区风貌。', NULL, 108.950000, 34.260000, NULL, NULL, NULL, '/uploads/attractions/329.jpg', '[\"5A景区\", \"文化遗产\"]', 2950, 1, '2026-09-01 14:51:46', 374);
INSERT INTO `attraction` VALUES (330, '延安革命纪念地景区', 202, 2, '中国革命的圣地，包含枣园、杨家岭、王家坪等革命旧址。延安精神的发源地。', NULL, 109.480000, 36.610000, NULL, NULL, NULL, '/uploads/attractions/330.jpg', '[\"5A景区\", \"红色旅游\"]', 292, 1, '2026-09-01 14:51:46', 51);
INSERT INTO `attraction` VALUES (331, '西安大明宫旅游景区', 2, 2, '唐代的政治中心和国家象征。', NULL, 108.960000, 34.290000, NULL, NULL, NULL, '/uploads/attractions/331.jpg', '[\"5A景区\", \"文化遗产\"]', 2596, 1, '2026-09-01 14:51:46', 343);
INSERT INTO `attraction` VALUES (332, '延安延川黄河乾坤湾景区', 202, 1, '天下黄河第一湾。', NULL, 110.400000, 36.710000, NULL, NULL, NULL, '/uploads/attractions/332.jpg', '[\"5A景区\", \"自然风光\"]', 1493, 1, '2026-09-01 14:51:46', 194);
INSERT INTO `attraction` VALUES (333, '咸阳乾陵景区', 206, 2, '唐高宗与武则天的合葬陵。', NULL, 108.220000, 34.570000, NULL, NULL, NULL, '/uploads/attractions/333.jpg', '[\"5A景区\", \"文化遗产\"]', 2631, 1, '2026-09-01 14:51:46', 351);
INSERT INTO `attraction` VALUES (334, '嘉峪关文物景区', 207, 2, '明长城西端重要关城，以嘉峪关关城、悬壁长城和长城第一墩等为主体，展现丝路雄关和边塞文化。', NULL, 98.230000, 39.800000, NULL, NULL, NULL, '/uploads/attractions/334.jpg', '[\"5A景区\", \"文化遗产\"]', 3867, 1, '2026-09-01 14:51:46', 493);
INSERT INTO `attraction` VALUES (335, '平凉崆峒山风景名胜区', 208, 1, '道教名山，黄帝问道于广成子之地。有“西来第一山”之誉，以奇险灵秀著称。', NULL, 106.530000, 35.550000, NULL, NULL, NULL, '/uploads/attractions/335.jpg', '[\"5A景区\", \"自然风光\"]', 1191, 1, '2026-09-01 14:51:46', 172);
INSERT INTO `attraction` VALUES (336, '天水麦积山景区', 209, 2, '中国四大石窟之一，石窟开凿于悬崖峭壁之上，以泥塑造像、栈道和秦岭山水景观闻名。', NULL, 106.000000, 34.370000, NULL, NULL, NULL, '/uploads/attractions/336.jpg', '[\"5A景区\", \"文化遗产\"]', 2444, 1, '2026-09-01 14:51:46', 309);
INSERT INTO `attraction` VALUES (337, '敦煌鸣沙山月牙泉景区', 210, 1, '沙泉共处，妙造天成。鸣沙山以沙动成响得名，月牙泉千年不涸，被称为“沙漠第一泉”。', NULL, 94.680000, 40.090000, NULL, NULL, NULL, '/uploads/attractions/337.jpg', '[\"5A景区\", \"自然风光\"]', 1275, 1, '2026-09-01 14:51:46', 187);
INSERT INTO `attraction` VALUES (338, '张掖七彩丹霞景区', 211, 1, '中国最美的丹霞地貌之一，以色彩斑斓著称。红色、黄色、白色、绿蓝色等色调顺山势起伏。', NULL, 100.060000, 38.970000, NULL, NULL, NULL, '/uploads/attractions/338.jpg', '[\"5A景区\", \"自然风光\"]', 1305, 1, '2026-09-01 14:51:46', 172);
INSERT INTO `attraction` VALUES (339, '临夏炳灵寺世界文化遗产旅游区', 212, 2, '始建于西秦建弘元年（420年），以石窟艺术著称。石窟开凿在黄河北岸大寺沟的红色砂岩上。', NULL, 103.300000, 35.890000, NULL, NULL, NULL, '/uploads/attractions/339.jpg', '[\"5A景区\", \"文化遗产\"]', 1620, 1, '2026-09-01 14:51:46', 242);
INSERT INTO `attraction` VALUES (340, '陇南官鹅沟景区', 213, 1, '高山湖泊、峡谷瀑布，小九寨之称。', NULL, 104.380000, 33.940000, NULL, NULL, NULL, '/uploads/attractions/340.jpg', '[\"5A景区\", \"自然风光\"]', 1198, 1, '2026-09-01 14:51:46', 164);
INSERT INTO `attraction` VALUES (341, '甘南冶力关旅游区', 214, 1, '以丹霞地貌和藏族风情著称。', NULL, 103.620000, 35.010000, NULL, NULL, NULL, '/uploads/attractions/341.jpg', '[\"5A景区\", \"自然风光\"]', 577, 1, '2026-09-01 14:51:46', 101);
INSERT INTO `attraction` VALUES (342, '青海湖景区', 215, 1, '中国最大的内陆湖泊和咸水湖，湖面海拔3196米。环湖千亩油菜花是青海湖最壮观的景观。', NULL, 100.230000, 36.870000, NULL, NULL, NULL, '/uploads/attractions/342.jpg', '[\"5A景区\", \"自然风光\"]', 390, 1, '2026-09-01 14:51:46', 74);
INSERT INTO `attraction` VALUES (343, '西宁塔尔寺景区', 216, 2, '藏传佛教格鲁派六大寺院之一，宗喀巴大师的诞生地。以酥油花、壁画和堆绣“三绝”闻名。', NULL, 101.570000, 36.490000, NULL, NULL, NULL, '/uploads/attractions/343.jpg', '[\"5A景区\", \"文化遗产\"]', 1767, 1, '2026-09-01 14:51:46', 258);
INSERT INTO `attraction` VALUES (344, '海东互助土族故土园景区', 217, 2, '以土族民俗文化为核心，展示土族独特的服饰、饮食、婚俗等文化。彩虹之乡，土族家园。', NULL, 101.940000, 36.840000, NULL, NULL, NULL, '/uploads/attractions/344.jpg', '[\"5A景区\", \"文化遗产\"]', 2477, 1, '2026-09-01 14:51:46', 339);
INSERT INTO `attraction` VALUES (345, '石嘴山沙湖旅游景区', 218, 1, '融江南水乡与大漠风光于一体，沙水相依的独特景观。湖面面积45平方公里，沙漠面积22.52平方公里。', NULL, 106.360000, 38.800000, NULL, NULL, NULL, '/uploads/attractions/345.jpg', '[\"5A景区\", \"自然风光\"]', 1319, 1, '2026-09-01 14:51:46', 203);
INSERT INTO `attraction` VALUES (346, '中卫沙坡头旅游景区', 219, 1, '“大漠孤烟直，长河落日圆”的所在地。集大漠、黄河、高山、绿洲于一体，被誉为“世界垄断性旅游资源”。', NULL, 104.990000, 37.530000, NULL, NULL, NULL, '/uploads/attractions/346.jpg', '[\"5A景区\", \"自然风光\"]', 1325, 1, '2026-09-01 14:51:46', 189);
INSERT INTO `attraction` VALUES (347, '银川镇北堡西部影城', 220, 3, '由古堡遗址改造而成的影视拍摄基地，曾拍摄多部经典影视作品，展现西北荒漠、古堡和电影文化。', NULL, 106.070000, 38.620000, NULL, NULL, NULL, '/uploads/attractions/347.jpg', '[\"5A景区\", \"主题乐园\"]', 1168, 1, '2026-09-01 14:51:46', 186);
INSERT INTO `attraction` VALUES (348, '银川水洞沟旅游区', 220, 2, '中国史前考古的发祥地，发现了距今4万年的旧石器时代遗址。被誉为“中国史前考古的摇篮”。', NULL, 106.520000, 38.290000, NULL, NULL, NULL, '/uploads/attractions/348.jpg', '[\"5A景区\", \"文化遗产\"]', 3083, 1, '2026-09-01 14:51:46', 395);
INSERT INTO `attraction` VALUES (349, '吴忠青铜峡黄河大峡谷旅游区', 221, 1, '位于黄河上游峡谷地带，以峡谷河道、青铜峡水利枢纽、一百零八塔和黄河文化景观为特色。', NULL, 105.990000, 37.880000, NULL, NULL, NULL, '/uploads/attractions/349.jpg', '[\"5A景区\", \"自然风光\"]', 368, 1, '2026-09-01 14:51:46', 55);
INSERT INTO `attraction` VALUES (350, '昌吉天山天池风景名胜区', 222, 1, '位于博格达峰北麓的高山湖泊，雪峰、森林和湖水相映，是新疆天山自然景观代表。', NULL, 88.070000, 44.100000, NULL, NULL, NULL, '/uploads/attractions/350.jpg', '[\"5A景区\", \"自然风光\"]', 736, 1, '2026-09-01 14:51:46', 110);
INSERT INTO `attraction` VALUES (351, '吐鲁番葡萄沟景区', 223, 1, '吐鲁番绿洲景区，以葡萄种植、晾房景观和维吾尔族民俗风情闻名，展现干旱盆地中的田园绿洲。', NULL, 89.240000, 43.000000, NULL, NULL, NULL, '/uploads/attractions/351.jpg', '[\"5A景区\", \"自然风光\"]', 1076, 1, '2026-09-01 14:51:46', 154);
INSERT INTO `attraction` VALUES (352, '阿勒泰喀纳斯景区', 224, 1, '“人间仙境”喀纳斯湖，湖水来自冰川融水，随季节和天气变化呈现不同颜色。湖怪传说增添了神秘色彩。', NULL, 87.000000, 48.610000, NULL, NULL, NULL, '/uploads/attractions/352.jpg', '[\"5A景区\", \"自然风光\"]', 372, 1, '2026-09-01 14:51:46', 53);
INSERT INTO `attraction` VALUES (353, '伊犁那拉提旅游风景区', 225, 1, '伊犁河谷草原景区，以空中草原、河谷森林和哈萨克民俗风情著称，夏季草场花海辽阔。', NULL, 84.020000, 43.240000, NULL, NULL, NULL, '/uploads/attractions/353.jpg', '[\"5A景区\", \"自然风光\"]', 1032, 1, '2026-09-01 14:51:46', 144);
INSERT INTO `attraction` VALUES (354, '阿勒泰可可托海景区', 224, 1, '以峡谷河流、山石林地、矿产资源闻名。三号矿坑曾为国偿还了巨额外债。额尔齐斯大峡谷壮美无比。', NULL, 89.880000, 47.220000, NULL, NULL, NULL, '/uploads/attractions/354.jpg', '[\"5A景区\", \"自然风光\"]', 1244, 1, '2026-09-01 14:51:46', 170);
INSERT INTO `attraction` VALUES (355, '乌鲁木齐天山大峡谷景区', 226, 1, '位于乌鲁木齐南山，以雪山、森林、峡谷、草甸和湖泊景观组合闻名，是近郊山地生态旅游目的地。', NULL, 87.360000, 43.270000, NULL, NULL, NULL, '/uploads/attractions/355.jpg', '[\"5A景区\", \"自然风光\"]', 324, 1, '2026-09-01 14:51:46', 66);
INSERT INTO `attraction` VALUES (356, '巴音郭楞博斯腾湖景区', 227, 1, '中国最大的内陆淡水湖，水域面积1228平方公里。湖面烟波浩渺，有“西塞明珠”之称。', NULL, 86.540000, 41.820000, NULL, NULL, NULL, '/uploads/attractions/356.jpg', '[\"5A景区\", \"自然风光\"]', 289, 1, '2026-09-01 14:51:46', 40);
INSERT INTO `attraction` VALUES (357, '喀什噶尔老城景区', 228, 2, '中国唯一以伊斯兰文化为特色的迷宫式城市街区。2000多年历史，是古丝绸之路的重要驿站。', NULL, 75.990000, 39.470000, NULL, NULL, NULL, '/uploads/attractions/357.jpg', '[\"5A景区\", \"文化遗产\"]', 3988, 1, '2026-09-01 14:51:46', 523);
INSERT INTO `attraction` VALUES (358, '伊犁喀拉峻景区', 225, 1, '世界自然遗产地组成部分，以立体草原、雪岭云杉、峡谷和哈萨克牧歌风情著称。', NULL, 82.090000, 43.070000, NULL, NULL, NULL, '/uploads/attractions/358.jpg', '[\"5A景区\", \"自然风光\"]', 274, 1, '2026-09-01 14:51:46', 65);
INSERT INTO `attraction` VALUES (359, '克拉玛依世界魔鬼城景区', 229, 1, '以雅丹地貌著称，风蚀形成奇特地貌。', NULL, 85.730000, 46.140000, NULL, NULL, NULL, '/uploads/attractions/359.jpg', '[\"5A景区\", \"自然风光\"]', 303, 1, '2026-09-01 14:51:46', 76);
INSERT INTO `attraction` VALUES (360, '博尔塔拉赛里木湖风景名胜区', 230, 1, '新疆海拔较高、面积较大的高山湖泊，湖水湛蓝，四周雪山草原环绕，被称为大西洋最后一滴眼泪。', NULL, 80.990000, 44.620000, NULL, NULL, NULL, '/uploads/attractions/360.jpg', '[\"5A景区\", \"自然风光\"]', 492, 1, '2026-09-01 14:51:46', 80);
INSERT INTO `attraction` VALUES (361, '喀什帕米尔旅游区', 228, 1, '世界屋脊帕米尔高原，中巴边境风光。', NULL, 75.220000, 37.780000, NULL, NULL, NULL, '/uploads/attractions/361.jpg', '[\"5A景区\", \"自然风光\"]', 1352, 1, '2026-09-01 14:51:46', 190);
INSERT INTO `attraction` VALUES (362, '伊犁特克斯八卦城景区', 225, 2, '世界唯一保存完整的八卦城。', NULL, 81.840000, 43.210000, NULL, NULL, NULL, '/uploads/attractions/362.jpg', '[\"5A景区\", \"文化遗产\"]', 1685, 1, '2026-09-01 14:51:46', 219);
INSERT INTO `attraction` VALUES (363, '阿勒泰白沙湖景区', 224, 1, '沙漠中的绿洲湖泊。', NULL, 85.750000, 48.370000, NULL, NULL, NULL, '/uploads/attractions/363.jpg', '[\"5A景区\", \"自然风光\"]', 1187, 1, '2026-09-01 14:51:46', 165);
INSERT INTO `attraction` VALUES (364, '澳门历史城区', 231, 2, '世界文化遗产，包含22座建筑和8个广场前地。见证了东西方建筑艺术和文化的交融。', NULL, 113.550000, 22.190000, NULL, NULL, NULL, '/uploads/attractions/364.jpg', '[\"5A景区\", \"文化遗产\"]', 2465, 1, '2026-09-01 14:51:46', 330);
INSERT INTO `attraction` VALUES (365, '香港迪士尼乐园', 232, 3, '亚洲第五座迪士尼乐园，包含美国小镇大街、幻想世界、明日世界等主题园区。', NULL, 114.050000, 22.310000, NULL, NULL, NULL, '/uploads/attractions/365.jpg', '[\"5A景区\", \"主题乐园\"]', 376, 1, '2026-09-01 14:51:46', 63);

-- ----------------------------
-- Table structure for attraction_image
-- ----------------------------
DROP TABLE IF EXISTS `attraction_image`;
CREATE TABLE `attraction_image`  (
  `image_id` int NOT NULL AUTO_INCREMENT COMMENT '图片ID',
  `attraction_id` int NOT NULL COMMENT '景点ID',
  `image_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '图片URL',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序号',
  PRIMARY KEY (`image_id`) USING BTREE,
  INDEX `fk_image_attraction`(`attraction_id` ASC) USING BTREE,
  CONSTRAINT `fk_image_attraction` FOREIGN KEY (`attraction_id`) REFERENCES `attraction` (`attraction_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '景点图片表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of attraction_image
-- ----------------------------

-- ----------------------------
-- Table structure for category
-- ----------------------------
DROP TABLE IF EXISTS `category`;
CREATE TABLE `category`  (
  `category_id` int NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '分类名称',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '分类类型：attraction/hotel/restaurant',
  `parent_id` int NULL DEFAULT NULL COMMENT '父分类ID',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序号',
  PRIMARY KEY (`category_id`) USING BTREE,
  INDEX `idx_type`(`type` ASC) USING BTREE,
  INDEX `fk_category_parent`(`parent_id` ASC) USING BTREE,
  CONSTRAINT `fk_category_parent` FOREIGN KEY (`parent_id`) REFERENCES `category` (`category_id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 14 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '分类表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of category
-- ----------------------------
INSERT INTO `category` VALUES (1, '自然风光', 'attraction', NULL, 1);
INSERT INTO `category` VALUES (2, '历史古迹', 'attraction', NULL, 2);
INSERT INTO `category` VALUES (3, '主题乐园', 'attraction', NULL, 3);
INSERT INTO `category` VALUES (4, '博物馆', 'attraction', NULL, 4);
INSERT INTO `category` VALUES (5, '宗教文化', 'attraction', NULL, 5);
INSERT INTO `category` VALUES (6, '五星级', 'hotel', NULL, 1);
INSERT INTO `category` VALUES (7, '四星级', 'hotel', NULL, 2);
INSERT INTO `category` VALUES (8, '三星级', 'hotel', NULL, 3);
INSERT INTO `category` VALUES (9, '民宿', 'hotel', NULL, 4);
INSERT INTO `category` VALUES (10, '中餐', 'restaurant', NULL, 1);
INSERT INTO `category` VALUES (11, '西餐', 'restaurant', NULL, 2);
INSERT INTO `category` VALUES (12, '日料', 'restaurant', NULL, 3);
INSERT INTO `category` VALUES (13, '地方特色', 'restaurant', NULL, 4);

-- ----------------------------
-- Table structure for chat_message
-- ----------------------------
DROP TABLE IF EXISTS `chat_message`;
CREATE TABLE `chat_message`  (
  `message_id` int NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `session_id` int NOT NULL COMMENT '会话ID',
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '消息角色：user/assistant/system/tool',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '消息内容',
  `tool_calls` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '工具调用记录（JSON）',
  `message_metadata` json NULL COMMENT '元数据（引用来源/检索耗时/置信度等）',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
  PRIMARY KEY (`message_id`) USING BTREE,
  INDEX `fk_message_session`(`session_id` ASC) USING BTREE,
  INDEX `idx_message_role`(`role` ASC) USING BTREE,
  CONSTRAINT `fk_message_session` FOREIGN KEY (`session_id`) REFERENCES `chat_session` (`session_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 9 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '对话消息表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of chat_message
-- ----------------------------
INSERT INTO `chat_message` VALUES (1, 1, 'user', '平台里有哪些北京的景点？帮我介绍一下', NULL, NULL, '2026-09-01 14:34:06');
INSERT INTO `chat_message` VALUES (2, 1, 'assistant', '为您找到了北京的热门景点，这里有两个非常符合您“历史古迹”偏好的好去处：\n\n1. **故宫博物院** 🏯\n   - 评分：4.9分\n   - 门票：60元\n   - 推荐理由：作为明清两代的皇家宫殿，这里不仅是历史的见证，更是建筑艺术的瑰宝。非常适合秋季漫步，感受红墙金叶的韵味。\n\n2. **八达岭长城** 🧱\n   - 评分：4.8分\n   - 门票：40元\n   - 推荐理由：“不到长城非好汉”！八达岭长城宏伟壮观，秋季登高望远，层林尽染，景色非常迷人。\n\n这两个景点都非常有历史文化底蕴，且消费适中，非常适合自由行游玩。您对哪个更感兴趣呢？', '[\"search_attractions\"]', '{\"durationMs\": 16244, \"inputTokens\": 747, \"outputTokens\": 924}', '2026-09-01 14:34:22');
INSERT INTO `chat_message` VALUES (3, 1, 'user', '那帮我找一家北京的酒店住，预算别太高', NULL, NULL, '2026-09-01 14:34:22');
INSERT INTO `chat_message` VALUES (4, 1, 'assistant', '为您找到了北京的一家酒店：\n\n🏨 **北京国贸大酒店**\n- 💰 价格：1280元/晚\n- ⭐ 评分：4.8分\n- 📍 地点：北京\n\n💡 温馨提示：这家酒店品质很高，但价格在1280元，可能略高于您“预算别太高”的预期。如果您觉得这个价格不太合适，我可以帮您尝试搜索其他特定区域或关键词的酒店，或者您也可以考虑青年旅舍等经济型住宿哦！', '[\"search_hotels\"]', '{\"durationMs\": 18190, \"inputTokens\": 1096, \"outputTokens\": 790}', '2026-09-01 14:34:40');
INSERT INTO `chat_message` VALUES (5, 1, 'user', '最后帮我规划一份2天的成都行程，我喜欢熊猫', NULL, NULL, '2026-09-01 14:34:40');
INSERT INTO `chat_message` VALUES (6, 1, 'assistant', '太棒了！为您定制的成都2日游行程已经生成并保存啦（行程ID：4）🐼✨\n\n**📋 行程标题：成都2日游 · AI 智能定制**\n\n**🗓️ 第1天安排：**\n- 🐼 **成都大熊猫繁育研究基地**（游玩约3小时）\n  - 这里是您最喜欢的熊猫的家！可以近距离观看憨态可掬的大熊猫，非常适合秋季游览。\n- 🌊 **都江堰景区**（游玩约2小时）\n  - 探索这项伟大的古代水利工程，感受历史的厚重与自然的壮美，非常符合您的偏好。\n\n这份行程已经为您妥善保管，您可以随时在平台查看详情。祝您在成都玩得开心，好好享受与熊猫的亲密时光！🎉', '[\"create_itinerary\"]', '{\"durationMs\": 15876, \"inputTokens\": 1375, \"outputTokens\": 738}', '2026-09-01 14:34:56');
INSERT INTO `chat_message` VALUES (7, 2, 'user', '帮我写一篇2天的西安旅游攻略，包含每天的景点安排和实用建议', NULL, NULL, '2026-09-01 16:01:05');
INSERT INTO `chat_message` VALUES (8, 2, 'assistant', '🍂 西安2日深度历史游攻略已为您准备好！结合您对历史古迹和自然风光的偏好，这份行程将带您穿越古今。\n\n📅 **行程概览**\n*   **第1天**：探秘秦陵 -> 梦回大唐\n*   **第2天**：皇家园林 -> 登临古城\n\n🗺️ **每日详细安排**\n\n**Day 1：震撼历史与盛唐夜景**\n1.  **秦始皇兵马俑博物馆** (3小时)\n    *   世界第八大奇迹，感受秦军千军万马的磅礴气势。\n2.  **大唐不夜城** (2小时)\n    *   夜晚灯光璀璨，仿佛穿越回盛唐长安，适合拍照打卡。\n3.  **大雁塔（大慈恩寺）** (2.5小时)\n    *   佛教文化圣地，可以登塔俯瞰西安夜景。\n\n**Day 2：皇家园林与古城沧桑**\n1.  **西安华清宫景区** (3小时)\n    *   秋季的华清宫别有一番韵味，不仅有皇家园林美景，还有深厚的历史故事。\n2.  **西安秦始皇帝陵博物院景区** (2小时)\n    *   深入了解秦始皇陵的历史背景与考古发现。\n3.  **西安城墙·碑林历史文化景区** (2.5小时)\n    *   在中国现存规模最大、保存最完整的古城墙上骑行或漫步，俯瞰西安风貌。\n\n💡 **实用小贴士**\n*   🍂 **秋季出行**：西安秋季早晚温差大，建议携带一件薄外套；此时天气干燥，记得多补水。\n*   🍜 **美食推荐**：别忘了品尝肉夹馍、羊肉泡馍、凉皮等特色美食。\n*   🚌 **交通建议**：市内景点建议使用地铁，方便快捷；去兵马俑和华清宫可乘坐游5路（306路）公交。\n*   🎫 **门票预约**：热门景点（尤其是兵马俑）建议提前在官方平台预约门票，以免跑空。\n\n祝您在古都西安拥有一段难忘的旅程！🎒✨', '[\"create_itinerary\"]', '{\"durationMs\": 29689, \"inputTokens\": 835, \"outputTokens\": 1550}', '2026-09-01 16:01:35');

-- ----------------------------
-- Table structure for chat_session
-- ----------------------------
DROP TABLE IF EXISTS `chat_session`;
CREATE TABLE `chat_session`  (
  `session_id` int NOT NULL AUTO_INCREMENT COMMENT '会话ID',
  `user_id` int NOT NULL COMMENT '用户ID',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '会话标题',
  `agent_config_snapshot` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '会话创建时Agent配置快照（JSON）',
  `status` tinyint NULL DEFAULT 1 COMMENT '状态：0已结束 1进行中',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`session_id`) USING BTREE,
  INDEX `fk_session_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_session_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '对话会话表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of chat_session
-- ----------------------------
INSERT INTO `chat_session` VALUES (1, 1, '平台里有哪些北京的景点？帮我介绍一下', '{\"provider\":\"openai-compatible\",\"model\":\"glm-4.7\"}', 1, '2026-09-01 14:34:06', '2026-09-01 14:34:06');
INSERT INTO `chat_session` VALUES (2, 1, '帮我写一篇2天的西安旅游攻略，包含每天的...', '{\"provider\":\"openai-compatible\",\"model\":\"glm-4.7\"}', 1, '2026-09-01 16:01:05', '2026-09-01 16:01:05');

-- ----------------------------
-- Table structure for destination
-- ----------------------------
DROP TABLE IF EXISTS `destination`;
CREATE TABLE `destination`  (
  `destination_id` int NOT NULL AUTO_INCREMENT COMMENT '目的地ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '目的地名称',
  `province` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '省份',
  `city` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '城市',
  `district` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '区/县',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '目的地描述',
  `image_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '封面图片',
  `tags` json NULL COMMENT '标签（如：海岛、古城、亲子）',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`destination_id`) USING BTREE,
  INDEX `idx_province`(`province` ASC) USING BTREE,
  INDEX `idx_city`(`city` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 233 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '目的地表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of destination
-- ----------------------------
INSERT INTO `destination` VALUES (1, '北京', '北京市', '北京', NULL, '北京是中华人民共和国首都、国家历史文化名城和八朝古都，故宫、长城、天坛等世界文化遗产云集，胡同文化与现代都市风貌交相辉映。', NULL, '[\"古都\", \"文化\", \"亲子\"]', '2026-09-01 11:00:00');
INSERT INTO `destination` VALUES (2, '西安', '陕西省', '西安', NULL, '西安古称长安，是十三朝古都、丝绸之路起点，兵马俑、大雁塔、古城墙见证周秦汉唐的辉煌，被誉为\"中国天然历史博物馆\"。', NULL, '[\"古都\", \"历史\", \"美食\"]', '2026-09-01 11:00:00');
INSERT INTO `destination` VALUES (3, '成都', '四川省', '成都', NULL, '成都是\"天府之国\"的省会，以悠闲的生活节奏闻名，大熊猫基地、都江堰、宽窄巷子各具特色，火锅与川菜更是让无数食客流连忘返。', NULL, '[\"美食\", \"熊猫\", \"休闲\"]', '2026-09-01 11:00:00');
INSERT INTO `destination` VALUES (4, '杭州', '浙江省', '杭州', NULL, '杭州素有\"人间天堂\"美誉，西湖山水与运河古韵相得益彰，灵隐禅音、龙井茶香令人沉醉，也是数字经济之城的现代样板。', NULL, '[\"湖泊\", \"江南\", \"茶文化\"]', '2026-09-01 11:00:00');
INSERT INTO `destination` VALUES (5, '三亚', '海南省', '三亚', NULL, '三亚地处海南岛最南端，终年温暖、阳光充足，亚龙湾、蜈支洲岛等海滨度假资源得天独厚，是国内最热门的热带滨海旅游城市。', NULL, '[\"海岛\", \"度假\", \"避寒\"]', '2026-09-01 11:00:00');
INSERT INTO `destination` VALUES (7, '通州', '北京', '通州', NULL, '通州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (8, '天津', '天津', '天津', NULL, '天津（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (9, '蓟州', '天津', '蓟州', NULL, '蓟州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (10, '承德', '河北', '承德', NULL, '承德（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (11, '保定', '河北', '保定', NULL, '保定（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (12, '秦皇岛', '河北', '秦皇岛', NULL, '秦皇岛（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (13, '石家庄', '河北', '石家庄', NULL, '石家庄（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (14, '唐山', '河北', '唐山', NULL, '唐山（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (15, '邯郸', '河北', '邯郸', NULL, '邯郸（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (16, '衡水', '河北', '衡水', NULL, '衡水（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (17, '大同', '山西', '大同', NULL, '大同（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (18, '忻州', '山西', '忻州', NULL, '忻州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (19, '晋城', '山西', '晋城', NULL, '晋城（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (20, '晋中', '山西', '晋中', NULL, '晋中（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (21, '临汾', '山西', '临汾', NULL, '临汾（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (22, '长治', '山西', '长治', NULL, '长治（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (23, '太原', '山西', '太原', NULL, '太原（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (24, '鄂尔多斯', '内蒙古', '鄂尔多斯', NULL, '鄂尔多斯（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (25, '呼伦贝尔', '内蒙古', '呼伦贝尔', NULL, '呼伦贝尔（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (26, '兴安盟', '内蒙古', '兴安盟', NULL, '兴安盟（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (27, '赤峰', '内蒙古', '赤峰', NULL, '赤峰（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (28, '阿拉善盟', '内蒙古', '阿拉善盟', NULL, '阿拉善盟（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (29, '呼和浩特', '内蒙古', '呼和浩特', NULL, '呼和浩特（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (30, '沈阳', '辽宁', '沈阳', NULL, '沈阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (31, '大连', '辽宁', '大连', NULL, '大连（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (32, '本溪', '辽宁', '本溪', NULL, '本溪（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (33, '鞍山', '辽宁', '鞍山', NULL, '鞍山（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (34, '盘锦', '辽宁', '盘锦', NULL, '盘锦（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (35, '延边', '吉林', '延边', NULL, '延边（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (36, '长春', '吉林', '长春', NULL, '长春（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (37, '敦化', '吉林', '敦化', NULL, '敦化（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (38, '通化', '吉林', '通化', NULL, '通化（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (39, '松原', '吉林', '松原', NULL, '松原（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (40, '白城', '吉林', '白城', NULL, '白城（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (41, '哈尔滨', '黑龙江', '哈尔滨', NULL, '哈尔滨（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (42, '牡丹江', '黑龙江', '牡丹江', NULL, '牡丹江（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (43, '黑河', '黑龙江', '黑河', NULL, '黑河（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (44, '伊春', '黑龙江', '伊春', NULL, '伊春（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (45, '漠河', '黑龙江', '漠河', NULL, '漠河（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (46, '鸡西', '黑龙江', '鸡西', NULL, '鸡西（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (47, '齐齐哈尔', '黑龙江', '齐齐哈尔', NULL, '齐齐哈尔（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (48, '上海', '上海', '上海', NULL, '上海（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (49, '苏州', '江苏', '苏州', NULL, '苏州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (50, '南京', '江苏', '南京', NULL, '南京（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (51, '无锡', '江苏', '无锡', NULL, '无锡（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (52, '常州', '江苏', '常州', NULL, '常州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (53, '扬州', '江苏', '扬州', NULL, '扬州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (54, '南通', '江苏', '南通', NULL, '南通（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (55, '泰州', '江苏', '泰州', NULL, '泰州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (56, '镇江', '江苏', '镇江', NULL, '镇江（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (57, '淮安', '江苏', '淮安', NULL, '淮安（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (58, '盐城', '江苏', '盐城', NULL, '盐城（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (59, '徐州', '江苏', '徐州', NULL, '徐州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (60, '连云港', '江苏', '连云港', NULL, '连云港（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (61, '宿迁', '江苏', '宿迁', NULL, '宿迁（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (62, '温州', '浙江', '温州', NULL, '温州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (63, '舟山', '浙江', '舟山', NULL, '舟山（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (64, '嘉兴', '浙江', '嘉兴', NULL, '嘉兴（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (65, '宁波', '浙江', '宁波', NULL, '宁波（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (66, '金华', '浙江', '金华', NULL, '金华（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (67, '绍兴', '浙江', '绍兴', NULL, '绍兴（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (68, '衢州', '浙江', '衢州', NULL, '衢州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (69, '湖州', '浙江', '湖州', NULL, '湖州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (70, '台州', '浙江', '台州', NULL, '台州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (71, '丽水', '浙江', '丽水', NULL, '丽水（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (72, '黄山', '安徽', '黄山', NULL, '黄山（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (73, '池州', '安徽', '池州', NULL, '池州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (74, '安庆', '安徽', '安庆', NULL, '安庆（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (75, '六安', '安徽', '六安', NULL, '六安（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (76, '宣城', '安徽', '宣城', NULL, '宣城（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (77, '阜阳', '安徽', '阜阳', NULL, '阜阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (78, '合肥', '安徽', '合肥', NULL, '合肥（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (79, '芜湖', '安徽', '芜湖', NULL, '芜湖（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (80, '马鞍山', '安徽', '马鞍山', NULL, '马鞍山（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (81, '滁州', '安徽', '滁州', NULL, '滁州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (82, '厦门', '福建', '厦门', NULL, '厦门（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (83, '南平', '福建', '南平', NULL, '南平（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (84, '三明', '福建', '三明', NULL, '三明（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (85, '龙岩', '福建', '龙岩', NULL, '龙岩（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (86, '宁德', '福建', '宁德', NULL, '宁德（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (87, '泉州', '福建', '泉州', NULL, '泉州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (88, '福州', '福建', '福州', NULL, '福州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (89, '莆田', '福建', '莆田', NULL, '莆田（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (90, '九江', '江西', '九江', NULL, '九江（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (91, '吉安', '江西', '吉安', NULL, '吉安（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (92, '上饶', '江西', '上饶', NULL, '上饶（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (93, '鹰潭', '江西', '鹰潭', NULL, '鹰潭（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (94, '景德镇', '江西', '景德镇', NULL, '景德镇（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (95, '赣州', '江西', '赣州', NULL, '赣州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (96, '宜春', '江西', '宜春', NULL, '宜春（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (97, '抚州', '江西', '抚州', NULL, '抚州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (98, '南昌', '江西', '南昌', NULL, '南昌（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (99, '萍乡', '江西', '萍乡', NULL, '萍乡（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (100, '泰安', '山东', '泰安', NULL, '泰安（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (101, '烟台', '山东', '烟台', NULL, '烟台（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (102, '济宁', '山东', '济宁', NULL, '济宁（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (103, '青岛', '山东', '青岛', NULL, '青岛（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (104, '威海', '山东', '威海', NULL, '威海（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (105, '济南', '山东', '济南', NULL, '济南（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (106, '枣庄', '山东', '枣庄', NULL, '枣庄（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (107, '临沂', '山东', '临沂', NULL, '临沂（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (108, '潍坊', '山东', '潍坊', NULL, '潍坊（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (109, '东营', '山东', '东营', NULL, '东营（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (110, '淄博', '山东', '淄博', NULL, '淄博（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (111, '郑州', '河南', '郑州', NULL, '郑州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (112, '洛阳', '河南', '洛阳', NULL, '洛阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (113, '焦作', '河南', '焦作', NULL, '焦作（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (114, '安阳', '河南', '安阳', NULL, '安阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (115, '开封', '河南', '开封', NULL, '开封（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (116, '平顶山', '河南', '平顶山', NULL, '平顶山（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (117, '南阳', '河南', '南阳', NULL, '南阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (118, '驻马店', '河南', '驻马店', NULL, '驻马店（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (119, '商丘', '河南', '商丘', NULL, '商丘（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (120, '新乡', '河南', '新乡', NULL, '新乡（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (121, '信阳', '河南', '信阳', NULL, '信阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (122, '周口', '河南', '周口', NULL, '周口（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (123, '武汉', '湖北', '武汉', NULL, '武汉（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (124, '宜昌', '湖北', '宜昌', NULL, '宜昌（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (125, '十堰', '湖北', '十堰', NULL, '十堰（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (126, '恩施', '湖北', '恩施', NULL, '恩施（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (127, '神农架', '湖北', '神农架', NULL, '神农架（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (128, '咸宁', '湖北', '咸宁', NULL, '咸宁（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (129, '襄阳', '湖北', '襄阳', NULL, '襄阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (130, '荆门', '湖北', '荆门', NULL, '荆门（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (131, '黄冈', '湖北', '黄冈', NULL, '黄冈（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (132, '张家界', '湖南', '张家界', NULL, '张家界（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (133, '衡阳', '湖南', '衡阳', NULL, '衡阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (134, '湘潭', '湖南', '湘潭', NULL, '湘潭（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (135, '岳阳', '湖南', '岳阳', NULL, '岳阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (136, '长沙', '湖南', '长沙', NULL, '长沙（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (137, '郴州', '湖南', '郴州', NULL, '郴州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (138, '邵阳', '湖南', '邵阳', NULL, '邵阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (139, '株洲', '湖南', '株洲', NULL, '株洲（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (140, '常德', '湖南', '常德', NULL, '常德（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (141, '湘西', '湖南', '湘西', NULL, '湘西（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (142, '广州', '广东', '广州', NULL, '广州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (143, '深圳', '广东', '深圳', NULL, '深圳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (144, '梅州', '广东', '梅州', NULL, '梅州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (145, '清远', '广东', '清远', NULL, '清远（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (146, '韶关', '广东', '韶关', NULL, '韶关（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (147, '佛山', '广东', '佛山', NULL, '佛山（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (148, '惠州', '广东', '惠州', NULL, '惠州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (149, '阳江', '广东', '阳江', NULL, '阳江（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (150, '中山', '广东', '中山', NULL, '中山（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (151, '肇庆', '广东', '肇庆', NULL, '肇庆（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (152, '江门', '广东', '江门', NULL, '江门（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (153, '河源', '广东', '河源', NULL, '河源（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (154, '桂林', '广西', '桂林', NULL, '桂林（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (155, '南宁', '广西', '南宁', NULL, '南宁（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (156, '崇左', '广西', '崇左', NULL, '崇左（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (157, '百色', '广西', '百色', NULL, '百色（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (158, '北海', '广西', '北海', NULL, '北海（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (159, '贺州', '广西', '贺州', NULL, '贺州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (160, '柳州', '广西', '柳州', NULL, '柳州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (161, '保亭', '海南', '保亭', NULL, '保亭（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (162, '陵水', '海南', '陵水', NULL, '陵水（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (163, '大足', '重庆', '大足', NULL, '大足（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (164, '巫山', '重庆', '巫山', NULL, '巫山（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (165, '武隆', '重庆', '武隆', NULL, '武隆（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (166, '酉阳', '重庆', '酉阳', NULL, '酉阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (167, '万盛', '重庆', '万盛', NULL, '万盛（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (168, '南川', '重庆', '南川', NULL, '南川（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (169, '江津', '重庆', '江津', NULL, '江津（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (170, '云阳', '重庆', '云阳', NULL, '云阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (171, '彭水', '重庆', '彭水', NULL, '彭水（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (172, '黔江', '重庆', '黔江', NULL, '黔江（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (173, '奉节', '重庆', '奉节', NULL, '奉节（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (174, '涪陵', '重庆', '涪陵', NULL, '涪陵（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (175, '乐山', '四川', '乐山', NULL, '乐山（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (176, '阿坝', '四川', '阿坝', NULL, '阿坝（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (177, '绵阳', '四川', '绵阳', NULL, '绵阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (178, '南充', '四川', '南充', NULL, '南充（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (179, '广安', '四川', '广安', NULL, '广安（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (180, '广元', '四川', '广元', NULL, '广元（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (181, '甘孜', '四川', '甘孜', NULL, '甘孜（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (182, '雅安', '四川', '雅安', NULL, '雅安（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (183, '巴中', '四川', '巴中', NULL, '巴中（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (184, '安顺', '贵州', '安顺', NULL, '安顺（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (185, '毕节', '贵州', '毕节', NULL, '毕节（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (186, '黔南', '贵州', '黔南', NULL, '黔南（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (187, '贵阳', '贵州', '贵阳', NULL, '贵阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (188, '铜仁', '贵州', '铜仁', NULL, '铜仁（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (189, '黔东南', '贵州', '黔东南', NULL, '黔东南（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (190, '遵义', '贵州', '遵义', NULL, '遵义（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (191, '黔西南', '贵州', '黔西南', NULL, '黔西南（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (192, '昆明', '云南', '昆明', NULL, '昆明（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (193, '丽江', '云南', '丽江', NULL, '丽江（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (194, '大理', '云南', '大理', NULL, '大理（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (195, '西双版纳', '云南', '西双版纳', NULL, '西双版纳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (196, '迪庆', '云南', '迪庆', NULL, '迪庆（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (197, '保山', '云南', '保山', NULL, '保山（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (198, '文山', '云南', '文山', NULL, '文山（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (199, '拉萨', '西藏', '拉萨', NULL, '拉萨（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (200, '林芝', '西藏', '林芝', NULL, '林芝（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (201, '日喀则', '西藏', '日喀则', NULL, '日喀则（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (202, '延安', '陕西', '延安', NULL, '延安（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (203, '渭南', '陕西', '渭南', NULL, '渭南（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (204, '宝鸡', '陕西', '宝鸡', NULL, '宝鸡（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (205, '商洛', '陕西', '商洛', NULL, '商洛（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (206, '咸阳', '陕西', '咸阳', NULL, '咸阳（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (207, '嘉峪关', '甘肃', '嘉峪关', NULL, '嘉峪关（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (208, '平凉', '甘肃', '平凉', NULL, '平凉（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (209, '天水', '甘肃', '天水', NULL, '天水（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (210, '敦煌', '甘肃', '敦煌', NULL, '敦煌（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (211, '张掖', '甘肃', '张掖', NULL, '张掖（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (212, '临夏', '甘肃', '临夏', NULL, '临夏（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (213, '陇南', '甘肃', '陇南', NULL, '陇南（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (214, '甘南', '甘肃', '甘南', NULL, '甘南（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (215, '海南州', '青海', '海南州', NULL, '海南州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (216, '西宁', '青海', '西宁', NULL, '西宁（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (217, '海东', '青海', '海东', NULL, '海东（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (218, '石嘴山', '宁夏', '石嘴山', NULL, '石嘴山（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (219, '中卫', '宁夏', '中卫', NULL, '中卫（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (220, '银川', '宁夏', '银川', NULL, '银川（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (221, '吴忠', '宁夏', '吴忠', NULL, '吴忠（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (222, '昌吉', '新疆', '昌吉', NULL, '昌吉（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (223, '吐鲁番', '新疆', '吐鲁番', NULL, '吐鲁番（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (224, '阿勒泰', '新疆', '阿勒泰', NULL, '阿勒泰（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (225, '伊犁', '新疆', '伊犁', NULL, '伊犁（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (226, '乌鲁木齐', '新疆', '乌鲁木齐', NULL, '乌鲁木齐（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (227, '巴州', '新疆', '巴州', NULL, '巴州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (228, '喀什', '新疆', '喀什', NULL, '喀什（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (229, '克拉玛依', '新疆', '克拉玛依', NULL, '克拉玛依（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (230, '博州', '新疆', '博州', NULL, '博州（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (231, '澳门', '澳门', '澳门', NULL, '澳门（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');
INSERT INTO `destination` VALUES (232, '香港', '香港', '香港', NULL, '香港（数据采集自动创建）', NULL, '[\"爬虫收录\"]', '2026-09-01 14:51:46');

-- ----------------------------
-- Table structure for hotel
-- ----------------------------
DROP TABLE IF EXISTS `hotel`;
CREATE TABLE `hotel`  (
  `hotel_id` int NOT NULL AUTO_INCREMENT COMMENT '酒店ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '酒店名称',
  `destination_id` int NULL DEFAULT NULL COMMENT '目的地ID',
  `category_id` int NULL DEFAULT NULL COMMENT '分类ID（酒店星级）',
  `address` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '详细地址',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '酒店描述',
  `price` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '最低价格（每晚）',
  `rating` decimal(3, 1) NULL DEFAULT 0.0 COMMENT '评分：0.0-5.0',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系电话',
  `image_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '图片URL',
  `tags` json NULL COMMENT '标签',
  `status` tinyint NULL DEFAULT 1 COMMENT '状态：0下架 1上架',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`hotel_id`) USING BTREE,
  INDEX `fk_hotel_destination`(`destination_id` ASC) USING BTREE,
  INDEX `fk_hotel_category`(`category_id` ASC) USING BTREE,
  CONSTRAINT `fk_hotel_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`category_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_hotel_destination` FOREIGN KEY (`destination_id`) REFERENCES `destination` (`destination_id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '酒店表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of hotel
-- ----------------------------
INSERT INTO `hotel` VALUES (1, '北京国贸大酒店', 1, 6, '北京市朝阳区建国门外大街1号', '酒店位于北京中央商务区核心地带，俯瞰CBD天际线，紧邻地铁国贸站，客房宽敞明亮，配备恒温泳池与高空餐厅，商旅出行首选。', 1280.00, 4.8, '010-65052266', NULL, '[\"商务\", \"地铁旁\", \"高空景观\"]', 1, '2026-09-01 11:00:00');
INSERT INTO `hotel` VALUES (2, '西安大雁塔假日酒店', 2, 7, '陕西省西安市雁塔区雁南一路', '酒店步行可至大雁塔北广场与大唐不夜城，观景房可直赏音乐喷泉，房间整洁舒适，自助早餐品类丰富，夜游出行十分便利。', 460.00, 4.7, '029-87668888', NULL, '[\"近景点\", \"亲子\", \"高性价比\"]', 1, '2026-09-01 11:00:00');
INSERT INTO `hotel` VALUES (3, '西安钟楼智选假日酒店', 2, 8, '陕西省西安市莲湖区北大街', '酒店紧邻地铁钟楼站，步行可达钟鼓楼与回民街，出行便捷，房间简约干净，适合预算有限的年轻游客与背包客。', 260.00, 4.5, '029-87316666', NULL, '[\"市中心\", \"地铁旁\", \"高性价比\"]', 1, '2026-09-01 11:00:00');
INSERT INTO `hotel` VALUES (4, '成都宽窄巷子花间堂·阅麓', 3, 9, '四川省成都市青羊区下同仁路', '民宿藏于宽窄巷子旁的老院落中，青砖灰瓦、庭前花木，房间为新中式风格设计，步行即可体验成都最地道的市井烟火气。', 320.00, 4.8, '028-86639999', NULL, '[\"民宿\", \"近宽窄巷子\", \"中式庭院\"]', 1, '2026-09-01 11:00:00');
INSERT INTO `hotel` VALUES (5, '杭州西湖国宾馆', 4, 6, '浙江省杭州市西湖区杨公堤18号', '宾馆坐拥西湖西线私密湖岸，园林式建筑掩映于绿荫花木之间，毛泽东曾在此主持起草《五四宪法》，是杭州历史与风景兼备的国宾级酒店。', 1580.00, 4.9, '0571-87979889', NULL, '[\"湖景\", \"园林\", \"高端\"]', 1, '2026-09-01 11:00:00');
INSERT INTO `hotel` VALUES (6, '三亚亚龙湾迎宾馆', 5, 6, '海南省三亚市吉阳区亚龙湾国家旅游度假区', '宾馆位于亚龙湾中心位置，独享细白沙滩与热带花园，客房均为海景设计，配备儿童俱乐部与多个室外泳池，家庭度假首选。', 980.00, 4.7, '0898-88568888', NULL, '[\"海景\", \"亲子\", \"私家沙滩\"]', 1, '2026-09-01 11:00:00');

-- ----------------------------
-- Table structure for hotel_booking
-- ----------------------------
DROP TABLE IF EXISTS `hotel_booking`;
CREATE TABLE `hotel_booking`  (
  `booking_id` int NOT NULL AUTO_INCREMENT COMMENT '预订ID',
  `booking_no` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '预订编号',
  `user_id` int NOT NULL COMMENT '用户ID',
  `hotel_id` int NOT NULL COMMENT '酒店ID',
  `room_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '标准间' COMMENT '房型',
  `checkin_date` date NOT NULL COMMENT '入住日期',
  `checkout_date` date NOT NULL COMMENT '退房日期',
  `nights` int NULL DEFAULT 1 COMMENT '入住晚数',
  `rooms` int NULL DEFAULT 1 COMMENT '房间数',
  `unit_price` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '每晚单价',
  `total_amount` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '总金额',
  `contact_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系人姓名',
  `contact_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系电话',
  `status` tinyint NULL DEFAULT 0 COMMENT '预订状态：0待支付 1已确认 2已取消 3已完成',
  `remark` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '预订时间',
  `pay_time` datetime NULL DEFAULT NULL COMMENT '支付时间',
  PRIMARY KEY (`booking_id`) USING BTREE,
  UNIQUE INDEX `uk_booking_no`(`booking_no` ASC) USING BTREE,
  INDEX `fk_booking_user`(`user_id` ASC) USING BTREE,
  INDEX `fk_booking_hotel`(`hotel_id` ASC) USING BTREE,
  CONSTRAINT `fk_booking_hotel` FOREIGN KEY (`hotel_id`) REFERENCES `hotel` (`hotel_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_booking_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '酒店预订表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of hotel_booking
-- ----------------------------

-- ----------------------------
-- Table structure for order_item
-- ----------------------------
DROP TABLE IF EXISTS `order_item`;
CREATE TABLE `order_item`  (
  `detail_id` int NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  `order_id` int NOT NULL COMMENT '订单ID',
  `item_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '项目类型：ticket/hotel/restaurant',
  `product_id` int NOT NULL COMMENT '关联项目ID（景点/酒店/餐厅）',
  `item_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '项目名称（冗余快照）',
  `quantity` int NULL DEFAULT 1 COMMENT '数量',
  `unit_price` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '单价',
  `subtotal` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '小计',
  PRIMARY KEY (`detail_id`) USING BTREE,
  INDEX `fk_item_order`(`order_id` ASC) USING BTREE,
  INDEX `idx_product`(`item_type` ASC, `product_id` ASC) USING BTREE,
  CONSTRAINT `fk_item_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`order_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '订单明细表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of order_item
-- ----------------------------
INSERT INTO `order_item` VALUES (1, 1, 'ticket', 1, '故宫博物院', 2, 60.00, 120.00);
INSERT INTO `order_item` VALUES (2, 2, 'ticket', 3, '秦始皇兵马俑博物馆', 2, 120.00, 240.00);
INSERT INTO `order_item` VALUES (3, 3, 'ticket', 5, '成都大熊猫繁育研究基地', 2, 55.00, 110.00);
INSERT INTO `order_item` VALUES (4, 5, 'ticket', 11, '大雁塔（大慈恩寺）', 1, 45.00, 45.00);

-- ----------------------------
-- Table structure for orders
-- ----------------------------
DROP TABLE IF EXISTS `orders`;
CREATE TABLE `orders`  (
  `order_id` int NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  `order_no` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '订单编号',
  `user_id` int NOT NULL COMMENT '用户ID',
  `total_amount` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '总金额',
  `status` tinyint NULL DEFAULT 0 COMMENT '订单状态：0待支付 1已支付 2已取消 3已完成',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
  `pay_time` datetime NULL DEFAULT NULL COMMENT '支付时间',
  `expire_time` datetime NULL DEFAULT NULL COMMENT '支付截止时间（超时自动取消）',
  PRIMARY KEY (`order_id`) USING BTREE,
  UNIQUE INDEX `uk_order_no`(`order_no` ASC) USING BTREE,
  INDEX `fk_order_user`(`user_id` ASC) USING BTREE,
  INDEX `idx_order_status`(`status` ASC) USING BTREE,
  CONSTRAINT `fk_order_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '订单表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of orders
-- ----------------------------
INSERT INTO `orders` VALUES (1, 'T20260826090000101', 1, 120.00, 1, '2026-08-27 14:37:52', '2026-08-27 14:37:52', '2026-08-27 14:37:52');
INSERT INTO `orders` VALUES (2, 'T20260827140000202', 2, 240.00, 3, '2026-08-28 14:37:52', '2026-08-28 14:37:52', '2026-08-28 14:37:52');
INSERT INTO `orders` VALUES (3, 'T20260828100000303', 3, 110.00, 1, '2026-08-29 14:37:52', '2026-08-29 14:37:52', '2026-08-29 14:37:52');
INSERT INTO `orders` VALUES (4, 'T20260829163000404', 1, 60.00, 2, '2026-08-30 14:37:52', NULL, '2026-08-30 14:37:52');
INSERT INTO `orders` VALUES (5, 'T20260830111500505', 2, 45.00, 1, '2026-08-31 14:37:52', '2026-08-31 14:37:52', '2026-08-31 14:37:52');

-- ----------------------------
-- Table structure for recommendation
-- ----------------------------
DROP TABLE IF EXISTS `recommendation`;
CREATE TABLE `recommendation`  (
  `recommendation_id` int NOT NULL AUTO_INCREMENT COMMENT '推荐ID',
  `user_id` int NOT NULL COMMENT '用户ID',
  `item_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '推荐对象类型',
  `item_id` int NOT NULL COMMENT '对象ID',
  `score` decimal(5, 2) NULL DEFAULT 0.00 COMMENT '推荐分数',
  `reason` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '推荐理由（Agent生成）',
  `algorithm` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'Agent' COMMENT '推荐算法：CF/CB/Hybrid/Agent',
  `is_clicked` tinyint NULL DEFAULT 0 COMMENT '用户是否点击：0否 1是',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '推荐时间',
  PRIMARY KEY (`recommendation_id`) USING BTREE,
  INDEX `idx_recommend_user`(`user_id` ASC) USING BTREE,
  INDEX `idx_recommend_item`(`item_type` ASC, `item_id` ASC) USING BTREE,
  CONSTRAINT `fk_recommend_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 409 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '推荐记录表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of recommendation
-- ----------------------------
INSERT INTO `recommendation` VALUES (6, 2, 'attraction', 3, 94.30, '与你浏览/收藏过的景点口味相似，与你兴趣相近的旅行者也喜欢，高分好评 4.9 分', 'Hybrid', 0, '2026-09-01 14:22:46');
INSERT INTO `recommendation` VALUES (7, 2, 'attraction', 2, 89.60, '符合你偏好的「历史古迹」，与你兴趣相近的旅行者也喜欢，高分好评 4.8 分', 'Hybrid', 0, '2026-09-01 14:22:46');
INSERT INTO `recommendation` VALUES (8, 2, 'attraction', 1, 79.30, '符合你偏好的「历史古迹」，与你兴趣相近的旅行者也喜欢，高分好评 4.9 分', 'Hybrid', 0, '2026-09-01 14:22:46');
INSERT INTO `recommendation` VALUES (9, 2, 'attraction', 4, 49.10, '符合你偏好的「历史古迹」', 'Hybrid', 0, '2026-09-01 14:22:46');
INSERT INTO `recommendation` VALUES (10, 2, 'attraction', 6, 42.20, '符合你偏好的「历史古迹」', 'Hybrid', 0, '2026-09-01 14:22:46');
INSERT INTO `recommendation` VALUES (11, 3, 'attraction', 7, 100.00, '符合你偏好的「自然风光」，与你兴趣相近的旅行者也喜欢，高分好评 4.9 分', 'Hybrid', 0, '2026-09-01 14:22:46');
INSERT INTO `recommendation` VALUES (12, 3, 'attraction', 5, 89.40, '符合你偏好的「自然风光」，与你兴趣相近的旅行者也喜欢，高分好评 4.8 分', 'Hybrid', 0, '2026-09-01 14:22:46');
INSERT INTO `recommendation` VALUES (13, 3, 'attraction', 9, 83.60, '符合你偏好的「自然风光」，与你兴趣相近的旅行者也喜欢，高分好评 4.8 分', 'Hybrid', 0, '2026-09-01 14:22:46');
INSERT INTO `recommendation` VALUES (14, 3, 'attraction', 10, 41.40, '符合你偏好的「自然风光」', 'Hybrid', 0, '2026-09-01 14:22:46');
INSERT INTO `recommendation` VALUES (15, 3, 'attraction', 8, 38.60, '与你浏览/收藏过的景点口味相似，高分好评 4.8 分', 'Hybrid', 0, '2026-09-01 14:22:46');
INSERT INTO `recommendation` VALUES (16, 1, 'attraction', 1, 98.00, '符合你偏好的「历史古迹」，与你兴趣相近的旅行者也喜欢，高分好评 4.9 分', 'Hybrid', 1, '2026-09-01 14:22:46');
INSERT INTO `recommendation` VALUES (401, 1, 'attraction', 1, 95.30, '符合你偏好的「历史古迹」，与你兴趣相近的旅行者也喜欢，高分好评 4.9 分', 'Hybrid', 0, '2026-09-01 16:21:09');
INSERT INTO `recommendation` VALUES (402, 1, 'attraction', 2, 92.60, '符合你偏好的「历史古迹」，与你兴趣相近的旅行者也喜欢，高分好评 4.8 分', 'Hybrid', 0, '2026-09-01 16:21:09');
INSERT INTO `recommendation` VALUES (403, 1, 'attraction', 15, 83.20, '符合你偏好的「历史古迹」，与你兴趣相近的旅行者也喜欢', 'Hybrid', 0, '2026-09-01 16:21:09');
INSERT INTO `recommendation` VALUES (404, 1, 'attraction', 173, 76.20, '符合你偏好的「历史古迹」，与你兴趣相近的旅行者也喜欢', 'Hybrid', 0, '2026-09-01 16:21:09');
INSERT INTO `recommendation` VALUES (405, 1, 'attraction', 357, 76.20, '符合你偏好的「历史古迹」，与你兴趣相近的旅行者也喜欢', 'Hybrid', 0, '2026-09-01 16:21:09');
INSERT INTO `recommendation` VALUES (406, 1, 'attraction', 3, 69.90, '与你兴趣相近的旅行者也喜欢，高分好评 4.9 分', 'Hybrid', 0, '2026-09-01 16:21:09');
INSERT INTO `recommendation` VALUES (407, 1, 'attraction', 17, 48.60, '符合你偏好的「历史古迹」', 'Hybrid', 0, '2026-09-01 16:21:09');
INSERT INTO `recommendation` VALUES (408, 1, 'attraction', 7, 46.10, '符合你偏好的「自然风光」，高分好评 4.9 分', 'Hybrid', 0, '2026-09-01 16:21:09');

-- ----------------------------
-- Table structure for restaurant
-- ----------------------------
DROP TABLE IF EXISTS `restaurant`;
CREATE TABLE `restaurant`  (
  `restaurant_id` int NOT NULL AUTO_INCREMENT COMMENT '餐饮ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '餐厅名称',
  `destination_id` int NULL DEFAULT NULL COMMENT '目的地ID',
  `category_id` int NULL DEFAULT NULL COMMENT '分类ID（菜系类型）',
  `address` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '详细地址',
  `longitude` decimal(10, 6) NULL DEFAULT NULL COMMENT '经度（GCJ02，用于附近美食计算）',
  `latitude` decimal(10, 6) NULL DEFAULT NULL COMMENT '纬度（GCJ02）',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '餐厅描述',
  `avg_price` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '人均消费',
  `rating` decimal(3, 1) NULL DEFAULT 0.0 COMMENT '评分：0.0-5.0',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系电话',
  `image_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '图片URL',
  `tags` json NULL COMMENT '标签',
  `status` tinyint NULL DEFAULT 1 COMMENT '状态：0下架 1上架',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`restaurant_id`) USING BTREE,
  INDEX `fk_restaurant_destination`(`destination_id` ASC) USING BTREE,
  INDEX `fk_restaurant_category`(`category_id` ASC) USING BTREE,
  CONSTRAINT `fk_restaurant_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`category_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_restaurant_destination` FOREIGN KEY (`destination_id`) REFERENCES `destination` (`destination_id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '餐饮表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of restaurant
-- ----------------------------
INSERT INTO `restaurant` (`restaurant_id`, `name`, `destination_id`, `category_id`, `address`, `description`, `avg_price`, `rating`, `phone`, `image_url`, `tags`, `status`, `create_time`) VALUES (1, '全聚德烤鸭店（前门店）', 1, 10, '北京市东城区前门大街30号', '中华老字号烤鸭名店，挂炉烤鸭果木香气浓郁，鸭皮酥脆、肉质鲜嫩，配以荷叶饼、甜面酱与葱丝，是北京味道的代表。', 160.00, 4.5, '010-67011379', NULL, '[\"老字号\", \"烤鸭\", \"宴请\"]', 1, '2026-09-01 11:00:00');
INSERT INTO `restaurant` (`restaurant_id`, `name`, `destination_id`, `category_id`, `address`, `description`, `avg_price`, `rating`, `phone`, `image_url`, `tags`, `status`, `create_time`) VALUES (2, '老米家大雨羊肉泡馍', 2, 13, '陕西省西安市莲湖区西羊市街', '回民街人气泡馍老店，牛羊肉汤头醇厚不膻，馍块吸饱汤汁后绵韧有嚼劲，配糖蒜与辣酱，是西安最具代表性的早餐与正餐。', 48.00, 4.6, '029-87258888', NULL, '[\"老字号\", \"回民街\", \"小吃\"]', 1, '2026-09-01 11:00:00');
INSERT INTO `restaurant` (`restaurant_id`, `name`, `destination_id`, `category_id`, `address`, `description`, `avg_price`, `rating`, `phone`, `image_url`, `tags`, `status`, `create_time`) VALUES (3, '小龙坎火锅（春熙路店）', 3, 10, '四川省成都市锦江区东大街', '成都人气火锅品牌，牛油红锅麻辣鲜香，鲜毛肚、嫩牛肉与虾滑是必点招牌，排队火爆建议提前取号。', 110.00, 4.6, '028-65531111', NULL, '[\"火锅\", \"川味\", \"人气\"]', 1, '2026-09-01 11:00:00');
INSERT INTO `restaurant` (`restaurant_id`, `name`, `destination_id`, `category_id`, `address`, `description`, `avg_price`, `rating`, `phone`, `image_url`, `tags`, `status`, `create_time`) VALUES (4, '楼外楼（孤山路店）', 4, 10, '浙江省杭州市西湖区孤山路30号', '创建于1848年的杭帮菜名店，坐拥西湖湖景，西湖醋鱼、龙井虾仁、东坡肉等经典菜品家喻户晓，游湖用餐两相宜。', 150.00, 4.5, '0571-87969023', NULL, '[\"老字号\", \"杭帮菜\", \"湖景\"]', 1, '2026-09-01 11:00:00');
INSERT INTO `restaurant` (`restaurant_id`, `name`, `destination_id`, `category_id`, `address`, `description`, `avg_price`, `rating`, `phone`, `image_url`, `tags`, `status`, `create_time`) VALUES (5, '林姐香味海鲜（第一市场店）', 5, 13, '海南省三亚市天涯区新建街第一市场', '三亚第一市场人气海鲜加工店，可自购海鲜现场加工，香辣蟹、蒜蓉粉丝扇贝与椒盐皮皮虾是招牌，性价比高。', 128.00, 4.5, '0898-88259999', NULL, '[\"海鲜\", \"加工店\", \"市场直购\"]', 1, '2026-09-01 11:00:00');
INSERT INTO `restaurant` (`restaurant_id`, `name`, `destination_id`, `category_id`, `address`, `description`, `avg_price`, `rating`, `phone`, `image_url`, `tags`, `status`, `create_time`) VALUES (6, '钟水饺（文殊院店）', 3, 13, '四川省成都市青羊区文殊院街', '成都传统名小吃，水饺皮薄馅嫩，淋以复制甜红酱油与红油辣子，咸甜微辣、回味悠长，搭配红糖糍粑更佳。', 26.00, 4.4, '028-86935555', NULL, '[\"小吃\", \"老字号\", \"平价\"]', 1, '2026-09-01 11:00:00');

-- ----------------------------
-- Table structure for review
-- ----------------------------
DROP TABLE IF EXISTS `review`;
CREATE TABLE `review`  (
  `review_id` int NOT NULL AUTO_INCREMENT COMMENT '评价ID',
  `user_id` int NOT NULL COMMENT '用户ID',
  `item_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '评价对象类型：attraction/hotel/restaurant/route',
  `item_id` int NOT NULL COMMENT '对象ID',
  `rating` decimal(3, 1) NULL DEFAULT 5.0 COMMENT '评分：0.0-5.0',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '评价内容',
  `status` tinyint NULL DEFAULT 0 COMMENT '审核状态：0待审核 1通过 2拒绝',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
  PRIMARY KEY (`review_id`) USING BTREE,
  UNIQUE INDEX `uk_user_review`(`user_id` ASC, `item_type` ASC, `item_id` ASC) USING BTREE,
  INDEX `idx_review_item`(`item_type` ASC, `item_id` ASC) USING BTREE,
  INDEX `fk_review_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_review_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '评价表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of review
-- ----------------------------
INSERT INTO `review` VALUES (1, 2, 'attraction', 3, 5.0, '兵马俑太震撼了，一生必去一次！', 1, '2026-09-01 14:20:20');
INSERT INTO `review` VALUES (2, 3, 'attraction', 7, 4.5, '西湖免费开放，景色四季皆美。', 1, '2026-09-01 14:20:20');

-- ----------------------------
-- Table structure for route_attraction
-- ----------------------------
DROP TABLE IF EXISTS `route_attraction`;
CREATE TABLE `route_attraction`  (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '关联ID',
  `route_id` int NOT NULL COMMENT '路线ID',
  `attraction_id` int NOT NULL COMMENT '景点ID',
  `visit_order` int NULL DEFAULT 1 COMMENT '游览顺序',
  `day_number` int NULL DEFAULT 1 COMMENT '第几天',
  `duration` decimal(5, 1) NULL DEFAULT 2.0 COMMENT '停留时长（小时）',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_route_attraction`(`route_id` ASC, `attraction_id` ASC, `day_number` ASC) USING BTREE,
  INDEX `fk_ra_route`(`route_id` ASC) USING BTREE,
  INDEX `fk_ra_attraction`(`attraction_id` ASC) USING BTREE,
  CONSTRAINT `fk_ra_attraction` FOREIGN KEY (`attraction_id`) REFERENCES `attraction` (`attraction_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_ra_route` FOREIGN KEY (`route_id`) REFERENCES `travel_route` (`route_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 15 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '路线景点关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of route_attraction
-- ----------------------------
INSERT INTO `route_attraction` VALUES (1, 1, 1, 1, 1, 4.0);
INSERT INTO `route_attraction` VALUES (2, 1, 2, 1, 2, 5.0);
INSERT INTO `route_attraction` VALUES (3, 2, 3, 1, 1, 4.0);
INSERT INTO `route_attraction` VALUES (4, 2, 11, 2, 1, 2.5);
INSERT INTO `route_attraction` VALUES (5, 2, 4, 1, 2, 3.0);
INSERT INTO `route_attraction` VALUES (7, 4, 5, 1, 1, 3.0);
INSERT INTO `route_attraction` VALUES (8, 4, 6, 2, 1, 2.0);
INSERT INTO `route_attraction` VALUES (9, 5, 3, 1, 1, 3.0);
INSERT INTO `route_attraction` VALUES (10, 5, 4, 2, 1, 2.0);
INSERT INTO `route_attraction` VALUES (11, 5, 11, 3, 1, 2.5);
INSERT INTO `route_attraction` VALUES (12, 5, 322, 1, 2, 3.0);
INSERT INTO `route_attraction` VALUES (13, 5, 321, 2, 2, 2.0);
INSERT INTO `route_attraction` VALUES (14, 5, 329, 3, 2, 2.5);

-- ----------------------------
-- Table structure for system_config
-- ----------------------------
DROP TABLE IF EXISTS `system_config`;
CREATE TABLE `system_config`  (
  `config_id` int NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `config_key` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '配置键',
  `config_value` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '配置值',
  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '配置描述',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`config_id`) USING BTREE,
  UNIQUE INDEX `uk_config_key`(`config_key` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 10 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of system_config
-- ----------------------------
INSERT INTO `system_config` VALUES (1, 'llm_model', 'qwen2.5:7b', '大语言模型名称（Ollama模型标签）', '2026-09-01 10:50:22');
INSERT INTO `system_config` VALUES (2, 'llm_temperature', '0.7', 'LLM温度参数', '2026-09-01 10:50:22');
INSERT INTO `system_config` VALUES (3, 'llm_max_tokens', '2048', 'LLM最大生成token数', '2026-09-01 10:50:22');
INSERT INTO `system_config` VALUES (4, 'recommend_top_k', '10', '推荐候选集大小', '2026-09-01 10:50:22');
INSERT INTO `system_config` VALUES (5, 'agent_max_turns', '5', 'Agent最大对话轮数', '2026-09-01 10:50:22');
INSERT INTO `system_config` VALUES (6, 'cf_similarity_threshold', '0.5', '协同过滤相似度阈值', '2026-09-01 10:50:22');
INSERT INTO `system_config` VALUES (7, 'order_expire_minutes', '30', '订单支付超时时间（分钟）', '2026-09-01 10:50:22');
INSERT INTO `system_config` VALUES (8, 'llm_api_url', 'http://localhost:11434', 'LLM服务地址（Ollama默认端口11434）', '2026-09-01 10:50:22');
INSERT INTO `system_config` VALUES (9, 'llm_provider', 'ollama', 'LLM服务提供方：ollama/openai-compatible', '2026-09-01 10:50:22');
INSERT INTO `system_config` VALUES (10, 'login_expire_hours', '72', '登录 Token 有效期（小时），修改后新登录生效', '2026-09-01 10:50:22');
INSERT INTO `system_config` VALUES (11, 'register_enabled', 'true', '是否开放用户注册：true/false', '2026-09-01 10:50:22');
INSERT INTO `system_config` VALUES (12, 'site_name', '智慧旅游推荐系统', '系统名称', '2026-09-01 10:50:22');

-- ----------------------------
-- Table structure for system_log
-- ----------------------------
DROP TABLE IF EXISTS `system_log`;
CREATE TABLE `system_log`  (
  `log_id` int NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `user_id` int NULL DEFAULT NULL COMMENT '操作用户ID',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作用户名',
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '角色：user/admin/super',
  `operation` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作内容',
  `method` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '请求方法',
  `uri` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '请求URI',
  `module` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '业务模块',
  `action` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作类型',
  `params` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '请求参数',
  `duration_ms` int NULL DEFAULT NULL COMMENT '耗时（毫秒）',
  `status_code` tinyint NULL DEFAULT 1 COMMENT '结果：1成功 0失败',
  `error_message` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '失败原因',
  `ip` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'IP地址',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`log_id`) USING BTREE,
  INDEX `idx_log_user`(`user_id` ASC) USING BTREE,
  INDEX `idx_log_time`(`create_time` ASC) USING BTREE,
  INDEX `idx_log_module`(`module` ASC) USING BTREE,
  INDEX `idx_log_action`(`action` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统行为日志表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of system_log
-- ----------------------------

-- ----------------------------
-- Table structure for travel_news
-- ----------------------------
DROP TABLE IF EXISTS `travel_news`;
CREATE TABLE `travel_news`  (
  `news_id` int NOT NULL AUTO_INCREMENT COMMENT '资讯ID',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '资讯标题',
  `summary` varchar(300) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '摘要',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '资讯内容（富文本）',
  `cover_image` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '封面图片',
  `destination_id` int NULL DEFAULT NULL COMMENT '关联目的地ID',
  `tags` json NULL COMMENT '标签',
  `view_count` int NULL DEFAULT 0 COMMENT '浏览次数',
  `status` tinyint NULL DEFAULT 1 COMMENT '状态：0下架 1发布',
  `admin_id` int NULL DEFAULT NULL COMMENT '发布管理员ID',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`news_id`) USING BTREE,
  INDEX `idx_news_status`(`status` ASC) USING BTREE,
  INDEX `idx_news_destination`(`destination_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '旅游资讯表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of travel_news
-- ----------------------------
INSERT INTO `travel_news` VALUES (1, '2026中秋国庆双节出行预测：热门目的地TOP10出炉', '多家旅游平台联合发布双节出行预测报告，北京、西安、成都、杭州、三亚预计仍是国内最热门的五大目的地，文化深度游与滨海度假游热度最高。', '随着中秋与国庆双节临近，多家在线旅游平台联合发布《2026双节出行趋势预测报告》。报告显示，文化类景区搜索量同比增长42%，博物馆预约难度持续攀升；滨海度假目的地中，三亚酒店预订量已超去年同期。<br/><br/>报告预测，北京故宫、西安兵马俑、成都熊猫基地、杭州西湖、三亚亚龙湾将成为双节期间人气最高的五大景区。平台建议游客错峰出行，优先选择上午或傍晚时段入园，并提前3-7天完成门票预约。<br/><br/>此外，铁路部门将在双节期间增开夜间高铁，覆盖北京-西安、成都-重庆等热门线路，为游客提供更多出行选择。', NULL, NULL, '[\"出行攻略\", \"热点\", \"双节\"]', 1250, 1, 1, '2026-09-01 11:00:00', '2026-09-01 11:00:00');
INSERT INTO `travel_news` VALUES (2, '博物馆游持续升温，年轻人爱上\"深度文化游\"', '今年暑期以来，全国重点博物馆预约量同比增长超六成，18-30岁游客占比首次过半，文创产品与研学活动成为吸引年轻游客的关键。', '暑期以来，全国重点博物馆持续\"一票难求\"。数据显示，博物馆类景区预约量同比增长超60%，其中18-30岁游客占比首次超过50%。<br/><br/>多家博物馆推出夜场参观、AR导览与沉浸式研学课程，让文物\"活\"起来。故宫博物院、秦始皇兵马俑博物馆、三星堆博物馆位列人气榜前三。<br/><br/>业内专家表示，博物馆游的升温反映了旅游消费从\"打卡观光\"向\"深度文化体验\"的转变，建议游客关注博物馆官方公众号提前预约。', NULL, NULL, '[\"文化\", \"博物馆\", \"研学\"]', 980, 1, 1, '2026-09-01 11:10:00', '2026-09-01 11:10:00');
INSERT INTO `travel_news` VALUES (3, '三亚免税购物季开启，海岛度假正当时', '三亚国际免税城推出双节免税购物季活动，叠加离岛免税政策优惠，购物、度假一站式体验拉动海岛旅游热度，亚龙湾酒店预订量环比增长35%。', '9月起，三亚国际免税城正式启动\"双节免税购物季\"，化妆品、腕表、首饰等品类推出满减与会员积分翻倍活动，叠加离岛免税每年10万元额度政策，吸引大量游客\"购物+度假\"一站打卡。<br/><br/>受活动带动，亚龙湾、海棠湾一带高端度假酒店预订量环比增长35%。亚龙湾迎宾馆、蜈支洲岛等滨海度假产品成为热门之选。<br/><br/>温馨提示：购买免税品需携带离岛机票/车票信息，请提前规划购物时间，避开双节高峰。', NULL, 5, '[\"海岛\", \"免税购物\", \"三亚\"]', 861, 1, 1, '2026-09-01 11:20:00', '2026-09-01 14:40:53');
INSERT INTO `travel_news` VALUES (4, '西湖夜游线路焕新升级，灵隐飞来峰推出禅意研学', '杭州推出\"夜画西湖\"主题游船与灵隐寺禅意研学线路，游客可乘船赏音乐喷泉、体验宋式点茶，深度感受宋韵文化。', '杭州市文化广电旅游局近日发布秋季旅游新产品：\"夜画西湖\"主题游船每晚三班，串联断桥、雷峰塔、三潭印月等景点，配合灯光秀与现场古琴表演。<br/><br/>灵隐寺-飞来峰景区同步推出\"禅意研学\"半日营，游客可参与抄经、宋式点茶、香篆制作等体验项目，感受千年古刹的禅意生活。<br/><br/>秋季是杭州最佳旅游季节，桂花飘香、气候宜人，建议安排2-3天深度游览西湖周边。', NULL, 4, '[\"杭州\", \"夜游\", \"宋韵文化\"]', 721, 1, 1, '2026-09-01 11:30:00', '2026-09-01 16:20:33');

-- ----------------------------
-- Table structure for travel_note
-- ----------------------------
DROP TABLE IF EXISTS `travel_note`;
CREATE TABLE `travel_note`  (
  `note_id` int NOT NULL AUTO_INCREMENT COMMENT '游记ID',
  `user_id` int NOT NULL COMMENT '用户ID',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '游记标题',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '游记内容（富文本）',
  `destination_id` int NULL DEFAULT NULL COMMENT '目的地ID',
  `cover_image` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '封面图片',
  `tags` json NULL COMMENT '标签',
  `view_count` int NULL DEFAULT 0 COMMENT '浏览次数',
  `like_count` int NULL DEFAULT 0 COMMENT '点赞数',
  `status` tinyint NULL DEFAULT 0 COMMENT '状态：0草稿 1发布',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`note_id`) USING BTREE,
  INDEX `fk_note_user`(`user_id` ASC) USING BTREE,
  INDEX `fk_note_destination`(`destination_id` ASC) USING BTREE,
  INDEX `idx_note_status`(`status` ASC) USING BTREE,
  CONSTRAINT `fk_note_destination` FOREIGN KEY (`destination_id`) REFERENCES `destination` (`destination_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_note_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '游记表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of travel_note
-- ----------------------------
INSERT INTO `travel_note` VALUES (1, 1, '成都两日美食之旅', '第一天：熊猫基地+春熙路火锅；第二天：都江堰+钟水饺。', 3, NULL, '[\"成都\", \"美食\"]', 2, 0, 1, '2026-09-01 16:01:05', '2026-09-01 16:02:14');

-- ----------------------------
-- Table structure for travel_route
-- ----------------------------
DROP TABLE IF EXISTS `travel_route`;
CREATE TABLE `travel_route`  (
  `route_id` int NOT NULL AUTO_INCREMENT COMMENT '路线ID',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '路线标题',
  `destination_id` int NULL DEFAULT NULL COMMENT '目的地ID',
  `user_id` int NULL DEFAULT NULL COMMENT '创建用户ID',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '路线描述',
  `days` int NULL DEFAULT 1 COMMENT '行程天数',
  `total_cost` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '预估总费用',
  `difficulty` tinyint NULL DEFAULT 1 COMMENT '难度：1轻松 2适中 3挑战',
  `version` int NULL DEFAULT 1 COMMENT '版本号（Agent修改追溯）',
  `status` tinyint NULL DEFAULT 0 COMMENT '状态：0草稿 1发布',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`route_id`) USING BTREE,
  INDEX `fk_route_destination`(`destination_id` ASC) USING BTREE,
  INDEX `fk_route_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_route_destination` FOREIGN KEY (`destination_id`) REFERENCES `destination` (`destination_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_route_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '旅游路线表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of travel_route
-- ----------------------------
INSERT INTO `travel_route` VALUES (1, '北京经典2日游：紫禁城与万里长城', 1, NULL, '第一天上午游览故宫博物院，感受皇家宫殿的恢弘气魄，下午前往八达岭长城，登高远眺燕山秋色，适合首次到访北京的家庭与情侣。', 2, 780.00, 2, 1, 1, '2026-09-01 11:00:00', '2026-09-01 11:00:00');
INSERT INTO `travel_route` VALUES (2, '西安历史文化2日游：梦回大唐', 2, NULL, '第一日上午参观秦始皇兵马俑博物馆，下午登大雁塔，晚上逛大唐不夜城赏夜景；节奏适中，历史文化爱好者首选。', 2, 320.00, 1, 1, 1, '2026-09-01 11:00:00', '2026-09-01 11:00:00');
INSERT INTO `travel_route` VALUES (4, '成都2日游 · AI 智能定制', 3, 1, '由 AI 智能体根据偏好「熊猫」自动规划的2日行程（门票合计约 135.00 元/人，不含住宿与交通），可自行调整。', 2, 135.00, 1, 1, 0, '2026-09-01 14:34:46', '2026-09-01 14:34:46');
INSERT INTO `travel_route` VALUES (5, '西安2日游 · AI 智能定制', 2, 1, '由 AI 智能体根据偏好「自然风光,历史古迹」自动规划的2日行程（门票合计约 170.00 元/人，不含住宿与交通），可自行调整。', 2, 170.00, 1, 1, 1, '2026-09-01 16:01:09', '2026-09-01 16:01:09');

-- ----------------------------
-- Table structure for user
-- ----------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user`  (
  `user_id` int NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户名',
  `password` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '密码（BCrypt加密存储）',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮箱',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '手机号',
  `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '/static/avatar/default.png' COMMENT '头像URL',
  `gender` tinyint NULL DEFAULT 2 COMMENT '性别：0女 1男 2保密',
  `status` tinyint NULL DEFAULT 1 COMMENT '状态：0禁用 1启用',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`user_id`) USING BTREE,
  UNIQUE INDEX `uk_username`(`username` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of user
-- ----------------------------
INSERT INTO `user` VALUES (1, 'test', '$2a$10$VF4v7zsYalV0ac7DuxhTt.oV/24aBwvqdVRMhlGu3D6IG0xKydEy2', 'test@example.com', '13800000001', '/static/avatar/default.png', 1, 1, '2026-09-01 11:00:00', '2026-09-01 13:52:55');
INSERT INTO `user` VALUES (2, 'wanderer', '$2a$10$VF4v7zsYalV0ac7DuxhTt.oV/24aBwvqdVRMhlGu3D6IG0xKydEy2', 'wanderer@example.com', '13800000002', '/static/avatar/default.png', 1, 1, '2026-09-01 14:20:20', '2026-09-01 14:20:20');
INSERT INTO `user` VALUES (3, 'family', '$2a$10$VF4v7zsYalV0ac7DuxhTt.oV/24aBwvqdVRMhlGu3D6IG0xKydEy2', 'family@example.com', '13800000003', '/static/avatar/default.png', 0, 1, '2026-09-01 14:20:20', '2026-09-01 14:20:20');

-- ----------------------------
-- Table structure for user_behavior
-- ----------------------------
DROP TABLE IF EXISTS `user_behavior`;
CREATE TABLE `user_behavior`  (
  `behavior_id` int NOT NULL AUTO_INCREMENT COMMENT '行为ID',
  `user_id` int NOT NULL COMMENT '用户ID',
  `item_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '行为对象类型：attraction/hotel/restaurant/route/note',
  `item_id` int NOT NULL COMMENT '对象ID',
  `action_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '行为类型：view/favorite/rate/share/click',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '行为时间',
  PRIMARY KEY (`behavior_id`) USING BTREE,
  UNIQUE INDEX `uk_user_item_action`(`user_id` ASC, `item_type` ASC, `item_id` ASC, `action_type` ASC) USING BTREE,
  INDEX `idx_behavior_user`(`user_id` ASC) USING BTREE,
  INDEX `idx_behavior_item`(`item_type` ASC, `item_id` ASC) USING BTREE,
  CONSTRAINT `fk_behavior_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 37 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户行为记录表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of user_behavior
-- ----------------------------
INSERT INTO `user_behavior` VALUES (1, 1, 'attraction', 1, 'favorite', '2026-08-29 14:37:37');
INSERT INTO `user_behavior` VALUES (2, 1, 'attraction', 1, 'rate', '2026-08-26 14:37:37');
INSERT INTO `user_behavior` VALUES (3, 1, 'route', 1, 'view', '2026-08-31 14:37:37');
INSERT INTO `user_behavior` VALUES (4, 2, 'attraction', 1, 'view', '2026-08-30 14:37:37');
INSERT INTO `user_behavior` VALUES (5, 2, 'attraction', 2, 'view', '2026-08-28 14:37:37');
INSERT INTO `user_behavior` VALUES (6, 2, 'attraction', 3, 'view', '2026-08-30 14:37:37');
INSERT INTO `user_behavior` VALUES (7, 2, 'attraction', 2, 'favorite', '2026-08-27 14:37:37');
INSERT INTO `user_behavior` VALUES (8, 2, 'attraction', 3, 'rate', '2026-08-27 14:37:37');
INSERT INTO `user_behavior` VALUES (9, 3, 'attraction', 5, 'view', '2026-08-30 14:37:37');
INSERT INTO `user_behavior` VALUES (10, 3, 'attraction', 7, 'view', '2026-08-29 14:37:37');
INSERT INTO `user_behavior` VALUES (11, 3, 'attraction', 9, 'view', '2026-08-30 14:37:37');
INSERT INTO `user_behavior` VALUES (12, 3, 'attraction', 5, 'favorite', '2026-08-26 14:37:37');
INSERT INTO `user_behavior` VALUES (13, 3, 'attraction', 7, 'rate', '2026-08-28 14:37:37');
INSERT INTO `user_behavior` VALUES (14, 1, 'restaurant', 2, 'view', '2026-09-01 14:40:46');
INSERT INTO `user_behavior` VALUES (15, 1, 'attraction', 15, 'view', '2026-09-01 15:12:24');
INSERT INTO `user_behavior` VALUES (17, 1, 'attraction', 1, 'want', '2026-09-01 15:24:44');
INSERT INTO `user_behavior` VALUES (19, 1, 'route', 2, 'view', '2026-09-01 15:42:37');
INSERT INTO `user_behavior` VALUES (23, 1, 'route', 5, 'view', '2026-09-01 16:01:24');
INSERT INTO `user_behavior` VALUES (24, 1, 'attraction', 3, 'view', '2026-09-01 16:01:39');
INSERT INTO `user_behavior` VALUES (28, 1, 'attraction', 357, 'view', '2026-09-01 16:05:16');
INSERT INTO `user_behavior` VALUES (35, 1, 'attraction', 173, 'view', '2026-09-01 16:19:02');

-- ----------------------------
-- Table structure for user_favorite
-- ----------------------------
DROP TABLE IF EXISTS `user_favorite`;
CREATE TABLE `user_favorite`  (
  `favorite_id` int NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
  `user_id` int NOT NULL COMMENT '用户ID',
  `item_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '收藏对象类型：attraction/hotel/restaurant/route/note',
  `item_id` int NOT NULL COMMENT '对象ID',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (`favorite_id`) USING BTREE,
  UNIQUE INDEX `uk_favorite_unique`(`user_id` ASC, `item_type` ASC, `item_id` ASC) USING BTREE,
  INDEX `idx_favorite_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_favorite_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户收藏表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of user_favorite
-- ----------------------------

-- ----------------------------
-- Table structure for user_preference
-- ----------------------------
DROP TABLE IF EXISTS `user_preference`;
CREATE TABLE `user_preference`  (
  `preference_id` int NOT NULL AUTO_INCREMENT COMMENT '偏好ID',
  `user_id` int NOT NULL COMMENT '用户ID',
  `preferred_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '偏好旅游类型',
  `budget_level` tinyint NULL DEFAULT 2 COMMENT '消费水平：1低 2中 3高',
  `travel_style` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '出行方式',
  `preferred_season` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '偏好季节',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`preference_id`) USING BTREE,
  UNIQUE INDEX `uk_preference_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_preference_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户偏好表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of user_preference
-- ----------------------------
INSERT INTO `user_preference` VALUES (1, 1, '自然风光,历史古迹', 2, '自由行', '秋季', '2026-09-01 11:00:00');
INSERT INTO `user_preference` VALUES (2, 2, '历史古迹', 2, '自由行', '秋季', '2026-09-01 14:20:20');
INSERT INTO `user_preference` VALUES (3, 3, '自然风光,亲子', 3, '自驾游', '夏季', '2026-09-01 14:20:20');

SET FOREIGN_KEY_CHECKS = 1;
