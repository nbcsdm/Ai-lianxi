# AI 智能问答系统

基于 Spring Boot + React + MySQL + LLM API 构建的全栈智能问答系统，支持用户认证、多轮对话、历史记录管理。

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3.2 + Spring Security |
| 数据库 | MySQL 8.0 + Spring Data JPA |
| 认证 | JWT (jjwt 0.12) |
| AI 接口 | OpenAI Chat Completions API (兼容格式) |
| 前端框架 | React 18 + React Router 6 |
| HTTP 客户端 | Axios / WebClient |

## 项目结构

```
ai-qa-system/
├── backend/                          # Spring Boot 后端
│   ├── pom.xml
│   └── src/main/java/com/aiqa/
│       ├── AiQaApplication.java      # 启动类
│       ├── config/                   # 配置类 (Security, 全局异常处理)
│       ├── controller/               # REST 控制器
│       ├── dto/                      # 数据传输对象
│       ├── entity/                   # JPA 实体 (User, Conversation, Message)
│       ├── repository/               # 数据访问层
│       ├── security/                 # JWT Token + 过滤器
│       └── service/                  # 业务逻辑 (Auth, Chat, LLM)
├── frontend/                         # React 前端
│   ├── package.json
│   ├── public/index.html
│   └── src/
│       ├── App.js                    # 路由配置
│       ├── index.js                  # 入口文件
│       ├── index.css                 # 全局样式
│       ├── contexts/AuthContext.js   # 认证上下文
│       ├── services/api.js           # API 调用封装
│       └── pages/                    # 页面组件
│           ├── LoginPage.js
│           ├── RegisterPage.js
│           └── ChatPage.js
├── db/init.sql                       # 数据库初始化脚本
└── README.md
```

## 核心功能

### 1. 用户认证
- 注册 / 登录（BCrypt 密码加密）
- JWT Token 无状态认证
- 前端路由守卫

### 2. 智能对话
- 集成 OpenAI 兼容接口 (支持 GPT / 国产大模型)
- 多轮上下文对话（最近 20 条消息作为上下文）
- Markdown 渲染 AI 回复
- 实时打字动画效果

### 3. 历史管理
- 对话列表分页查询
- 对话详情加载
- 删除对话
- 自动生成对话标题

## 快速开始

### 前置要求

- Java 17+
- Maven 3.8+
- Node.js 18+
- MySQL 8.0+
- LLM API Key (OpenAI 或兼容接口)

### 1. 初始化数据库

```bash
mysql -u root -p < db/init.sql
```

> 也可以不手动建表，Spring Boot 的 `ddl-auto: update` 会自动创建。

### 2. 配置后端

编辑 `backend/src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/ai_qa_system
    username: root          # 改为你的 MySQL 用户名
    password: root          # 改为你的 MySQL 密码

jwt:
  secret: 修改为你自己的密钥(至少32字符)

llm:
  api:
    url: https://api.openai.com/v1/chat/completions   # 或你的大模型API地址
    key: sk-your-api-key-here                          # 你的 API Key
    model: gpt-3.5-turbo                               # 模型名称
```

### 3. 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端将在 `http://localhost:8080` 启动。

### 4. 启动前端

```bash
cd frontend
npm install
npm start
```

前端将在 `http://localhost:3000` 启动。

## API 接口

### 认证接口

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/auth/register` | 用户注册 |
| POST | `/api/auth/login` | 用户登录 |
| GET | `/api/health` | 健康检查 |

### 对话接口（需 JWT）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/chat/send` | 发送消息并获取 AI 回复 |
| GET | `/api/chat/conversations?page=0&size=20` | 分页获取对话列表 |
| GET | `/api/chat/conversations/{id}` | 获取对话详情 |
| DELETE | `/api/chat/conversations/{id}` | 删除对话 |

### 请求示例

**注册：**
```json
POST /api/auth/register
{
  "username": "testuser",
  "password": "123456",
  "nickname": "测试用户",
  "email": "test@example.com"
}
```

**发送消息：**
```json
POST /api/chat/send
Authorization: Bearer <token>
{
  "message": "什么是机器学习？",
  "conversationId": null
}
```

## 适配国产大模型

本项目使用 OpenAI Chat Completions 兼容格式，可轻松对接：

| 大模型 | API 地址示例 |
|--------|-------------|
| 通义千问 | `https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions` |
| 智谱 GLM | `https://open.bigmodel.cn/api/paas/v4/chat/completions` |
| DeepSeek | `https://api.deepseek.com/v1/chat/completions` |
| 月之暗面 | `https://api.moonshot.cn/v1/chat/completions` |

只需修改 `application.yml` 中的 `llm.api.url`、`llm.api.key` 和 `llm.api.model` 即可。

## License

MIT
