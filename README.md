# 在线考试与题库管理系统

基于课程设计选题 K.4B「在线考试与题库管理」实现的 B/S 架构在线考试系统，覆盖题库维护、组卷、在线考试与成绩管理四大核心环节。

- 仓库：<https://github.com/ypf319/javaee-cd-2026-24110741046-yangpengfei>
- 课程交付文档索引：[docs/00-实验报告索引.md](docs/00-实验报告索引.md)
- 需求规格：[docs/00-需求规格说明书.md](docs/00-需求规格说明书.md)
- 接口与权限矩阵：[docs/03-接口与权限矩阵.md](docs/03-接口与权限矩阵.md)
- 数据库设计：[docs/02-数据库设计说明.md](docs/02-数据库设计说明.md)
- 业务流程说明：[docs/04-业务流程说明.md](docs/04-业务流程说明.md)
- AI 辅助开发记录：[AI_LOG.md](AI_LOG.md)
- 完整部署文档：[DEPLOY.md](DEPLOY.md)

## 系统要求

### 软件环境

| 组件 | 最低要求 | 说明 |
| --- | --- | --- |
| 操作系统 | Windows 10/11、Linux、macOS | `start.ps1` 仅用于 Windows；其他系统按“快速开始”手动启动 |
| JDK | 17 及以上 | 后端编译目标为 Java 17；本轮在 JDK 17 容器编译验证 |
| Maven | 3.8 及以上 | 构建与启动后端 |
| MySQL | 8.0.16 及以上 | 8.0.16 起 `CHECK` 约束实际生效；本轮在 8.0.46 验证 |
| Node.js | 18 及以上（含 npm） | 构建与启动 Vue 前端 |
| 浏览器 | 近两年的 Chrome / Edge 等现代浏览器 | 需允许 Cookie 与 localStorage |

### 最低硬件要求

| 资源 | 最低配置 | 推荐配置 |
| --- | --- | --- |
| CPU | 双核 2.0 GHz | 4 核及以上 |
| 内存 | 4 GB | 8 GB（同时运行 MySQL、后端、前端与 IDE 时建议 8 GB） |
| 可用磁盘 | 1 GB | 2 GB 以上（Maven、npm 依赖缓存另计） |
| 显示器分辨率 | 1280×720 | 1920×1080 |

> 单机开发/验收环境即可运行，无需独立 Tomcat（Spring Boot 内嵌 Tomcat 10.1）。默认端口：后端 `8080`、前端 `5173`。

## 技术栈

| 层次 | 技术 |
| --- | --- |
| 后端 | Spring Boot 3.5.6、MyBatis 3.0.4、PageHelper 2.1.0 |
| 数据库 | MySQL 8（`utf8mb4`，`CHECK` 约束） |
| 前端 | Vue 2.7、ElementUI 2.15、Vue Router 3、Axios、Vite 5 |
| 构建 | Maven 3.8+、Node.js 18+ |
| 其他 | Lombok、Apache POI（Excel 导入导出）、PlantUML（文档图表） |

> 说明：原设计方案使用 Spring Boot 2.7，由于原开发机为 JDK 25，Spring Boot 2.7 无法运行，因此升级到 Spring Boot 3.5.6。业务功能与设计方案保持一致，差异已在实验报告和 `docs/01` 中如实说明。

## 快速开始

准备：已安装并启动 MySQL 8.0.16+，本机具备 JDK 17+、Maven 3.8+、Node.js 18+。默认数据库账号为 `root / root`，如不同请先设置环境变量（见下文）。

```bash
# 1. 获取代码
git clone https://github.com/ypf319/javaee-cd-2026-24110741046-yangpengfei.git
cd javaee-cd-2026-24110741046-yangpengfei

# 2. 初始化数据库（会重建 exam_system 的 6 张表并写入演示数据）
mysql -uroot -proot --default-character-set=utf8mb4 -e "source sql/exam_system.sql"

# 3. 启动后端（终端 1，保持运行）
cd backend
mvn spring-boot:run

# 4. 启动前端（终端 2，从仓库根目录执行）
cd frontend
npm install
npm run dev
```

启动完成后访问：

- 前端：<http://localhost:5173>
- 后端接口：<http://localhost:8080/api>
- 健康检查：<http://localhost:8080/api/auth/me>（未登录返回业务码 401 即说明后端已响应）

若数据库密码不是 `root`，在启动后端前设置环境变量（也可用 `DB_URL` 覆盖完整 JDBC 地址）：

```bash
# Linux / macOS
export DB_USERNAME=root
export DB_PASSWORD=你的数据库密码
```

```powershell
# Windows PowerShell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "你的数据库密码"
```

> Windows 也可以使用一键脚本 `powershell -ExecutionPolicy Bypass -File .\start.ps1`（脚本会检查 8080/5173 端口并分别启动后端/前端）。其他系统请使用上面的快速开始命令。更详细的部署与排错见 [DEPLOY.md](DEPLOY.md)。

### 初始化脚本说明

- 脚本：`sql/exam_system.sql`，可重复执行（先 `DROP TABLE` 再重建）。
- 结果：创建 `exam_system` 数据库和 6 张业务表，写入 6 个演示账号、3 门课程、16 道题目、1 套启用中的示例试卷（8 道题、总分 40）、0 条考试记录。
- 示例试卷的 8 道题全部属于课程 1，符合“手动组卷题目须属于所选课程”的业务规则。
- **警告**：脚本会清空 `exam_system` 中这 6 张表的数据，请勿在已有生产数据的环境执行。

## 演示账号

| 角色 | 账号 | 密码 |
| --- | --- | --- |
| 管理员 | `admin` | `123456` |
| 教师 | `teacher1`、`teacher2` | `123456` |
| 学生 | `student1`、`student2`、`student3` | `123456` |

## 目录结构

```text
javaee-cd-2026-24110741046-yangpengfei/
├── backend/                         Spring Boot 后端
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/exam/
│       │   ├── common/              统一响应、异常处理
│       │   ├── config/              Web 配置与跨域
│       │   ├── controller/          7 个 Controller（36 个接口）
│       │   ├── dto/                 请求参数对象
│       │   ├── entity/              实体类
│       │   ├── interceptor/         登录拦截器与 @RequireRole
│       │   ├── mapper/              MyBatis Mapper 接口
│       │   ├── service/             业务接口与实现
│       │   ├── util/                MD5、判分工具（AnswerUtil）
│       │   └── vo/                  视图对象
│       └── resources/
│           ├── application.yml
│           └── mapper/              MyBatis XML
├── frontend/                        Vue 2 前端
│   └── src/
│       ├── api/                     接口封装
│       ├── router/                  路由与角色守卫
│       ├── utils/                   登录状态工具
│       └── views/{admin,teacher,student}/
├── sql/exam_system.sql              建库建表、约束与初始化数据
├── docs/                            需求、数据库、接口、流程、测试等文档
│   └── images/                      ER 图与流程图（PlantUML 源文件 + PNG）
├── reports/                         八份 Java EE 实验报告
├── AI_LOG.md                        AI 辅助开发记录
├── DEPLOY.md                        完整部署与排错文档
├── README.md                        项目说明（本文件）
└── start.ps1                        Windows 一键启动脚本
```

## 功能清单

### 管理员

- 管理教师、学生账号：分页/按角色/关键词查询，新增、编辑、启用/禁用、重置密码、删除
- 管理课程信息：分页查询、新增、修改、删除（课程下存在题目或试卷时禁止删除）

### 教师

- 题库管理：单选、多选、判断题的增删改查，按课程/题型/难度/关键词筛选
- 批量导入：下载 Excel 模板并批量导入；任一行校验失败整批回滚
- 自动组卷：按课程、各题型数量、可选难度随机抽题，题量不足时明确提示可用数量，不生成残缺试卷
- 手动组卷：从题库勾选题目，校验题目存在且属于所选课程，自动汇总总分
- 试卷管理：只能查看与操作本人创建的试卷，启用/关闭/退回未发布，无题试卷不能启用
- 成绩管理：查看本人试卷的考试记录、最高分/最低分/平均分/及格率统计、答卷详情与 Excel 导出

### 学生

- 查看已启用且处于考试时间窗口内的试卷
- 在线答题，前端倒计时，时间到自动交卷，离开页面提醒
- 提交后客观题自动判分并即时显示成绩
- 查询本人已提交成绩与答卷详情（含正确答案对比）

## 核心设计说明

- **权限控制**：基于 Session 的登录拦截器和 `@RequireRole` 角色注解，未登录返回业务码 401，越权返回业务码 403；前端菜单隐藏只是交互优化。教师对试卷详情、成绩列表、统计与导出均校验“试卷创建人 = 当前教师”。完整 36 个接口见 [docs/03-接口与权限矩阵.md](docs/03-接口与权限矩阵.md)。
- **密码存储**：课程项目沿用 MD5 摘要入库；生产环境应升级为带盐强哈希（如 bcrypt/Argon2）。
- **答案规范与自动判分**：题库新增/修改/导入时，多选标准答案去除空白与分隔符、转大写、按 A–D 排序并拒绝重复选项；数据库 `chk_question_answer` 兜底校验格式。判分时按 `question_id` 匹配，`AnswerUtil.isCorrect` 对多选答案排序后比较，乱序但集合一致仍得分。
- **数据一致性**：`paper_question` 对 `(paper_id, question_id)` 唯一，`exam_record` 对 `(paper_id, student_id)` 唯一；组卷、批量导入、交卷写库使用事务。
- **时间控制**：学生端倒计时结束自动交卷；后端提交时校验 `end_time + 10 秒` 宽限，超时拒绝。当前未实现草稿保存/断点续答，未提交前刷新页面作答会丢失。
- **随机组卷**：使用 `ORDER BY RAND() LIMIT` 按课程、题型、难度抽题，抽题前先校验库存。
- **成绩导出**：使用 Apache POI 生成 `.xlsx`，支持中文文件名；导出字段包括序号、学号、姓名、课程、试卷、得分、总分、状态、提交时间。
- **数据库初始化**：`sql/exam_system.sql` 含 6 张表、`CHECK` 约束、唯一索引与修正后的演示数据；要求 MySQL 8.0.16+。

## 主要接口（摘要）

完整接口、未登录/学生/教师/管理员权限矩阵及 Service 归属校验见 [docs/03-接口与权限矩阵.md](docs/03-接口与权限矩阵.md)。

| 模块 | 接口 |
| --- | --- |
| 认证 | `POST /api/auth/login`、`POST /api/auth/logout`、`GET /api/auth/me` |
| 用户（管理员） | `GET/POST /api/users`、`PUT /api/users/{id}`、`PUT /api/users/{id}/status`、`PUT /api/users/{id}/password/reset`、`DELETE /api/users/{id}` |
| 课程 | `GET /api/courses`、`GET /api/courses/page`、`POST /api/courses`、`PUT/DELETE /api/courses/{id}` |
| 题库（教师） | `GET/POST /api/questions`、`GET/PUT/DELETE /api/questions/{id}`、`POST /api/questions/import`、`GET /api/questions/template` |
| 试卷（教师） | `GET /api/papers`、`GET /api/papers/{id}`、`POST /api/papers/manual`、`POST /api/papers/auto`、`PUT /api/papers/{id}/status`、`DELETE /api/papers/{id}` |
| 考试（学生） | `GET /api/exam/available`、`POST /api/exam/{paperId}/start`、`POST /api/exam/{paperId}/submit` |
| 成绩 | `GET /api/records/my`、`GET /api/records`、`GET /api/records/statistics`、`GET /api/records/export`、`GET /api/records/{id}`、`GET /api/records/{id}/questions` |

## 生产打包

```bash
cd frontend
npm run build

cd ../backend
mvn clean package
```

可将 `frontend/dist` 内容复制到 `backend/src/main/resources/static` 后重新打包，由 Spring Boot 统一托管前端页面；也可用 Nginx 托管 `dist` 并将 `/api` 反向代理到后端 8080。

## 注意事项

- 首次启动 Maven 或执行 `npm install` 需要下载依赖，耗时取决于网络，请耐心等待。
- 若修改了数据库密码，请通过 `DB_USERNAME`、`DB_PASSWORD` 或 `DB_URL` 环境变量覆盖，或在本地开发时修改 `backend/src/main/resources/application.yml`。
- 后端默认端口 8080，前端开发端口 5173，Vite 通过代理访问 `/api`。
- `sql/exam_system.sql` 会删除并重建 6 张业务表，请勿在已有生产数据的环境中执行。
- 本项目需要 MySQL 8.0.16+ 才能实际执行 `CHECK` 约束；MySQL 5.7 或更低版本会忽略约束，不建议使用。
