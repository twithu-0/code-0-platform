# code-0-platform

AI 零代码应用生成平台：用一句自然语言描述需求，即可生成可运行的 Web 应用，支持流式对话生成、在线预览、可视化修改、一键部署与源码下载。代码生成提供两种模式：普通对话生成，以及基于 langgraph4j 的 Agent 工作流（自动收集图片素材、代码质量检查与修复）。

后端 Spring Boot 3 + Java 21 + LangChain4j + langgraph4j，前端 Vue 3 + TypeScript + Ant Design Vue。

## 主要操作流程

```mermaid
flowchart TD
    A["注册 / 登录"] --> B["创建应用: 输入需求描述"]
    B --> C["AI 智能路由: 自动选择生成模式"]
    C --> D["对话生成代码: 普通 / Agent 工作流模式"]
    D --> E["在线预览: iframe 实时查看页面"]
    E --> F{"需要修改?"}
    F -->|是| G["继续对话 / 可视化点选元素提意见"]
    G --> D
    F -->|否| H["一键部署: 获取公开访问链接"]
    H --> I["自动截图生成应用封面"]
```

1. **注册 / 登录**：账号密码登录，会话存 Redis（Spring Session）。
2. **创建应用**：输入需求描述，路由 AI 自动选择生成模式：单页 HTML / 多文件静态页 / Vue3 工程。
3. **对话生成代码**：SSE 流式返回，通过请求参数 `useAgent` 切换两种模式：
   - **普通模式**：AI 直接生成。Vue 模式下 AI 通过五个文件工具（写 / 读 / 改 / 删 / 列目录）直接把项目写到磁盘，所有路径受沙箱限制，只能操作本应用的项目目录；生成后后台异步执行 npm install / build，构建失败时把错误输出喂回 AI 定向修复并重建，最多 2 轮，轮次与结果记入对话历史。
   - **Agent 工作流模式**：langgraph4j 编排多节点流水线，SSE 实时推送各节点进度：

   ```mermaid
   flowchart TD
       A["图片收集: AI 规划 + 并发搜索/插画/图表"] --> B["提示词增强: 注入图片素材"]
       B --> C["智能路由: 选择生成类型"]
       C --> D["代码生成: 调用生成门面"]
       D --> E["代码质量检查: AI 读文件质检"]
       E --> F{"质检通过?"}
       F -->|是, Vue 项目| G["项目构建: npm install/build"]
       F -->|是, HTML/多文件| H["结束"]
       F -->|否, 未达 2 次| I["代码修复: AI 定向修改"]
       I --> E
       F -->|否, 已达 2 次| H
       G --> H
   ```

4. **在线预览**：生成完成后 iframe 自动刷新预览，Vue 项目预览 dist 构建产物。
5. **迭代修改**：继续对话即可增量修改；也可开启可视化编辑，在预览页点选元素，针对具体元素提修改意见。
6. **一键部署**：构建产物拷贝到部署目录，返回公开访问链接；Headless Chrome 自动截图并上传对象存储，回填为应用封面。
7. **下载源码**：ZIP 打包下载，自动过滤 node_modules、dist 等无关文件。
8. **应用管理**：我的应用、精选应用（Redis 缓存）、管理员后台（应用 / 用户 / 对话管理）。

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Spring Boot 3.5、Java 21（虚拟线程）、MyBatis-Flex、MySQL |
| AI | LangChain4j（AiServices 声明式接口、工具调用、聊天记忆、输入护轨）、langgraph4j（Agent 工作流编排）、OpenAI 兼容模型 |
| 缓存 / 会话 | Redis（Spring Session、聊天记忆、接口缓存）、Redisson 分布式限流、Caffeine 本地缓存 |
| 前端 | Vue 3、TypeScript、Vite、Ant Design Vue、Pinia、markdown-it |
| 部署 / 存储 | npm 构建、Headless Chrome 截图（Selenium）、腾讯云 COS |

## 快速开始

### 环境要求

- JDK 21、Maven 3.9+
- MySQL 8、Redis
- Node.js 22+（前端与 Vue 项目构建）
- Chrome（部署截图，驱动由 WebDriverManager 自动管理）

### 启动步骤

1. **初始化数据库**：创建 MySQL 数据库 `code_0_platform`（app、user、chat_history 三张表）。
2. **配置密钥**：自行创建 `src/main/resources/application-local.yaml`（已 gitignore），填入模型 API Key 与 COS 配置。
3. **启动后端**：
   ```bash
   ./mvnw spring-boot:run
   ```
   服务地址 `http://localhost:8123/api`，接口文档 `http://localhost:8123/api/doc.html`。
4. **启动前端**：
   ```bash
   cd code-0-platform-front
   npm install
   npm run dev
   ```
   默认连接 `http://localhost:8123/api`，可用 `VITE_API_BASE_URL`、`VITE_DEPLOY_DOMAIN` 覆盖。
5. **部署托管（可选）**：将 `tmp/code_deploy` 目录配置为静态服务器（如 nginx）根目录，使部署链接 `http://localhost/{deployKey}/` 可访问。

## 项目结构

```
code-0-platform/
├── src/main/java/com/twithu/code0platform/
│   ├── ai/            # AI 服务接口与工厂、路由、文件工具（含路径沙箱）
│   ├── core/          # 生成门面、解析器、保存器、流处理器、构建器与修复循环
│   ├── langgraph4j/   # Agent 工作流：图片收集 / 提示词增强 / 路由 / 生成 / 质检 / 修复 / 构建节点
│   ├── controller/    # 应用 / 对话历史 / 用户 / 静态资源接口
│   ├── service/       # 应用、对话历史、部署截图、下载
│   ├── guardrail/     # 提示词注入输入护轨
│   ├── ratelimiter/   # Redisson 限流注解与切面
│   └── config/        # 模型、Redis 记忆、COS 等配置
├── src/main/resources/prompt/   # 系统提示词（路由 / 生成 / 修复 / 总结）
├── src/test/java/               # 解析器、路径沙箱、修复循环等测试
└── code-0-platform-front/       # Vue3 前端
```

## 核心设计

- **三种生成模式统一门面**：HTML / 多文件走「流式文本 → 正则解析 → 模板方法保存」；Vue 工程走 LangChain4j 工具循环，AI 直接写盘。
- **Agent 工作流编排（langgraph4j）**：图片收集 → 提示词增强 → 路由 → 生成 → 质检 → 修复循环（限 2 次）→ 构建，条件边按质检结果与生成类型动态路由，节点进度经 SSE 推送。
- **文件工具路径沙箱**：拒绝绝对路径，normalize + startsWith 白名单校验，AI 只能操作本应用项目目录。
- **构建失败自愈闭环**：捕获 npm 输出尾部 → 结果回调 → 错误喂回 AI 定向修复（限 2 轮、并发去重）→ 重建。
- **记忆三层管理**：MySQL 全量历史 + Redis 窗口记忆（20 条）+ 定期 AI 总结压缩，控制 token 成本。
- **安全分层**：用户 / API / IP 三级分布式限流 → 归属权校验 → 输入护轨 → 工具级保护。

## 注意事项

- `application-local.yaml`、`tmp/`、`target/` 均已 gitignore，请勿提交任何密钥。
- 前端可视化编辑通过向预览 iframe 注入脚本实现，仅适用于同源预览场景。
