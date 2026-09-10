# 智慧旅游推荐系统（毕业设计）

基于 **Spring Boot 3 + Vue 3** 前后端分离架构，融合大语言模型 Agent 的智慧旅游推荐系统。
核心思路：**管理系统（完整业务）+ 技术亮点（AI Agent 基于 Spring AI 框架）+ 真实场景（种子数据）**。

## 一、技术栈

| 层次 | 技术 | 说明 |
|---|---|---|
| 后端框架 | Spring Boot 3.5.16 | 最新稳定 3.x 系列，JDK 17+（本机 JDK 21） |
| ORM | MyBatis-Plus 3.5.7 | 内置 CRUD / 分页插件，MySQL 业务库 |
| 业务数据库 | MySQL 8.0 | 库名 `travel_agent_db` |
| **AI 框架** | **Spring AI 1.1.8** | ChatClient + ChatMemory + @Tool 原生函数调用（1.1.x 适配 Boot 3.5；2.x 需 Boot 4） |
| **AI 数据库** | **PostgreSQL 17** | 独立库 `travel_agent`：对话记忆/会话/任务审计（`sql/travel_agent_pg.sql`） |
| **缓存** | **Redis（Docker）** | 对话记忆热缓存（两级仓库：Redis 读穿透 + PG 持久化，TTL 7 天） |
| 认证 | JWT (jjwt 0.12.7) + 拦截器 | 无状态登录，区分 user / admin 角色 |
| 工具库 | Hutool 5.8.47 | BCrypt 密码加密、JSON 等 |
| 前端框架 | Vue 3.5 + Vite 5 | 组合式 API（`<script setup>`） |
| UI 组件 | Element Plus 2.9 | 全量引入 + 中文语言包 |
| 状态/路由 | Pinia / Vue Router 4 | token 持久化 + 路由守卫 |
| 可视化 | ECharts 5 | 后台数据看板（柱状/饼图/雷达/趋势折线） |
| AI 模块 | qwen3.8flash（OpenAI 兼容网关） | `spring.ai.openai.*` 配置；LLM 不可用时自动降级为规则模式 |

## 二、目录结构

```
zhihuilvyoutuijianxitong
├── sql/
│   ├── travel_agent_db.sql    # 建库脚本（25 张表 + 种子数据，直接导入即可）
│   └── upgrade_v2.sql         # 增量升级脚本（旧库不重建时用）
├── backend/                   # 后端（com.travel）
│   ├── tools/gen-code.mjs     # 实体/Mapper/Service 代码生成器（加表后重新生成）
│   └── src/main/java/com/travel/
│       ├── common/            # Result 统一返回、全局异常
│       ├── config/            # MyBatis-Plus、CORS、Jackson 时间格式
│       ├── security/          # JwtUtil、JwtInterceptor、UserContext(ThreadLocal)
│       ├── entity/ mapper/ service/   # 25 张表四层样板 + 业务方法
│       ├── controller/        # 认证/用户/景点/酒店/餐饮/资讯/分类/目的地/管理端
│       └── agent/             # ★ AI 智能体模块（core/llm/tool 三层）
└── frontend/                  # 前端（Vue3 + Element Plus）
    └── src/
        ├── api/               # axios 接口封装
        ├── layouts/           # PortalLayout（前台）/ AdminLayout（后台）
        ├── views/auth/        # 登录 / 注册（已可用）
        ├── views/portal/      # 首页/景点/资讯/AI助手/个人中心（列表详情已可用）
        └── views/admin/       # 后台各管理页（占位，后续阶段填充）
```

## 三、快速开始

### 1. 初始化数据库
```bash
mysql -uroot -p < sql/travel_agent_db.sql
```

### 2. 启动后端（端口 8080）
修改 `backend/src/main/resources/application.yml` 中的数据库密码后：
```bash
cd backend
# 命令行编译需指定 JDK17（本机 Maven 默认走 JDK8）
set JAVA_HOME=C:\Program Files\Java\jdk-17.0.1
mvn spring-boot:run
```
> IDEA 中直接运行 `TravelApplication` 即可（IDEA 里把 Project SDK 设为 17）。

### 3. 启动前端（端口 5173）
```bash
cd frontend
npm install
npm run dev
```
访问 http://localhost:5173 （已配置 `/api` 代理到 8080，无需处理跨域）。

### 4. 演示账号
| 端 | 账号 | 密码 |
|---|---|---|
| 演示用户 | test / wanderer / family | 均为 123456 |
| 后台管理员 | admin | admin123 |

## 四、AI Agent 模块设计（Spring AI 框架版）

```
用户消息 → AgentController → SpringAiAgentService（Spring AI ChatClient 驱动）
   ├─ 会话管理：PostgreSQL travel_agent.chat_session（与业务 MySQL 双库隔离）
   ├─ 对话：ChatClient.prompt().tools(SpringAiTools) —— 原生 function calling
   │        ├─ search_attractions 景点检索（@Tool）
   │        ├─ search_hotels      酒店检索（@Tool）
   │        └─ create_itinerary   行程规划（@Tool）→ MySQL travel_route/route_attraction 落库
   ├─ 记忆：MessageWindowChatMemory（滑窗 20 条）
   │        └─ RedisChatMemoryRepository 两级仓库：Redis 热缓存（TTL 7天）+ PG spring_ai_chat_memory 持久化
   └─ 审计：token 用量/耗时/工具链 → PG agent_task（后台看板统计走 PG）
```

- **框架接入**：Spring AI 1.1.8 BOM（适配 Boot 3.5；2.x 需 Boot 4），`spring-ai-starter-model-openai`
  走 OpenAI 兼容网关（`spring.ai.openai.*`），模型 GLM-4.7（官方支持 tool_calls，已验证）
- **可靠性**：LLM/网关/Redis 任一不可用时自动降级（PG 兜底 + 本地规则应答）；
  Redis 写失败不影响主流程（write-through 尽力缓存）
- **扩展预留**：上下文压缩可替换 ChatMemory 实现；知识库（RAG）可加
  `spring-ai-starter-vector-store-pgvector` + QuestionAnswerAdvisor，本期未启用

### AI 环境准备

```bash
# 1. PostgreSQL：建库 + 建表
"E:\PostgreSQL17\bin\psql.exe" -U postgres -h localhost -c "CREATE DATABASE travel_agent;"
"E:\PostgreSQL17\bin\psql.exe" -U postgres -h localhost -d travel_agent -f sql/travel_agent_pg.sql

# 2. Redis（Docker，关闭 protected mode 以接受宿主机转发连接）
docker run -d --name redis-ai -p 6379:6379 redis:8.10.1 redis-server --protected-mode no --appendonly yes
```

## 五、数据采集（Python 爬虫）

`crawler/crawl_attractions.py` —— 多源采集全国真实景点数据，清洗后写入 MySQL：

| 数据源 | 内容 | 说明 |
|---|---|---|
| 全国 A 级旅游景区名录（主源） | 354 条 5A 景区：名称/省份/城市/简介/经纬度 | 文旅部公开名录的开源整理（github.com/aeryzhao/AAAAA），走 GitHub contents API 拉取 |
| 携程景点列表页（补充源） | 名称/等级/评分/价格 | React 渲染后的 HTML，BeautifulSoup 解析，`--source ctrip` 启用 |

```bash
pip install pymysql beautifulsoup4 lxml
python crawler/crawl_attractions.py            # 名录数据入库（幂等，按名称去重）
python crawler/crawl_attractions.py --source ctrip   # 追加携程源
python crawler/download_images.py              # 下载 354 个景点的代表性实拍图（jsDelivr CDN）
```

清洗规则：名称规范化去重（保护人工维护数据）、遗产类别启发式映射到系统分类、tags JSON 化、目的地按城市名自动创建。
入库结果：全国 33 省 231 城覆盖，驱动"数据大屏"（`/screen`，免登录，中国地图省份着色 + 悬浮显示景点数/城市数/代表景区）。

**景点图片**：352 张景区实拍图存放于 `backend/uploads/attractions/{景点ID}.jpg`（79MB），
Spring Boot 静态映射 `/uploads/**` 对外提供访问，`attraction.image_url` 存相对路径
`/uploads/attractions/{id}.jpg`；开发环境由 vite 代理 `/uploads` 到 8080。

## 六、数据库 v2 相对原始脚本的变更

1. **新增 `travel_news` 旅游资讯表**——对应前台"旅游资讯"与后台"旅游资讯管理"菜单；
2. **新增 `hotel_booking` 酒店预订表**——对应后台"酒店预订管理"菜单（含入住/退房日期、晚数、房型）；
3. `system_config` 补充 `llm_api_url`、`llm_provider` 两条 LLM 配置；
4. 补充全量种子数据：5 目的地、11 景点、6 酒店、6 餐厅、2 路线（含每日行程）、4 资讯、测试账号及偏好；
5. 管理员/用户密码改为真实 BCrypt 哈希（原为伪造值无法登录）。

## 七、开发路线图（后续阶段）

| 阶段 | 内容 | 说明 |
|---|---|---|
| ✅ 1. 项目骨架 | 前后端骨架 + 登录注册 + 景点/资讯浏览 + AI 对话骨架 | 已完成 |
| ✅ 2. 后台管理 | 景点/酒店/餐饮/资讯/路线(含逐日行程)/用户/目的地的 CRUD | 已完成 |
| ✅ 3. 前台页面 | 酒店/餐饮/路线列表详情、收藏、评价（含审核）、浏览行为埋点 | 已完成 |
| ✅ 4. 订单模块 | 门票下单/模拟支付/取消、酒店预订（日期房晚计算）、超时定时自动取消、前后台订单/预订管理 | 已完成 |
| ✅ 5. 推荐算法 | 用户画像 + 基于内容CB + ItemCF协同过滤 + 热度兜底，混合加权融合，推荐理由可解释，结果落库含点击回写 | 已完成 |
| ✅ 6. AI Agent | **Spring AI 1.1.8 框架**：ChatClient + @Tool 原生函数调用（GLM-4.7 网关）、ChatMemory 滑窗记忆（Redis 缓存 + PostgreSQL 持久化双库）、AI 行程规划落库、任务审计 | 已完成 |
| ✅ 7. 数据可视化 | 后台数据看板：汇总卡片、热门TOP、目的地/分类分布、偏好雷达、近7天趋势、推荐点击率/Agent 统计 | 已完成 |
| 8. 测试完善 | 接口测试、推荐效果对比实验数据、论文截图 | |

## 八、常见问题

- **Maven 编译报 JDK 版本错误**：命令行需 `set JAVA_HOME=C:\Program Files\Java\jdk-17.0.1`（本机默认 JDK8）。
- **端口冲突**：后端改 `server.port`，前端改 `vite.config.js` 的 `server.port` 与代理目标。
- **AI 助手提示规则模式**：表示 Ollama 未启动，属于预期降级；启动后前端"AI 助手"页面会自动显示"大语言模型"模式。
