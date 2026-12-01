# 课后服务教学管理系统

面向中小学课后服务场景的教学管理系统，管理「学校—教师—课程—班级—学生」的教学组织关系，并实现「作品上传—审核—点评—积分」的过程性评价闭环。

## 一、技术架构

| 层次 | 技术选型 |
| --- | --- |
| 管理端 Web | Vue 3.4 + Vite 5 + Element Plus 2.6 + vue-router 4（Hash 路由） |
| 移动端 H5（教师 / 家长） | Vue 3 单页应用，路由 `/m`，同一构建产物内提供 |
| 服务端 | Spring Boot 3.2 + MyBatis-Plus 3.5 + JWT + RBAC |
| 数据库 | MySQL 8.0（35 张表）+ Redis（验证码 / 令牌缓存预留） |
| 文件存储 | 本地目录 / 对象存储（图片、视频两类媒体） |
| 部署 | 前端构建为静态产物发布；后端为标准 Spring Boot 可执行 Jar |

请求链路：`Controller → Service → Mapper`，统一返回 `Result<T>`，`@RequirePerm` 做接口级权限校验，Service 层按角色 `data_scope` 做数据隔离。

## 二、目录结构

```
afterschool-service/
├── admin-web/                 # 管理端 + 移动端前端工程（Vite）
│   ├── src/api/mockdb.js      # 演示数据种子（学校/教师/班级/学生/课程/作品/积分等）
│   ├── src/api/mock.js        # Mock 数据访问实现，供静态演示降级使用
│   ├── src/api/http.js        # 真实后端 REST 适配层（默认）
│   ├── src/api/index.js       # 数据模式分发器（按 VITE_USE_MOCK 选择 mock/http）
│   ├── src/router/index.js    # 路由与登录守卫
│   ├── src/layout/            # 管理端框架布局
│   ├── src/views/             # 登录/工作台/学籍/教务/内容/激励/统计/系统/移动端
│   └── dist/                  # 构建产物（已发布）
├── backend/                   # Spring Boot 3 服务端
│   └── src/main/java/com/asc/
│       ├── common/            # Result、分页、业务异常、全局异常处理
│       ├── config/            # MyBatis-Plus、Web（拦截器 / CORS / 静态资源）
│       ├── security/          # JWT、登录上下文、@RequirePerm、鉴权拦截器
│       ├── entity/            # 30 个核心表实体
│       ├── mapper/            # MyBatis-Plus BaseMapper
│       ├── service/           # 认证、学籍、教务、内容、积分、统计、系统、移动端
│       ├── controller/        # 12 个 REST 控制器
│       └── dto/               # 登录、作品提交、审核、点评、调班、绑定、兑换等入参
└── db/
    └── schema.sql             # 35 张表 DDL + 初始化数据
```

## 三、运行方式

### 1. 数据库

```bash
mysql -uroot -p < db/schema.sql
```

脚本会创建 `after_school` 库、35 张表，并写入学校、账号、角色权限、字典、班级、课程、课程-班级、奖品、领取点、系统参数等初始化数据；同时附带联调种子数据（12 名学生、家长绑定关系、课时、作品、点评、积分账户与流水、兑换订单），导入后各列表页即有内容。

### 2. 后端

```bash
cd backend
mvn spring-boot:run
```

默认端口 `8080`，数据源、Redis 与 JWT 配置见 `src/main/resources/application.yml`。数据库密码与 JWT 密钥已改为环境变量，不再写入仓库：

```yaml
spring:
  datasource:
    url: ${DB_URL:jdbc:mysql://localhost:3306/after_school?...}
    username: ${DB_USERNAME:root}
    password: ${DB_PASSWORD:}
asc:
  jwt:
    secret: ${JWT_SECRET:...}
```

本地启动前请设置环境变量（PowerShell 示例）：

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "你的数据库密码"
$env:JWT_SECRET = "至少32位随机字符串"
mvn spring-boot:run
```

启动后可访问 `http://localhost:8080/api/auth/login` 验证：

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}'
```

### 3. 前端

```bash
cd admin-web
npm install
npm run dev      # 本地开发
npm run build    # 产物输出到 dist/
```

前端默认调用真实后端 REST 接口（`src/api/http.js`），开发环境通过 Vite 代理把 `/api` 转发到 `http://localhost:8080`。如需部署纯静态演示站，可设置 `VITE_USE_MOCK=true` 切回 `src/api/mockdb.js` 的本地演示数据（localStorage key：`asc_db_v1`），`src/api/index.js` 会按环境变量自动分发同名函数。

- `VITE_API_BASE`：可选，跨域直连后端时填写完整地址（如 `http://localhost:8080`）；留空则使用同源 `/api` 或 Vite 代理。
- `VITE_USE_MOCK=true`：仅用于 Mock 演示构建，默认不开启。
- 本地联调启动顺序：先启动 MySQL、Redis 与后端（8080），再在 `admin-web` 执行 `npm run dev`；生产构建不要配置 `localhost` 地址。

## 四、演示账号

| 角色 | 账号 | 密码 | 数据范围 |
| --- | --- | --- | --- |
| 超级管理员 | admin | 123456 | 全部数据 |
| 教务管理员 | jiaowu | 123456 | 本校数据 |
| 教师 | teacher01 / teacher02 | 123456 | 本人任教班级 |
| 家长 | parent01 | 123456 | 本人孩子 |

移动端入口：登录页「移动端体验」或顶部菜单「移动端」。家长端演示学生为 `20241001 陈子涵`，监护人手机号 `13800001111`，`parent01` 已预置绑定关系。

## 五、数据库设计（35 张表 / 7 个业务域）

| 业务域 | 表 |
| --- | --- |
| 系统域（11） | `sys_user`、`sys_role`、`sys_permission`、`sys_user_role`、`sys_role_permission`、`sys_user_token`、`sys_operation_log`、`sys_config`、`sys_dict`、`sys_dict_item`、`sys_login_log` |
| 组织域（2） | `school`、`school_class` |
| 学籍域（3） | `student`、`user_student_relation`、`bind_log` |
| 教务域（4） | `course`、`course_class`、`student_course`、`lesson` |
| 内容域（5） | `work`、`work_media`、`work_audit`、`teacher_comment`、`comment_template` |
| 激励域（5） | `point_account`、`point_log`、`prize`、`exchange_order`、`pickup_location` |
| 辅助域（5） | `notification`、`sms_code`、`download_log`、`risk_log`、`job_run` |

新增的 3 张表为 `sys_dict`、`sys_dict_item`（数据字典）与 `sys_login_log`（登录日志）。

## 六、接口清单（约 100 个）

### 认证与权限（6）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/login` | 账号密码登录，返回 JWT |
| POST | `/api/auth/wechat` | 微信授权登录 |
| POST | `/api/auth/refresh` | 刷新令牌 |
| GET | `/api/auth/me` | 当前用户信息、角色、权限 |
| PUT | `/api/auth/password` | 修改密码 |
| POST | `/api/auth/logout` | 退出登录 |

### 系统管理（24）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/system/users` | 用户分页 |
| POST | `/api/system/users` | 新增用户 |
| PUT | `/api/system/users/{id}` | 编辑用户 |
| DELETE | `/api/system/users/{id}` | 删除用户 |
| PUT | `/api/system/users/{id}/reset-password` | 重置密码 |
| PUT | `/api/system/users/{id}/status` | 启停账号 |
| GET | `/api/system/roles` | 角色列表（含权限 ID） |
| POST | `/api/system/roles` | 新增角色 |
| PUT | `/api/system/roles/{id}` | 编辑角色 |
| DELETE | `/api/system/roles/{id}` | 删除角色 |
| PUT | `/api/system/roles/{id}/permissions` | 分配权限 |
| GET | `/api/system/permissions/tree` | 权限树 |
| GET | `/api/system/dicts` | 字典列表 |
| POST | `/api/system/dicts` | 新增字典 |
| PUT | `/api/system/dicts/{id}` | 编辑字典 |
| DELETE | `/api/system/dicts/{id}` | 删除字典 |
| GET | `/api/system/dicts/{dictId}/items` | 字典项 |
| POST | `/api/system/dict-items` | 新增字典项 |
| PUT | `/api/system/dict-items/{id}` | 编辑字典项 |
| DELETE | `/api/system/dict-items/{id}` | 删除字典项 |
| GET | `/api/system/logs/operation` | 操作日志 |
| GET | `/api/system/logs/login` | 登录日志 |
| GET | `/api/system/configs` | 系统参数 |
| PUT | `/api/system/configs/{id}` | 修改参数 |

### 学籍与组织（15）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/students` | 学生分页（姓名 / 学号 / 班级） |
| GET | `/api/students/{id}` | 学生详情（含积分账户） |
| POST | `/api/students` | 新增学生 |
| PUT | `/api/students/{id}` | 编辑学生 |
| DELETE | `/api/students/{id}` | 删除学生 |
| POST | `/api/students/import` | Excel 批量导入 |
| POST | `/api/students/transfer` | 调班 |
| GET | `/api/students/export` | 导出 CSV |
| GET | `/api/classes` | 班级分页 |
| GET | `/api/classes/all` | 全部班级（下拉） |
| POST | `/api/classes` | 新增班级 |
| PUT | `/api/classes/{id}` | 编辑班级 |
| DELETE | `/api/classes/{id}` | 删除班级 |
| GET | `/api/classes/{id}/students` | 班级学生 |
| GET | `/api/schools` | 学校列表 |

### 教务（16）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/courses` | 课程分页（类别 / 教师 / 状态） |
| GET | `/api/courses/{id}` | 课程详情（班级 + 课时） |
| POST | `/api/courses` | 新增课程 |
| PUT | `/api/courses/{id}` | 编辑课程 |
| DELETE | `/api/courses/{id}` | 删除课程 |
| GET | `/api/courses/{id}/classes` | 课程已绑定班级 |
| POST | `/api/courses/{id}/classes` | 课程绑定班级 |
| DELETE | `/api/course-classes/{id}` | 解绑班级 |
| GET | `/api/lessons` | 课时计划 |
| POST | `/api/lessons` | 新增课时 |
| PUT | `/api/lessons/{id}` | 编辑课时 |
| DELETE | `/api/lessons/{id}` | 删除课时 |
| POST | `/api/lessons/generate` | 一键生成 16 节课时 |
| PUT | `/api/lessons/{id}/finish` | 完成课时 |
| GET | `/api/teachers` | 教师分页（课程数 / 班级数） |
| GET | `/api/teachers/{id}/courses` | 教师任教课程 |

### 内容与审核（17）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/works` | 作品分页（状态 / 课程 / 班级 / 关键词） |
| GET | `/api/works/{id}` | 作品详情（媒体 / 审核 / 点评） |
| POST | `/api/works` | 提交作品 |
| POST | `/api/works/{id}/audit` | 审核通过 / 驳回 |
| DELETE | `/api/works/{id}` | 删除作品 |
| GET | `/api/comments` | 点评分页 |
| POST | `/api/comments` | 发布点评（按等级发积分） |
| PUT | `/api/comments/{id}` | 编辑点评 |
| DELETE | `/api/comments/{id}` | 删除点评 |
| GET | `/api/comment-templates` | 点评模板 |
| POST | `/api/comment-templates` | 新增模板 |
| PUT | `/api/comment-templates/{id}` | 编辑模板 |
| DELETE | `/api/comment-templates/{id}` | 删除模板 |
| POST | `/api/upload` | 图片 / 视频上传 |
| GET | `/api/points/rank` | 积分榜 |

### 激励（13）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/points/rules` | 积分规则 |
| PUT | `/api/points/rules` | 修改积分规则 |
| GET | `/api/points/logs` | 积分流水 |
| GET | `/api/points/accounts` | 积分账户 |
| POST | `/api/points/adjust` | 手工调整积分 |
| GET | `/api/prizes` | 奖品列表 |
| POST | `/api/prizes` | 新增奖品 |
| PUT | `/api/prizes/{id}` | 编辑奖品 |
| DELETE | `/api/prizes/{id}` | 删除奖品 |
| GET | `/api/exchange-orders` | 兑换订单 |
| PUT | `/api/exchange-orders/{id}/handle` | 审核兑换（通过扣分 / 驳回） |
| POST | `/api/exchange` | 小程序发起兑换 |
| GET/POST/PUT/DELETE | `/api/pickup-locations` | 领取点维护 |

### 统计（7）

`GET /api/stats/overview`、`/trend`、`/course-distribution`、`/class-activity`、`/teacher-workload`、`/summary`、`/export`。

### 小程序专用（8）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/mobile/bind` | 家长绑定学号 |
| GET | `/api/mobile/parent/home` | 家长首页聚合 |
| GET | `/api/mobile/parent/works` | 孩子作品 |
| GET | `/api/mobile/parent/points` | 孩子积分 |
| GET | `/api/mobile/teacher/home` | 教师首页聚合 |
| GET | `/api/mobile/teacher/classes` | 我的班级 |
| GET | `/api/mobile/teacher/class/{classId}/works` | 班级作品 |
| POST | `/api/mobile/works` | 上传作品 |

## 七、权限与数据隔离

- 登录后签发 JWT，载荷包含 `uid`、`username`、`realName`、`schoolId`、`dataScope`、`roles`、`perms`。
- `AuthInterceptor` 拦截 `/api/**`，解析令牌写入 `UserContext`，并按 `@RequirePerm` 校验权限码。
- 角色 `data_scope`：`1` 全部、`2` 本校、`3` 本人任教班级、`4` 本人孩子。
- 教师（`data_scope=3`）查询课程与作品时，Service 层自动限定为 `course.teacher_id = 当前用户` 或 `course_class.teacher_id = 当前用户` 的课程，实现「教师仅可见自己任教班级的数据」。
- 家长端所有按学生维度的查询先校验 `user_student_relation`，越权返回 403。

## 八、作品闭环状态流转

```
提交（status=0 待审核）
   ├─ 审核通过（status=1，按积分规则发放 WORK_APPROVED 积分，写 point_log）
   │      └─ 教师点评（A/B/C，按等级发放 COMMENT_* 积分）
   └─ 审核驳回（status=2，记录 work_audit 审核意见）
积分结算 → point_account 余额更新 + student.points 冗余字段同步 → 积分兑换奖品 → 订单审核 → 扣分 + 库存扣减
```

## 九、任务书「基本要求」对照

1. 采用 Spring Boot + MyBatis-Plus + MySQL 8.0 + Redis 的前后端分离架构，接口遵循 RESTful 规范：见 `backend/pom.xml`、`application.yml`、`controller` 包。
2. 基于 RBAC 模型实现多角色权限控制，并在 Service 层做数据权限隔离：见 `security` 包与 `CourseService`、`ContentService` 的数据范围过滤。
3. 实现 Excel 批量导入学生学籍、对象存储上传作品媒体文件，支持图片 / 视频两类资源：见 `StudentService#importExcel`、`UploadService`（POI + 本地对象存储目录，可替换为 OSS）。
4. 实现作品从提交、审核、点评到积分结算的状态流转：见 `ContentService`、`PointService`。

## 十、开题报告「国内外研究现状」切入点

现有教务管理系统多集中于排课、考勤、缴费等管理性事务，对课后服务这类非学科课程缺乏过程性评价支撑；学习档案袋（portfolio）与形成性评价理论在基础教育中已有共识，但缺少落到具体系统的工程实现。本课题的切入点是把「作品档案 + 教师点评 + 积分激励」做成可运行的管理闭环。

## 十一、在线演示

- 演示地址：https://after-school-management.traesite.cn/
- 备用地址：https://roii007.github.io/after-school-management/
- 部署形态：静态站点（Vue 3 构建产物），数据由前端本地 Mock 层提供，字段与后端资源模型一致。
- 更新方式：在 `admin-web` 执行 `VITE_USE_MOCK=true npm run build`，重新发布 `dist/` 即可；GitHub Pages 备用站点同步更新 `gh-pages` 分支。
- 说明：当前部署平台仅支持静态站点与 Node.js 运行时，不提供 Java 运行环境，因此 Spring Boot 服务以源码形式交付（`backend/`），需在具备 JDK 17 + MySQL 8 + Redis 的服务器上按第三节启动；本机未安装 JDK / Maven，后端未做编译验证，首次启动请关注依赖下载与数据源配置。
