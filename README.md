# Wrong Notebook Java

基于 Spring Boot 和 Next.js 开发的智能错题本系统(前端基于 repo wrong-notebook ，后端进行重写改进而来)。

## 核心功能
- **智能分析**：使用 AI 模型自动提取题目文字与解答。
- **智能对话**：内置 AI 助教，支持针对错题的深度学习与讨论。
- **RAG 检索**：基于本地向量库的语义搜索，精准定位相关题目。
- **多平台适配**：全功能响应式前端界面。

## 技术栈
- **后端**: Spring Boot 3.x, Spring AI, JPA, H2 Database
- **前端**: Next.js 14, TypeScript, Tailwind CSS, Lucide Icons
- **AI 模型**: OpenAI (Generation), Qwen (Embedding)

## 快速开始

### 后端 (Spring Boot)
1. 配置环境变量：`OPENAI_API_KEY`, `EMBEDDING_API_KEY` 等。
2. 运行项目：`mvn spring-boot:run`
3. 默认访问地址：`http://localhost:8080`

### 前端 (Next.js)
1. 进入目录：`cd frontend`
2. 安装依赖：`npm install`
3. 运行开发服务器：`npm run dev`
4. 默认访问地址：`http://localhost:3000`

## 提交记录
由 Antigravity AI 协助完成修复与重构。
- 修复了 AI 对话框布局与水合警告问题。
- 重构了 RAG 逻辑与向量库初始化。
- 修复了 KnowledgeFilter 崩溃问题。
