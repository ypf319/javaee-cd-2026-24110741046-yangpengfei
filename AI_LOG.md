# AI 辅助开发记录（AI_LOG）

- 项目：在线考试与题库管理系统（Java EE 课程设计 K.4B）
- 学生：杨鹏飞（24110741046）
- 记录范围：需求分析、代码生成与修改、文档整理、测试与提交前检查
- 使用工具：AI 编程助手（前序阶段使用 Trae CN、Claude Code 等；第 1 版评语整改阶段使用 opencode）

## 1. 使用原则与工作流

工作流：**目标与验收标准 → 技术约束 → 提供上下文 → 分段生成 → 人工审查 → 运行验证 → 记录修改**。

约束：

1. AI 只生成候选实现，不直接决定权限、判分、事务和数据约束等关键逻辑。
2. 每次生成都提供实体、表结构、Mapper、Service 或错误日志作为上下文，禁止无上下文“凭空补全”。
3. 对 AI 生成的代码逐段审查，重点检查：权限注解、参数校验、空值处理、SQL 注入、多选判分、事务边界。
4. 所有验证以实际命令输出或页面操作结果为准；未验证的内容明确标注。

## 2. 关键记录

| 编号 | 任务 | Prompt 摘要 | AI 输出 | 人工修正/复核 | 验证 |
| --- | --- | --- | --- | --- | --- |
| AI-01 | 题库分页筛选 | 基于现有 Question 实体、QuestionMapper 与 PageHelper，生成支持课程、题型、难度、关键词的分页查询与 Controller 接口 | 只实现 `courseId` 与分页，缺少多条件组合 | 补充 `questionType`、`difficulty`、`keyword` 条件；确认 `@RequireRole(2)` 仅教师可用 | 四种筛选组合与分页参数验证通过 |
| AI-02 | 试卷提交与判分 | 提交 `recordId` 与 `answers`，按 `paper_question` 分值判分，多选题乱序也算对 | 按下标比对答案；未校验答卷归属；未处理已提交状态 | 改为按 `question_id` 匹配；引入 `AnswerUtil.normalize`；增加归属校验、重复提交拦截、`end_time + 10s` 兜底 | 多选 `C,A` 对 `AC` 判为正确；重复提交被拒绝 |
| AI-03 | 登录、退出与权限 | 生成基于 Session 的登录/退出/me 接口和 `LoginInterceptor`，未登录返回 401，越权返回 403 | 未处理禁用账号；未区分角色注解；未放行 OPTIONS 预检 | 增加 `status` 校验、MD5 校验、`@RequireRole` 读取与 OPTIONS 放行；统一 `Result` 输出 | 三类账号登录、未登录 401、越权 403 验证通过 |
| AI-04 | 前端筛选切换 | Vue 2 + ElementUI 题库页增加课程下拉框，切换后重新查询 | 未重置页码，导致切换课程后停留在第 2 页显示空列表 | 切换筛选条件时增加 `pageNum = 1` | 第 2 页切换课程后回到第 1 页 |
| AI-05 | 第 1 版评语整改 | 根据教师评语逐项补齐需求规格、AI_LOG、数据库校验、接口矩阵、业务流程图与 README 运行说明 | 生成文档初稿、ER 图/流程图源文件、SQL CHECK/唯一约束草案与答案规范化代码 | 对照 7 个 Controller（36 接口）、SQL、AnswerUtil 与真实表结构逐项核对；补齐权限矩阵；修正不实描述（断点续答、record_detail 等）；修复样卷跨课程引用；补充教师试卷详情/成绩列表归属校验 | MySQL 8.0.46 脚本与约束实测、Maven + JDK 17 编译通过、启动后端后 38 项 HTTP 断言全部通过（见第 4 节） |

### AI-01 题库分页筛选（Prompt 与输出摘录）

Prompt 摘要：

> 项目使用 Spring Boot 3 + MyBatis + PageHelper。现有 `question` 表字段为 course_id、question_type、difficulty、title 等。请为教师端生成题库分页接口，支持按课程、题型、难度、关键词筛选，返回统一 `Result`。

AI 初始输出（节选）：

```java
@GetMapping
public Result<PageInfo<Question>> page(@RequestParam(required = false) Integer courseId,
                                       @RequestParam(defaultValue = "1") Integer pageNum,
                                       @RequestParam(defaultValue = "10") Integer pageSize) {
    PageHelper.startPage(pageNum, pageSize);
    return Result.ok(new PageInfo<>(questionMapper.selectPage(courseId)));
}
```

复核与修改：

- `QuestionController` 类上补充 `@RequireRole(2)`。
- Controller 增加 `questionType`、`difficulty`、`keyword` 参数并传给 Service。
- `QuestionMapper.xml` 使用动态 `<if>` 拼接条件，所有参数通过 `#{}` 绑定。

### AI-02 判分与多选规范化（Prompt 与输出摘录）

Prompt 摘要：

> 学生提交 `Map<Integer,String> answers`，标准答案在 `question.answer`。请按试卷题目分值判分，多选题答案顺序不同应判为正确，并防止重复提交。

AI 初始输出（节选）：

```java
for (int i = 0; i < questions.size(); i++) {
    String student = answers.get(i);
    if (questions.get(i).getAnswer().equals(student)) {
        total += questions.get(i).getScore();
    }
}
```

问题：按列表下标取学生答案，题目顺序变化即误判；未规范化多选答案；未校验答卷是否属于当前学生。

修正后的关键实现：

```java
// ExamServiceImpl#submit：按 question_id 取答案，使用 AnswerUtil 规范化
String studentAnswer = answers.get(question.getQuestionId());
if (AnswerUtil.isCorrect(question.getAnswer(), studentAnswer)) {
    total += question.getScore();
}
```

```java
// AnswerUtil#normalize：去空白/分隔符、转大写、排序
String value = answer.trim().replaceAll("[\\s,，;；、]", "");
char[] chars = value.toUpperCase().toCharArray();
Arrays.sort(chars);
return new String(chars);
```

后续在 AI-05 中又发现：标准答案入库前也需要按同样规则去分隔符、去重、排序，否则数据库约束可能拒绝或出现标准答案与判分规则不一致。已在 `QuestionServiceImpl` 中补充规范化与重复选项校验。

### AI-03 登录与权限（Prompt 与输出摘录）

Prompt 摘要：

> 使用 Session 保存登录用户，拦截 `/api/**`；`/api/auth/login` 放行；通过自定义注解限制角色（1 管理员、2 教师、3 学生）；未登录返回 code 401，越权返回 code 403。

AI 初始输出只校验 Session 是否存在，未读取 `@RequireRole`，也未校验用户状态。复核后补充：

```java
if (handler instanceof HandlerMethod handlerMethod) {
    RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
    if (requireRole == null) {
        requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
    }
    if (requireRole != null) {
        final int role = loginUser.getRole();
        boolean allowed = Arrays.stream(requireRole.value()).anyMatch(item -> item == role);
        if (!allowed) {
            writeJson(response, 403, "无权限访问该资源");
            return false;
        }
    }
}
```

复核注意点：`OPTIONS` 预检必须在登录校验前放行；`/api/auth/logout` 不加入白名单，保证未登录请求统一返回 401。

### AI-04 前端筛选与页码

Prompt 摘要：

> 在题库管理页增加课程下拉框，切换课程后调用分页接口刷新列表。

AI 输出未把 `pageNum` 重置为 1。人工审查后补充 `this.pageNum = 1` 再调用查询，并在验证时从第 2 页切换课程确认结果。

### AI-05 第 1 版评语整改

教师第 1 版评语指出：需求规格与 `AI_LOG` 缺失；`question.answer` 的规范化规则在 SQL 中未体现；接口权限矩阵不完整；README 缺少系统要求/快速开始；数据库设计缺少 ER 图；业务流程说明缺少流程图；提交与分支策略可改进。

本轮 AI 参与内容（均已在 `docs/refine` 分支完成或复核）：

1. 依据现有代码与表结构生成 `docs/00-需求规格说明书.md` 草稿，人工逐项核对功能范围、非功能指标、验收标准与需求追踪，并修正“断点续答已实现”等不实表述为“未实现（规划中）”。
2. 将 `docs/05-AI辅助开发记录.md` 迁移为根目录 `AI_LOG.md`，补充 Prompt 示例、生成代码摘录、人工修正过程与验证记录。
3. 为 `question.answer` 增加 MySQL 8 `CHECK` 约束并规定 `utf8mb4_bin` 排序规则；同步在 `QuestionServiceImpl` / `AnswerUtil` 中实现选择题去分隔符、转大写、按 A-D 排序与拒绝重复选项；为 `paper_question`、`exam_record` 增加组合唯一键。复核初始化数据时发现样卷第 8 题引用了课程 2 的题目，补充 1 道课程 1 题目（ID 16）并修正样卷引用，总分仍为 40。
4. 逐字核对 7 个 Controller 的 **36** 个接口，重写 `docs/03-接口与权限矩阵.md`；核对中发现 `GET /api/papers/{id}` 与 `GET /api/records?paperId=...` 仅校验教师角色而未校验试卷归属，已在 `PaperServiceImpl.detail`、`RecordServiceImpl.paperRecords` 补齐“本人试卷”校验，防止教师横向查看他人试卷/成绩。
5. 修正 `docs/02`、`docs/04` 中与真实表结构不一致的描述（如 `deadline`、`sort_order`、`record_detail`、`idx_paper_student` 等旧描述）；新增 ER 图（源文件 + PNG）与组卷/交考流程图（PlantUML 源文件 + PNG）；更新 README、DEPLOY 中的系统要求、快速开始、题目数量与仓库地址；同步修正 `docs/06`、`docs/09`、`docs/10` 中与代码不一致的表述。
6. 使用 `docs/refine` 分支按主题拆分提交，并在 GitHub Issue 中记录整改清单与验证结果（提交号与 Issue 链接见文末补充）。

复核要点：文档中的权限、表字段、约束、接口路径均以实际代码和 SQL 为准；不把计划功能写成已实现功能；所有“已通过”的验证都在第 4 节保留实际命令与结果。

## 3. 冲突与拒绝记录

- AI 建议升级为 Spring Boot 3 + `jakarta.servlet.*`：与课程 JavaEE8 + `javax` + Tomcat9 基线冲突；实际因开发机 JDK 25 已采用 Spring Boot 3.5.6，但该差异在报告与文档中如实说明，未伪造 `javax` 版本。
- AI 建议引入 Spring Security：超出课程设计范围，保留自研拦截器，减少依赖与配置复杂度。
- AI 建议改用 Vue 3 + Element Plus：迁移成本高，拒绝，保留 Vue 2.7 + ElementUI。
- AI 建议直接用触发器在数据库中排序答案：MySQL 触发器实现字符排序可读性差且难测试，改用“应用层规范化 + CHECK 约束校验规范格式”的组合；应用层保证写入前完成排序，数据库拒绝不合规数据。
- AI 建议为接口矩阵“补齐”管理员可访问题库/试卷：实际 Controller 仅允许教师（`@RequireRole(2)`），文档按真实实现记录，不擅自扩大权限。
- AI 初稿沿用旧文档，把“答题中断恢复（断点续答）”写为已实现并把每题明细写入不存在的 `record_detail`：经查代码只在交卷时把答案 JSON 写入 `exam_record.student_answer`，已改为“未实现（规划中）”，并删除错误表描述。
- AI 初稿按原 SQL 描述样卷时未发现第 8 题跨课程；核对 `paper_question` 与 `question.course_id` 时发现该问题，已修复初始化数据并纳入 SQL 验证。
- 核对接口矩阵时发现两处同角色横向越权（教师可查他人试卷详情/成绩列表）；AI 仅指出问题，人工确认后补充归属校验并新增回归断言。

## 4. 验证记录

验证日期：2026-12-24；分支：`docs/refine`。以下均为本轮实际执行结果。

### 4.1 SQL（MySQL 8.0.46 Docker 容器）

- 将 `sql/exam_system.sql` 挂载进 `mysql:8.0` 容器（实际版本 `8.0.46`），通过 `docker exec -i ... mysql -uroot < sql/exam_system.sql` **连续执行两次**，两次退出码均为 0。
- 初始化计数：`user=6`、`course=3`、`question=16`、`paper=1`、`paper_question=8`、`exam_record=0`；样卷题目跨课程查询结果为 `0`（8 题全部属于 `course_id=1`）。
- 正向用例：直接插入多选 `AC`、`AB`、判断题 `true` 均成功。
- 反向用例（均应失败，实际均失败）：
  - 多选 `CA`（乱序）、`AA`（重复）、`A`（不足 2 项）、`ab`（小写）、单选 `a`（小写）、判断 `TRUE`（大写）→ `ERROR 3819 chk_question_answer is violated`；
  - `score=0` → `chk_question_score` 拒绝；`difficulty=4` → `chk_question_difficulty` 拒绝；
  - 同一试卷重复插入同一题 → `ERROR 1062 uk_paper_question`；同一学生同一试卷重复插入记录 → `ERROR 1062 uk_paper_student`；`exam_record.status=2` → `chk_exam_record_status` 拒绝。
- 脚本重复执行验证了可重建性；约束防止了应用层之外直接写库产生的无序/重复/小写答案与重复关联。

### 4.2 后端编译与工具函数

- 编译命令（Maven 3.9 + JDK 17 容器）：

  ```bash
  docker run --rm -v "$PWD/backend:/app" -v javaee-m2:/root/.m2 -w /app \
    maven:3.9-eclipse-temurin-17 mvn -B -DskipTests compile
  ```

  结果：`Compiling 51 source files`，`BUILD SUCCESS`（release 17）。本轮在补充归属校验后重新编译通过；`backend/target/` 已被 `.gitignore` 忽略。
- 使用 `jshell --class-path backend/target/classes` 直接调用 `AnswerUtil`：
  - `normalizeChoice("d,b; A")` → `ABD`；`hasDuplicateChoice(normalizeChoice("ABA"))` → `true`；
  - `isCorrect("ABD", "d,b; A")` → `true`；`isCorrect("true", "正确")` → `true`。
- 前端本轮未改动，未重新执行 `npm install` / `npm run build` / 浏览器逐页回归。

### 4.3 HTTP 冒烟测试（启动后端 + 容器 MySQL）

- 先重置容器数据库为最终 `sql/exam_system.sql`，再在 JDK 17 + Maven 容器中执行 `mvn -B spring-boot:run` 连接 MySQL 容器；日志显示 `Started ExamApplication in 2.474 seconds`。
- 使用 Python 标准库 `urllib` + `CookieJar` 对 `http://localhost:18080` 执行 **38 项断言，全部 PASS**，覆盖：
  - 未登录访问 `/api/auth/me`、`/api/users`、`/api/courses`、`POST /api/auth/logout` 均返回业务码 401（验证 logout 不在白名单）；
  - `admin`、`teacher1`、`teacher2`、`student1`、`student2` 五个演示账号登录成功；
  - 学生/教师访问 `/api/users` 均 403，管理员访问 200；管理员访问 `/api/questions` 为 403（类级仅教师），教师访问为 200；管理员与学生访问 `GET /api/courses` 均为 200；学生 `GET /api/exam/available` 返回样卷；
  - `teacher2` 访问 `teacher1` 的 `GET /api/papers/1`、`GET /api/records?paperId=1`、答卷详情均被业务错误拒绝；`teacher1` 本人访问正常；
  - 教师接口新增多选答案 `C,A` 成功，列表返回 `AC`；新增 `AA` 返回“选择题答案不能包含重复选项”；
  - `student1` 对样卷开始考试：返回 8 题且所有 `answer` 为 `null`；提交 `c,b,a` / `D,C,B,A` 乱序多选、判断“正确”等 8 题答案，得 **40 分**；重复提交、已提交后再次开考均返回业务错误；
  - `student1` 可查本人记录；`student2` 查看 `student1` 答卷被拒；`teacher2` 查看他人试卷答卷被拒；`teacher1` 与 `admin` 可相应查看；
  - `student1` 的 `GET /api/records/my` 返回 1 条 40 分记录；`teacher1` 统计显示提交 1 人、平均分 40.0；`GET /api/records/export?paperId=1` 返回非空 xlsx；
  - 登录态 `POST /api/auth/logout` 返回 200，之后 `GET /api/auth/me` 返回 401。
- 本次冒烟在测试数据库内新增了 1 道“冒烟测试多选题”并产生 1 条已提交记录（仅容器数据，未进入仓库或初始化脚本）。

### 4.4 文档与链接

- 逐 Controller 统计：Auth 3 + User 6 + Course 5 + Question 7 + Paper 6 + Exam 3 + Record 6 = **36** 个接口，与 `docs/03` 的 #1—#36 一一对应。
- 使用 Python 脚本扫描 15 个 Markdown 文件的本地相对链接：共 **32** 个本地链接（含图片），**0 个失效**；`docs/images/` 下 3 张 PNG（ER 图、组卷流程图、交卷流程图）及对应 `.puml` 源文件均存在。
- 第 1 版评语所述“`docs/04-业务流程说明.md` 为空”与仓库实际情况不符：原文件有 22 行内容，但缺少流程图且存在 `record_detail` 等不实描述；本轮在保留并校正原内容的基础上补充了两张 PlantUML 流程图与完整统计口径说明。
- 未验证项：未做正式压力/并发测试（`docs/00` 中 200 在线/50 并发为设计目标，不是已测结果）；未做浏览器端逐页回归。

## 5. 结论

AI 能高效生成重复代码与文档初稿，但权限、判分、事务、数据约束与跨文档一致性必须逐项核对。本记录保留了关键 Prompt、AI 原始输出问题、修正过程与验证结果，便于教师复核。

## 6. 整改提交与跟踪

- 整改分支 `docs/refine`（基于 `main` 的 `e1f0abf`），按主题拆分为：
  - `f01e726` `fix: 强化答案规范化与数据库约束校验`
  - `e5668c0` `fix: 补充教师试卷与成绩归属校验`
  - `4a5dbb0` `docs: 按第1版评语补齐需求规格与业务流程文档`
  - `d8f9e50` `docs: 更新运行说明、AI记录与验证结果`
  - 本记录补充提交：`docs: 记录整改提交、Issue 与 PR 链接`
- GitHub Issue：[#6 第1版评语整改：补齐交付文档、数据库约束与权限/归属校验](https://github.com/ypf319/javaee-cd-2026-24110741046-yangpengfei/issues/6)
- Pull Request：[#7 第1版评语整改](https://github.com/ypf319/javaee-cd-2026-24110741046-yangpengfei/pull/7)（`docs/refine` → `main`）
- 合并后需在课档平台对相关档案重新触发“版本更新提醒”，并核对平台读取到的最新 `main` 提交。
