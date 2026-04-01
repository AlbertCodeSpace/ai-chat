# AI Chat - 基于 Spring AI 的全栈 AI 对话 Demo

一个功能完整的 AI 对话应用，基于 Spring AI + Vue 3 构建，支持多轮对话、深度思考、图像生成与分析、工具调用（联网搜索）等能力。所有 AI 推理均在本地通过 Ollama 运行，无需付费 API。

> 配套教程：[Spring AI 实战教程](https://albertstack.com/tutorials/spring-ai)

## 功能特性

- **多轮对话** — 上下文记忆，支持连续追问
- **深度思考** — 一键切换思考模型，查看 AI 推理过程（可折叠）
- **图像生成** — 文字描述生成图片，支持预览和下载
- **图像分析** — 上传图片让 AI 描述内容
- **联网搜索** — AI 自动调用搜索工具获取实时信息
- **工具调用** — 时间查询、数学计算、联网搜索，可自由扩展
- **Markdown 渲染** — AI 回复支持代码高亮、列表、表格等格式
- **用户认证** — JWT 登录注册，数据隔离
- **话题管理** — 创建/重命名/删除话题，消息持久化

## 技术栈

| 层 | 技术 |
|---|------|
| 后端框架 | Spring Boot 4 + WebFlux（响应式） |
| AI 集成 | Spring AI 2.0.0-M3 + Ollama |
| 数据库 | H2（嵌入式，开箱即用） |
| 认证 | Spring Security + JWT |
| 前端框架 | Vue 3 + TypeScript |
| UI 组件 | DaisyUI + Tailwind CSS |
| 流式通信 | SSE（Server-Sent Events） |

## AI 模型

| 模型 | 用途 | 大小 |
|------|------|------|
| qwen3.5:9b | 对话（带思考）+ 图像分析 | 6.6 GB |
| frob/qwen3.5-instruct:9b | 对话（无思考，快速响应） | 6.6 GB |
| x/z-image-turbo | 文生图 | 13 GB |

## 快速开始

### 前置要求

- Java 25+
- Node.js 20+
- [Ollama](https://ollama.com)
- [Tavily API Key](https://tavily.com)（联网搜索，免费 1000 次/月）

### 1. 安装 AI 模型

```bash
ollama pull qwen3.5:9b
ollama pull frob/qwen3.5-instruct:9b
ollama pull x/z-image-turbo
```

> macOS 用户如果 `x/z-image-turbo` 报错 `libmlxc.dylib not found`，需要执行：
> ```bash
> brew install mlx-c
> cp /opt/homebrew/lib/libmlxc.dylib /opt/homebrew/Cellar/ollama/$(ollama --version | awk '{print $NF}')/bin/
> brew services restart ollama
> ```

### 2. 配置

编辑 `ai-chat-backend/src/main/resources/application.yaml`，替换 Tavily API Key：

```yaml
ai:
  tool:
    tavily:
      api-key: your-tavily-api-key  # 替换为你的 Key
```

### 3. 启动后端

```bash
cd ai-chat-backend
./mvnw spring-boot:run
```

后端运行在 `http://localhost:8080`。

### 4. 启动前端

```bash
cd ai-chat-frontend
npm install
npm run dev
```

前端运行在 `http://localhost:5173`，打开浏览器访问即可。

### 5. 使用

1. 注册账号并登录
2. 点击「+ 新对话」创建话题
3. 输入消息，按回车发送
4. 底栏按钮切换模式：「深度思考」查看推理过程，「生成图片」文生图，「上传图片」图像分析

## 项目结构

```
ai-chat/
├── ai-chat-backend/                # Spring Boot 后端
│   └── src/main/java/.../aichat/
│       ├── config/                 # AiConfig、SecurityConfig、WebConfig
│       ├── controller/             # Auth、Topic、Chat、Image Controller
│       ├── service/                # Chat、Image、Topic、User Service
│       ├── repository/             # User、Topic、Message Repository
│       ├── entity/                 # User、Topic、Message
│       ├── dto/                    # ChatRequest、ChatChunk、ImageRequest...
│       ├── tool/                   # DateTimeTool、MathTool、WebSearchTool
│       ├── common/                 # ApiResponse、ResultCode
│       └── util/                   # JwtUtil、SecurityUtils
│
└── ai-chat-frontend/              # Vue 3 前端
    └── src/
        ├── api/                    # Axios 封装、Topic/Chat API
        ├── composables/            # useSSE（SSE 流式通信）
        ├── stores/                 # Pinia Auth Store
        ├── views/                  # Login、Register、Chat View
        └── router/                 # Vue Router
```

## API 接口

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| GET | `/api/ping` | 心跳检测 | 否 |
| POST | `/api/auth/register` | 用户注册 | 否 |
| POST | `/api/auth/login` | 用户登录 | 否 |
| GET | `/api/topics` | 获取话题列表 | 是 |
| POST | `/api/topics` | 创建话题 | 是 |
| PUT | `/api/topics/{id}` | 更新话题标题 | 是 |
| DELETE | `/api/topics/{id}` | 删除话题 | 是 |
| GET | `/api/topics/{id}/messages` | 获取消息列表 | 是 |
| POST | `/api/chat` | AI 对话（SSE） | 是 |
| POST | `/api/image/generate` | 图像生成（SSE） | 是 |

## 运行测试

```bash
cd ai-chat-backend
./mvnw test
```

> 部分测试需要 Ollama 运行且模型已安装。

## 许可证

MIT
