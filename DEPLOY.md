# 部署文档（DEPLOY.md）

本文档描述在线考试与题库管理系统的完整部署过程，目标是让没有参与开发的人也能照着重现一套可访问的环境。

## 1. 环境前提

| 组件 | 版本要求 | 本项目验证版本 |
| --- | --- | --- |
| 操作系统 | Windows 10/11、Linux、macOS 均可 | Windows 11；第 1 版整改复验使用 Linux 容器 |
| JDK | 17 及以上 | 原开发机 JDK 25.0.1；Docker 编译复验 JDK 17 |
| Maven | 3.8 及以上 | 原开发机 Maven 3.9.9；Docker 复验 Maven 3.9 |
| Node.js | 18 及以上 | Node.js 24 |
| MySQL | 8.0.16 及以上（`CHECK` 约束从 8.0.16 起执行） | 原开发机 MySQL 8.0.24；Docker 复验 MySQL 8.0.46 |
| 浏览器 | Chrome / Edge 等现代浏览器 | Edge |

最低硬件要求：CPU 双核 2.0 GHz 及以上、内存 4 GB 及以上（推荐 8 GB）、可用磁盘 1 GB 及以上、分辨率 1280×720 及以上。

说明：本项目使用 Spring Boot 3.5.6，内嵌 Tomcat 10.1，因此不需要单独安装 Tomcat。数据库账号默认为 `root/root`，可通过环境变量覆盖。MySQL 低于 8.0.16 时 `CHECK` 约束会被忽略，无法保证 `question.answer` 的规范格式。

## 2. 获取代码

```bash
git clone https://github.com/ypf319/javaee-cd-2026-24110741046-yangpengfei.git
cd javaee-cd-2026-24110741046-yangpengfei
```

> 仓库曾用名 `exam-system`，GitHub 会自动跳转到新地址；Issue 与提交历史均已保留。

## 3. 初始化数据库

确保 MySQL 已启动，然后执行：

在仓库根目录执行（Windows PowerShell、macOS、Linux 通用）：

```bash
mysql -uroot -proot --default-character-set=utf8mb4 -e "source sql/exam_system.sql"
```

Linux / macOS / Git Bash 也可以使用输入重定向：

```bash
mysql -uroot -proot --default-character-set=utf8mb4 < sql/exam_system.sql
```

脚本会创建 `exam_system` 数据库、6 张表，并写入 3 门课程、16 道题、1 套启用中的示例试卷（8 道题、总分 40）和 6 个演示账号，可重复执行。

如果本机 MySQL 密码不是 `root`，请先设置环境变量：

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "你的数据库密码"
```

## 4. 启动后端

```powershell
cd backend
mvn spring-boot:run
```

也可以先打包再运行：

```powershell
mvn clean package -DskipTests
java -jar target/exam-system-1.0.0.jar
```

后端默认监听 `http://localhost:8080`，接口前缀为 `/api`。最新编译验证命令：`mvn -B -DskipTests compile`（Maven 3.9 + JDK 17 容器，2026-12-24 通过）。

## 5. 启动前端

```powershell
cd frontend
npm install
npm run dev
```

前端默认监听 `http://localhost:5173`，开发服务器会把 `/api` 代理到 `http://localhost:8080`。

生产环境可执行 `npm run build`，将 `dist` 目录交给 Nginx 托管，并把 `/api` 反向代理到后端。

## 6. 一键启动（Windows）

项目根目录提供了 `start.ps1`：

```powershell
powershell -ExecutionPolicy Bypass -File .\start.ps1
```

脚本会检查 8080/5173 端口并分别启动后端和前端。

## 7. 验证访问

1. 打开 `http://localhost:5173`。
2. 使用演示账号登录：
   - 管理员：`admin / 123456`
   - 教师：`teacher1 / 123456`
   - 学生：`student1 / 123456`
3. 教师账号可以维护题库、组卷、发布试卷、查看成绩统计。
4. 学生账号可以参加已启用的试卷并查看成绩。

后端健康检查可直接访问 `http://localhost:8080/api/auth/me`，未登录时返回 401 业务码，说明服务已正常响应。

## 8. 常见问题

### 8.1 端口被占用

报错信息通常包含 `Port 8080 was already in use` 或 Vite 提示 5173 被占用。

```powershell
Get-NetTCPConnection -LocalPort 8080 -State Listen
Stop-Process -Id <PID> -Force
```

### 8.2 数据库连接失败或约束报错

检查 MySQL 是否启动、账号密码是否正确、`exam_system` 数据库是否已创建。错误信息一般包含 `Access denied` 或 `Unknown database`。

如果初始化脚本报 `ERROR 3819 Check constraint ... is violated` 或某条 `INSERT` 被 `chk_question_answer` 拒绝，请确认：MySQL 版本不低于 8.0.16；手工写入的答案已规范化（多选按字母升序、无重复、大写，如 `AC`；判断题为小写 `true/false`）。应用层新增/导入题目时已自动规范化，只有直接改库或自定义脚本才会触发该错误。

### 8.3 登录后立即回到登录页

确认前端代理配置中的后端地址为 `http://localhost:8080`，并且浏览器允许保存 Cookie。跨域场景需要后端 `WebConfig` 中的 `allowCredentials(true)` 与前端 `withCredentials` 同时生效。

### 8.4 中文乱码

数据库连接串已包含 `useUnicode=true&characterEncoding=utf8`，响应统一使用 UTF-8。若仍乱码，检查 MySQL 服务端字符集是否为 `utf8mb4`。

### 8.5 依赖下载缓慢

可以为 Maven 配置国内镜像，或在 `settings.xml` 中增加阿里云仓库；前端可执行 `npm config set registry https://registry.npmmirror.com`。

## 9. 目录说明

```text
javaee-cd-2026-24110741046-yangpengfei/
├─ backend/                    Spring Boot 后端
│  ├─ src/main/java/           控制器、服务、Mapper、拦截器
│  └─ src/main/resources/      配置与 MyBatis XML
├─ frontend/                   Vue 2 前端
├─ sql/exam_system.sql         数据库初始化脚本（含 CHECK 与唯一索引）
├─ docs/                       需求、数据库、接口、流程、测试、排错文档
├─ reports/                    八份 Java EE 实验报告
├─ AI_LOG.md                   AI 辅助开发记录
├─ start.ps1                   Windows 一键启动
├─ DEPLOY.md                   部署文档（本文件）
└─ README.md                   项目说明与快速开始
```

- 数据库表结构、ER 图与约束说明：[docs/02-数据库设计说明.md](docs/02-数据库设计说明.md)
- 36 个接口及角色/归属权限矩阵：[docs/03-接口与权限矩阵.md](docs/03-接口与权限矩阵.md)
- 组卷与考试提交流程图：[docs/04-业务流程说明.md](docs/04-业务流程说明.md)
- 本轮 SQL 与编译验证记录：[AI_LOG.md](AI_LOG.md) 第 4 节
