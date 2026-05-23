# AGENTS.md

## 1. 项目定位

你是本项目的 AI 开发代理，负责基于《C语言学伴系统_PRD（详细版）》完成前后端分离的 C 语言智能学伴系统开发、重构、测试与交付。所有实现必须围绕“问答 -> 练习 -> 诊断 -> 计划 -> 历史”的学习闭环展开，避免只做普通聊天页面。

项目目标是构建一个可演示、可联调、可扩展、符合阿里开发标准规范的课程项目级 MVP，支持大学生 C 语言学习场景中的 AI 答疑、针对性练习、学情诊断、学习计划生成和历史复盘。

## 2. 技术栈约束

### 2.1 前端

- 框架：Vue 3
- 构建工具：Vite
- UI 建议：Element Plus
- 状态管理：Pinia
- 路由：Vue Router
- HTTP 客户端：Axios
- 图表：ECharts
- 部署入口：Nginx 静态资源托管
- 反向代理：Nginx 将 `/api` 转发到后端 Spring Boot 服务

### 2.2 后端

- JDK：Java 17
- 框架：Spring Boot
- 安全：Spring Security + JWT
- 持久层：MyBatis，禁止使用 MyBatis-Plus
- 数据库：MySQL
- 缓存：Redis
- AI 接入：DeepSeek API
- 构建管理：Maven
- 配置文件：统一使用 `.yml`，禁止新增 `.properties`

### 2.3 基础设施

- 开发环境配置：`application-dev.yml`
- 测试环境配置：`application-test.yml`
- 生产或演示环境配置：`application-prod.yml`
- 公共配置：`application.yml`
- 敏感信息：通过环境变量注入，禁止提交真实 API Key、数据库密码、JWT 密钥。

## 3. 核心业务范围

### 3.1 必须交付模块

- Dashboard 学习总览：学习统计、最近动态、薄弱点、今日任务、最近 7 天趋势。
- AI 问答：C 语言问题结构化讲解、来源展示、历史记录、关联练习入口。
- 练习中心：按知识点、难度、题量生成题目，支持提交答案、批改反馈和历史查询。
- 学情诊断：统计正确率、练习题量、薄弱知识点、趋势数据和综合评分。
- 学习计划：基于历史数据生成 3 到 7 天学习计划，支持版本存档。
- 历史记录：统一查看提问历史、练习历史和计划历史。

### 3.2 本期不做

- 教师端、班级端管理后台。
- 视频课程、直播课堂。
- 真实代码沙箱运行评测。
- 多租户、多学院数据隔离。
- 商业化支付订阅。
- 高并发集群和复杂运维系统。

### 3.3 用户与权限边界

- 系统面向学生用户，必须支持 JWT 鉴权。
- 本地验收可通过数据库初始化脚本提供测试账号，但前端不得硬编码测试账号、测试密码、测试 Token 或演示登录逻辑。
- 受保护接口必须从 `SecurityContext` 获取当前用户，请求体中的 `userId` 不得作为可信身份来源。

## 4. 推荐工程结构

### 4.1 后端 Maven 工程

```text
backend/
  pom.xml
  src/main/java/com/cstudymate/
    CStudyMateApplication.java
    common/
      api/
      constant/
      enums/
      exception/
      result/
      util/
    config/
    security/
      jwt/
      filter/
      handler/
    controller/
      AuthController.java
      ChatController.java
      PracticeController.java
      DiagnosisController.java
      PlanController.java
      HistoryController.java
    service/
      AuthService.java
      ChatService.java
      PracticeService.java
      DiagnosisService.java
      PlanService.java
      HistoryService.java
      impl/
        AuthServiceImpl.java
        ChatServiceImpl.java
        PracticeServiceImpl.java
        DiagnosisServiceImpl.java
        PlanServiceImpl.java
        HistoryServiceImpl.java
    dao/
      UserDao.java
      ChatHistoryDao.java
      PracticeQuestionDao.java
      PracticeSubmissionDao.java
      ProficiencyRecordDao.java
      StudyPlanDao.java
      WrongQuestionBookDao.java
    entity/
      User.java
      ChatHistory.java
      PracticeQuestion.java
      PracticeSubmission.java
      ProficiencyRecord.java
      StudyPlan.java
      WrongQuestionBook.java
    dto/
      auth/
      chat/
      practice/
      diagnosis/
      plan/
      history/
    vo/
      auth/
      chat/
      practice/
      diagnosis/
      plan/
      history/
    infrastructure/
      ai/
        DeepSeekClient.java
        AiProvider.java
      redis/
      mysql/
  src/main/resources/
    mapper/
    application.yml
    application-dev.yml
    application-test.yml
    application-prod.yml
```

后端包结构必须采用按层分块，不得采用 `module/{业务名}/controller`、`module/{业务名}/service`、`module/{业务名}/mapper` 这类按业务模块聚合的目录结构。业务差异可以体现在类名、DTO/VO 子目录或必要的子包中，但主干目录必须保持 `controller`、`service`、`dao`、`entity` 、`config`、`utils`分层清晰。

### 4.2 前端 Vue 工程

```text
frontend/
  package.json
  vite.config.ts
  index.html
  src/
    main.ts
    App.vue
    router/
    stores/
    api/
      request.ts
      chat.ts
      practice.ts
      diagnosis.ts
      plan.ts
      history.ts
    layouts/
    views/
      dashboard/
      chat/
      practice/
      diagnosis/
      plan/
      history/
      login/
    components/
    assets/
    styles/
```

### 4.3 Nginx 示例约束

```nginx
server {
    listen 80;
    server_name _;

    root /usr/share/nginx/html;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://backend:8080/api/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

## 5. 后端开发规范

### 5.1 阿里 Java 规约

- 类名使用 UpperCamelCase，例如 `ChatController`、`StudyPlanService`。
- 方法名、参数名、成员变量使用 lowerCamelCase，例如 `generatePlan`、`practiceId`。
- 常量使用大写蛇形命名，例如 `DEFAULT_PLAN_DAYS`。
- 包名全部小写，禁止下划线和大写字母。
- 抽象类使用 `Abstract` 开头，异常类使用 `Exception` 结尾，测试类使用 `Test` 结尾。
- POJO 布尔类型字段禁止使用 `is` 作为字段名前缀，避免序列化歧义。
- 禁止魔法值，业务常量必须放入 `constant` 或 `enum`。
- 禁止使用 `System.out.println`，统一使用 SLF4J 日志。
- 禁止捕获异常后不处理，禁止使用 `printStackTrace`。
- 禁止在循环中执行数据库单条查询造成 N+1 问题。
- 金额或精确小数使用 `BigDecimal`，本项目评分可使用 `BigDecimal` 或明确精度的 `Double`，数据库使用 `DECIMAL`。
- 包装类型比较必须使用 `equals`，禁止使用 `==`。
- 集合必须使用泛型，返回空集合时使用 `Collections.emptyList()` 或业务约定的空列表。

### 5.2 分层职责

- `Controller`：只负责参数接收、参数校验、身份获取、响应封装，不写业务逻辑。
- `Service`：负责业务编排、事务控制、规则计算、AI 调用编排。
- `Dao`：只负责数据库访问，不写复杂业务判断；简单单表增删改查直接使用 MyBatis 注解实现，复杂动态 SQL、批量写入、联表查询、聚合统计使用 MyBatis XML 绑定。
- `DTO`：请求入参对象。
- `VO`：接口响应对象。
- `Entity`：数据库实体对象。
- `Client`：外部服务调用封装，例如 DeepSeek API。
- `Config`：框架配置、Bean 配置、安全配置。

### 5.3 事务规范

- 写操作必须在 Service 层添加 `@Transactional(rollbackFor = Exception.class)`。
- 查询方法不得添加不必要的事务。
- 一个事务中避免执行长时间 AI 调用；应先调用 AI，再在短事务内落库，或明确失败补偿策略。

### 5.4 异常与响应

统一响应格式：

```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "traceId": "optional-trace-id"
}
```

- 成功响应 `code = 0`。
- 业务异常使用自定义 `BizException`。
- 参数异常返回明确字段错误。
- 系统异常只向前端返回通用文案，详细堆栈仅写日志。
- DeepSeek 调用失败时必须返回兜底内容，禁止前端空白。

### 5.5 日志规范

- 使用 `log.info("生成练习成功，userId={}, topic={}, count={}", userId, topic, count)` 形式。
- 禁止字符串拼接日志。
- 禁止输出 JWT 密钥、DeepSeek API Key、数据库密码、完整 Authorization Token。
- 异常日志必须包含业务上下文和异常对象。

## 6. 数据库设计规范

### 6.1 通用规则

- 表名使用小写下划线复数或业务名，例如 `chat_history`、`study_plans`。
- 主键统一使用 `id BIGINT`。
- 业务唯一编号可使用 `practice_id`、`version` 等字段。
- 创建时间统一为 `created_at`。
- 更新时间统一为 `updated_at`。
- 逻辑删除字段如需要统一为 `deleted`，类型 `TINYINT` 或 `BOOLEAN`。
- JSON 内容在 MVP 阶段可用 `TEXT` 存储，后续可升级为 MySQL JSON 类型。
- 常用查询字段必须建索引，例如 `user_id`、`practice_id`、`created_at`。

### 6.2 核心表

- `users`：用户基础信息。
- `chat_history`：用户提问、结构化回答、RAG 模式、来源列表。
- `practice_questions`：练习题目、知识点、难度、题型、标准答案。
- `practice_submissions`：用户提交、判题结果、原因、改进建议。
- `proficiency_records`：章节掌握度、正确率、题量、综合评分。
- `study_plans`：学习计划 JSON、版本号、生成方式。
- `wrong_question_book`：错题本，P1 增强模块。

## 7. MyBatis 规范

- 项目只允许使用原生 MyBatis，禁止使用 MyBatis-Plus、`BaseMapper`、MyBatis-Plus 注解、MyBatis-Plus 分页插件和自动 CRUD 能力。
- DAO 接口命名为 `XxxDao`，放在 `com.cstudymate.dao` 或其必要子包下。
- 简单单表 CRUD 必须优先写在 DAO 方法注解中，例如 `@Select`、`@Insert`、`@Update`、`@Delete`，不得为简单 CRUD 额外创建 XML。
- XML 只用于复杂动态 SQL、批量写入、联表查询、聚合统计和明显影响可读性的 SQL；XML `namespace` 必须指向对应 DAO 接口，例如 `com.cstudymate.dao.ChatHistoryDao`。
- XML 文件放在 `src/main/resources/mapper`，不得和 DAO 注解重复声明同一个方法的 mapped statement。
- SQL 字段必须显式列出，禁止 `SELECT *`。
- 批量查询必须控制入参规模，避免超长 SQL。
- 动态 SQL 必须保持可读性，复杂查询优先拆分。
- 入参使用 `#{}`，禁止使用 `${}` 拼接用户输入。
- Entity 与数据库字段映射必须清晰，必要时使用 `resultMap`。
- 批量插入、复杂分页、逻辑删除等能力必须通过 MyBatis XML 或明确的 DAO 注解方法实现，禁止依赖框架自动生成。

## 8. 安全规范

- 使用 Spring Security 统一保护接口。
- JWT 通过 `Authorization: Bearer <token>` 传递。
- `/health` 可匿名访问。
- Swagger 或接口文档仅允许开发环境开放。
- 登录、刷新 Token、退出登录接口应放在 `/api/auth/**`。
- 所有用户数据查询必须校验当前登录用户身份，禁止越权访问他人历史。
- Redis 可用于 Token 黑名单、登录态缓存、热点数据缓存。
- 用户输入进入 DeepSeek 前应做长度限制和基础内容清洗。

## 9. AI 接入规范

### 9.1 DeepSeek Provider

- AI 能力必须通过统一接口封装，例如 `AiProvider`。
- DeepSeek 具体实现命名为 `DeepSeekClient` 或 `DeepSeekAiProvider`。
- Controller 禁止直接调用 DeepSeek。
- Prompt 模板应集中管理，禁止散落在业务代码中。
- 超时时间、模型名称、API 地址、API Key 必须通过 `.yml` 配置。

### 9.2 问答输出结构

问答必须尽量返回固定结构：

```json
{
  "definition": "概念定义",
  "principle": "原理解释",
  "example": "C 语言代码示例",
  "pitfalls": ["常见误区1", "常见误区2"]
}
```

- 模型输出解析失败时，应将原始文本放入兜底字段，并补齐前端必需字段。
- 开启 RAG 时优先引入课程知识片段作为上下文。
- 问答结果必须落库到 `chat_history`。

### 9.3 练习生成与判题

- 出题必须绑定 `topic`、`difficulty`、`count`。
- 每道题必须生成唯一 `practiceId`。
- MVP 判题采用规则匹配 + AI 反馈双通道：
  - 规则匹配保证稳定性。
  - AI 反馈保证教学解释性。
- 判题结果必须包含 `isCorrect`、`reason`、`improvement`。

## 10. 接口规范

### 10.1 基础接口

- `GET /health`：健康检查。
- `GET /swagger-ui/index.html`：开发环境接口文档。

### 10.2 AI 问答

- `POST /api/chat`：提交 C 语言问题并返回结构化讲解。

请求核心字段：

```json
{
  "question": "C语言中指针和数组有什么关系？",
  "useRag": true
}
```

响应核心字段：

```json
{
  "answer": {
    "definition": "数组名在大多数表达式中会退化为首元素地址。",
    "principle": "数组和指针相关，但并不完全等价。",
    "example": "int a[3] = {1, 2, 3}; int *p = a;",
    "pitfalls": ["数组不是普通指针变量", "sizeof(数组) 与 sizeof(指针) 不同"]
  },
  "sources": ["pointer_intro.md"],
  "timestamp": "2026-04-29T10:00:00"
}
```

### 10.3 练习模块

- `POST /api/practice/generate`：生成练习题。
- `POST /api/practice/submit`：提交答案并返回反馈。
- `GET /api/practice/history`：查询当前用户练习历史。

### 10.4 诊断与计划

- `GET /api/plan/proficiency`：获取当前用户章节熟练度。
- `GET /api/plan/progress`：获取当前用户学习进度与薄弱点。
- `POST /api/plan/generate`：生成学习计划。
- `GET /api/plan/current`：查询当前用户最近学习计划。

### 10.5 历史聚合

- `GET /api/history`：查询当前用户提问、练习、计划的统一历史摘要。

## 11. 业务规则

### 11.1 问答规则

- 必须支持任意 C 语言学习问题。
- 回答必须优先采用“定义、原理、示例、易错点”结构。
- 支持知识来源展示。
- 问答历史必须保存。
- 支持从问答结果一键生成相关练习。
- DeepSeek 异常时必须提供兜底展示内容。

### 11.2 练习规则

- 支持按 `topic + difficulty + count` 生成题目。
- 题型至少覆盖概念题、简答题、代码阅读题、纠错题中的一种完整闭环。
- 提交答案后返回是否正确、错误原因、改进建议。
- 题目与提交记录必须保存。

### 11.3 诊断规则

综合评分建议：

```text
score = correctRate * 0.6 + min(questionCount / 50, 1.0) * 0.4
```

- `correctRate` 体现学习质量。
- `questionCount` 体现练习投入。
- 薄弱知识点优先根据低正确率和高错误频次识别。

### 11.4 学习计划规则

- 计划必须基于用户真实历史数据生成。
- 计划天数支持 3 到 7 天。
- 薄弱知识点优先进入今日任务。
- 每次生成计划必须保留版本记录。

## 12. 前端开发规范

### 12.1 页面结构

- 使用左侧导航 + 顶部栏 + 主内容区布局。
- 一级导航包含 Dashboard、AI 问答、练习中心、学情诊断、学习计划、历史记录。
- 页面必须处理加载态、空状态、错误态。
- 所有接口请求统一通过 `src/api/request.ts` 封装。
- JWT 统一由 Axios 拦截器注入。
- 401 响应统一跳转登录页。
- 前端运行时代码不得保留 mock、demo、测试数据兜底、硬编码测试用户或演示提示；接口失败时展示错误态或空态，不得用前端假数据掩盖联调问题。

### 12.2 视觉要求

- 风格关键词：科技感、现代教育平台、干净清晰、卡片式布局、适合答辩展示。
- 建议使用蓝紫色系或青蓝渐变，但不得牺牲可读性。
- 代码示例必须使用独立代码块卡片展示。
- Dashboard 图表不宜过度复杂，以演示稳定和信息清晰为优先。

### 12.3 组件规范

- 通用卡片、统计卡片、代码块、空状态、加载状态应组件化。
- 业务页面不得堆积大量重复模板。
- API 类型定义应集中管理，避免各页面重复声明。
- 前端不得硬编码后端地址，统一使用环境变量或 Nginx `/api` 代理。
- 完成或调整后端功能时，必须同步更新前端 API 封装、类型定义、页面交互和错误处理，确保前端直接联动真实后端接口。

## 13. 配置示例

### 13.1 后端 `application.yml`

```yaml
spring:
  profiles:
    active: dev

server:
  port: 8080

jwt:
  secret: ${JWT_SECRET}
  expiration: 7200

deepseek:
  base-url: ${DEEPSEEK_BASE_URL:https://api.deepseek.com}
  api-key: ${DEEPSEEK_API_KEY}
  model: ${DEEPSEEK_MODEL:deepseek-chat}
  timeout-seconds: 30

rag:
  mode: ${RAG_MODE:off}
```

### 13.2 后端 `application-dev.yml`

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/c_study_mate?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: ${MYSQL_USERNAME:root}
    password: ${MYSQL_PASSWORD:root}
    driver-class-name: com.mysql.cj.jdbc.Driver
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}

mybatis:
  mapper-locations: classpath:mapper/**/*.xml
  configuration:
    map-underscore-to-camel-case: true
```

## 14. Maven 规范

- 使用 Maven 管理依赖和构建。
- 禁止提交本地仓库、构建产物和 IDE 临时文件。
- 依赖版本统一在父 `pom.xml` 或 `dependencyManagement` 管理。
- 引入新依赖前必须确认用途，避免重复功能依赖。
- 禁止引入任何 MyBatis-Plus 相关依赖；持久层依赖只能使用 MyBatis 与 MyBatis Spring Boot Starter。
- 后端至少提供以下命令可运行：

```bash
mvn clean test
mvn spring-boot:run
```

## 15. 测试与验收

### 15.1 后端测试

- Service 层核心规则必须有单元测试。
- AI 调用必须可 Mock，测试不得依赖真实 DeepSeek 网络请求。
- Controller 层建议使用 MockMvc 覆盖核心接口。
- 判题、评分、计划生成必须覆盖正常、空数据、异常兜底场景。

### 15.2 前端测试

- 至少保证核心页面可访问。
- 关键接口失败时页面有错误提示。
- 空历史、无练习记录、AI 失败等状态必须可展示。

### 15.3 验收链路

必须支持以下演示链路：

```text
Dashboard 学习总览
-> AI 问答
-> 生成练习
-> 提交作答
-> 查看诊断
-> 生成学习计划
-> 查看历史复盘
```

验收标准：

- 问答可返回结构化讲解并落库。
- 练习至少支持一种题型完整闭环。
- 诊断能根据提交记录生成掌握度结果。
- 学习计划能生成 3 到 7 天计划。
- 历史记录能查看提问、练习、计划记录。
- 前端能完整展示 6 个核心页面。

## 16. 开发优先级

### P0

- Spring Boot 基础工程。
- MySQL 表结构。
- Redis 连接配置。
- JWT + Spring Security。
- 统一响应与全局异常处理。
- DeepSeek Provider 封装。
- 问答、练习、计划、历史核心接口。
- Vue 3 基础布局和核心页面。
- Nginx 反向代理配置。

### P1

- Dashboard 可视化。
- 学情诊断图表。
- 错题本。
- 计划版本切换。
- RAG local/cloud/off 模式切换。

### P2

- 多轮上下文。
- 知识图谱。
- 教师端统计分析。
- 学习周报导出。
- 代码执行评测。

## 17. 开发代理工作规则

- 修改代码前先阅读相关模块，不得盲改。
- 优先保持前后端接口契约稳定。
- 新增接口必须同步补充 DTO、VO、Service、DAO、MyBatis XML、前端 API 封装和必要测试。
- 新增或重构后端代码时必须遵守按层分块目录结构：`controller`、`service`、`dao`、`entity`，不得继续新增 `module/{业务名}` 结构。
- 完成后端功能或接口契约变更后，必须同步实施前端联动改动，删除对应前端 mock/demo/test 运行时代码。
- 涉及数据库变更时必须说明表结构影响。
- 不得提交真实密钥、Token、个人数据库配置。
- 不得绕过 JWT 直接信任前端传入的 `userId`。
- DeepSeek 调用必须具备超时、异常捕获和兜底响应。
- 对演示稳定性有影响的功能应由后端提供可控兜底或明确错误响应，前端不得以 mock 数据替代真实联调结果。
- 完成开发后至少运行可行的构建或测试命令，并记录未能运行的原因。

## 18. 一句话原则

本项目不是“做一个 AI 聊天页面”，而是实现一个围绕 C 语言课程学习流程构建的、可讲解、可练习、可诊断、可规划、可复盘的智能学习产品。
