# C 语言学伴系统 API 开发文档（Apifox 联调版）

本文档用于前后端联调与接口评审。配套的 Apifox 导入文件为 [apifox-openapi.yml](/home/qaqxianyuqaq/下载/C_Language_Study_Accompany_System/docs/apifox-openapi.yml)，可直接通过 Apifox 的「导入数据 -> OpenAPI/Swagger」导入。

## 1. 联调地址

| 环境 | Base URL | 说明 |
| --- | --- | --- |
| 本地后端直连 | `http://localhost:8080` | Spring Boot 本地启动后使用 |
| Nginx 联调 | `http://localhost` | 前端静态资源由 Nginx 托管，`/api` 反向代理到后端 |

所有业务接口默认以 `/api` 开头，健康检查接口为 `/health`。

## 2. 全局约定

### 2.1 统一响应

除文件下载等特殊接口外，统一使用以下响应结构：

```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "traceId": "optional-trace-id"
}
```

`code = 0` 表示成功。业务异常、参数异常、鉴权异常均通过 `code` 和 `message` 表达，系统异常只返回通用文案，详细错误写入后端日志。

### 2.2 鉴权方式

受保护接口统一使用 JWT：

```http
Authorization: Bearer <accessToken>
```

`/health`、`/api/auth/login`、`/api/auth/refresh` 可匿名访问。后端必须从 `SecurityContext` 获取当前用户，不能信任请求体中的 `userId`。

### 2.3 分页约定

分页参数统一使用：

| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `pageNo` | integer | `1` | 页码，从 1 开始 |
| `pageSize` | integer | `10` | 每页数量，最大建议 100 |

分页响应统一包含 `items`、`pageNo`、`pageSize`、`total`。

### 2.4 枚举约定

| 字段 | 可选值 | 说明 |
| --- | --- | --- |
| `difficulty` | `BASIC`、`MEDIUM`、`HARD` | 基础、中等、困难 |
| `questionType` | `CONCEPT`、`SHORT_ANSWER`、`CODE_READING`、`DEBUGGING` | 概念题、简答题、代码阅读题、纠错题 |
| `historyType` | `CHAT`、`PRACTICE`、`PLAN` | 问答、练习、计划 |
| `planMode` | `AI`、`RULE` | AI 生成、规则生成 |

### 2.5 常用错误码

| code | 含义 | 前端处理建议 |
| --- | --- | --- |
| `0` | 成功 | 正常读取 `data` |
| `40000` | 参数错误 | 展示字段错误或表单提示 |
| `40100` | 未登录或 Token 失效 | 清理 Token 并跳转登录页 |
| `40300` | 无权限 | 展示无权限提示 |
| `40400` | 资源不存在 | 展示空状态或错误页 |
| `40900` | 业务冲突 | 展示业务提示 |
| `50000` | 系统异常 | 展示通用错误提示 |
| `50200` | AI 服务异常 | 优先展示后端返回的兜底内容 |

DeepSeek 调用失败时，问答和计划接口仍应返回可展示的兜底内容，避免前端空白。

## 3. Apifox 使用方式

1. 在 Apifox 中选择「导入数据」。
2. 选择「OpenAPI/Swagger」。
3. 导入 [apifox-openapi.yml](/home/qaqxianyuqaq/下载/C_Language_Study_Accompany_System/docs/apifox-openapi.yml)。
4. 创建环境变量：

| 变量名 | 示例值 | 说明 |
| --- | --- | --- |
| `baseUrl` | `http://localhost:8080` | 后端服务地址 |
| `accessToken` | 登录接口自动写入 | JWT 访问令牌 |
| `refreshToken` | 登录接口自动写入 | 刷新令牌 |

5. 在项目级认证中选择 `Bearer Token`，Token 填写 `{{accessToken}}`。
6. 调用 `POST /api/auth/login` 获取令牌。可在该接口的后置脚本中加入：

```javascript
var body = pm.response.json();
if (body.code === 0 && body.data && body.data.accessToken) {
  pm.environment.set("accessToken", body.data.accessToken);
  pm.environment.set("refreshToken", body.data.refreshToken || "");
}
```

## 4. 接口清单

| 模块 | 方法 | 路径 | 鉴权 | 说明 |
| --- | --- | --- | --- | --- |
| 健康检查 | GET | `/health` | 否 | 服务存活检查 |
| 鉴权 | POST | `/api/auth/login` | 否 | 用户登录，返回 JWT |
| 鉴权 | POST | `/api/auth/refresh` | 否 | 刷新访问令牌 |
| 鉴权 | POST | `/api/auth/logout` | 是 | 退出登录，Token 可加入黑名单 |
| 鉴权 | GET | `/api/auth/me` | 是 | 获取当前登录用户 |
| Dashboard | GET | `/api/dashboard/overview` | 是 | 学习总览、趋势、薄弱点、今日任务 |
| AI 问答 | POST | `/api/chat` | 是 | 提交 C 语言问题，返回结构化讲解 |
| AI 问答 | GET | `/api/chat/history` | 是 | 查询问答历史 |
| AI 问答 | GET | `/api/chat/{chatId}` | 是 | 查询单条问答详情 |
| 练习中心 | POST | `/api/practice/generate` | 是 | 按知识点、难度、数量生成练习 |
| 练习中心 | POST | `/api/practice/submit` | 是 | 提交答案并返回批改反馈 |
| 练习中心 | GET | `/api/practice/history` | 是 | 查询练习历史 |
| 练习中心 | GET | `/api/practice/questions/{practiceId}` | 是 | 查询题目详情 |
| 诊断/计划 | GET | `/api/plan/proficiency` | 是 | 获取章节熟练度 |
| 诊断/计划 | GET | `/api/plan/progress` | 是 | 获取学习进度与薄弱点 |
| 诊断/计划 | POST | `/api/plan/generate` | 是 | 生成 3 到 7 天学习计划 |
| 诊断/计划 | GET | `/api/plan/current` | 是 | 查询最近学习计划 |
| 诊断/计划 | GET | `/api/plan/history` | 是 | 查询计划版本历史 |
| 历史记录 | GET | `/api/history` | 是 | 聚合查询问答、练习、计划历史 |

## 5. 核心接口示例

### 5.1 登录

`POST /api/auth/login`

```json
{
  "username": "demo",
  "password": "demo123",
  "rememberMe": true
}
```

成功响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken": "refresh-token-demo",
    "tokenType": "Bearer",
    "expiresIn": 7200,
    "user": {
      "userId": 1,
      "username": "demo",
      "nickname": "演示用户",
      "roles": ["STUDENT"]
    }
  }
}
```

### 5.2 AI 问答

`POST /api/chat`

```json
{
  "question": "C 语言中指针和数组有什么关系？",
  "useRag": true,
  "relatedTopic": "指针"
}
```

成功响应中的 `answer` 必须优先满足「定义、原理、示例、易错点」结构：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "chatId": 10001,
    "answer": {
      "definition": "数组名在大多数表达式中会转换为首元素地址。",
      "principle": "数组和指针关系紧密，但数组本身不是普通指针变量。",
      "example": "int a[3] = {1, 2, 3}; int *p = a;",
      "pitfalls": ["sizeof(数组) 与 sizeof(指针) 结果不同"]
    },
    "sources": ["pointer_intro.md"],
    "fallback": false,
    "timestamp": "2026-04-29T10:00:00"
  }
}
```

### 5.3 生成练习

`POST /api/practice/generate`

```json
{
  "topic": "指针",
  "difficulty": "MEDIUM",
  "count": 3,
  "questionTypes": ["CONCEPT", "CODE_READING"],
  "useAi": true
}
```

生成题目接口不应提前返回标准答案，标准答案在提交批改后返回。

### 5.4 提交答案

`POST /api/practice/submit`

```json
{
  "practiceId": "PRACTICE-20260429-0001",
  "answer": "数组名在表达式中通常会退化为首元素地址，但数组不是指针变量。"
}
```

成功响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "submissionId": 90001,
    "practiceId": "PRACTICE-20260429-0001",
    "isCorrect": true,
    "score": 92.0,
    "reason": "回答覆盖了数组退化和数组非指针变量两个关键点。",
    "improvement": "可以补充 sizeof 场景下数组和指针的差异。",
    "standardAnswer": "数组名在大多数表达式中会转换为首元素地址，但数组本身拥有固定存储空间，不是可修改的指针变量。",
    "weakPoints": [],
    "submittedAt": "2026-04-29T10:20:00"
  }
}
```

### 5.5 生成学习计划

`POST /api/plan/generate`

```json
{
  "days": 5,
  "focusTopics": ["指针", "数组"],
  "mode": "AI"
}
```

计划必须基于用户历史数据生成，每次生成都保留版本记录。

## 6. 推荐演示链路

1. `POST /api/auth/login`
2. `GET /api/dashboard/overview`
3. `POST /api/chat`
4. `POST /api/practice/generate`
5. `POST /api/practice/submit`
6. `GET /api/plan/proficiency`
7. `GET /api/plan/progress`
8. `POST /api/plan/generate`
9. `GET /api/history`

该链路对应「Dashboard 学习总览 -> AI 问答 -> 生成练习 -> 提交作答 -> 查看诊断 -> 生成学习计划 -> 查看历史复盘」。

## 7. 后端实现注意事项

- Controller 只处理参数、鉴权上下文和响应封装，不写业务逻辑。
- 写操作在 Service 层加 `@Transactional(rollbackFor = Exception.class)`。
- DeepSeek 调用通过 `AiProvider` 封装，并配置超时、模型、API Key 和兜底内容。
- 查询当前用户数据必须使用 JWT 中的用户身份过滤，禁止越权访问他人历史。
- MyBatis SQL 显式列字段，禁止 `SELECT *`。
- 生产和演示环境不得提交真实 `JWT_SECRET`、`DEEPSEEK_API_KEY`、数据库密码。
