# 桂林旅游规划系统架构说明

> 核验基线：当前工作区代码与数据库脚本，2026-07-15。本文把“当前代码可确认”与“建议部署方案”分开描述；未发现的能力不会写成已实现。

## 1. 项目概述

### 1.1 定位与目标

项目名称为“桂林旅游资源业务规划系统”，面向普通游客、酒店商家和平台管理员。系统把桂林景点、住宿、门票、攻略、地图地点和路线规划集中到两个 Vue 单页应用中，由 Spring Boot 提供 REST 接口。

建设目标是解决三类问题：游客查询资料后还要在多个网站间手工组合行程；旅游地点缺少地图化展示；平台资源、商家房型和订单缺少统一管理入口。当前最有辨识度的闭环是“查询真实资源 → 地图选点或 AI 生成 → 调整路线 → 保存行程 → 生成日程 → 模拟预订门票/酒店”。证据见 `tourism/vue/src/views/RoutePlan.vue`、`tourism/springboot/src/main/java/com/guilin/tourism/controller/RoutePlanController.java`、`OrderController.java` 和 `HotelController.java`。

### 1.2 当前版本边界

- 当前工作树同时包含基础业务和课程安全增强：`security_enhancement_20260715.sql`、认证/角色拦截器、输入清理、登录失败限制及 18 项后端测试说明增强已经落入同一代码树。
- 这不是两套业务代码。基础版与增强版的精确 Git 提交、分支和标签边界在当前目录无法从有效 Git 元数据确认，答辩前应人工核对远端。
- 当前代码的新密码统一使用 BCrypt，登录只接受标准 BCrypt 哈希；历史 MD5 账号需通过邮箱重置迁移。证据：`PasswordUtil.java`、`UserServiceImpl.java`。

### 1.3 项目特点

1. 用户前台与管理/商家后台分离，复用同一后端和数据库。
2. 地图地点来自 `map_place` 与酒店表，路线在 Leaflet 上展示。
3. DeepSeek 返回自然语言和 JSON 途经点，前端再用数据库地点进行名称与坐标核验。
4. 路线以 JSON 保存，支付后的门票和酒店可写入个人日程。
5. JWT、角色拦截、Redis 验证码、登录失败锁定、输入清理和统一异常处理构成课程级安全增强。

**通俗解释：** 两个网页分别服务游客和管理人员，所有核心数据都通过同一个 Java 后端读写。AI 负责提出建议，系统自身负责核验地点、保存路线和检查权限。

**答辩表达：** “我的项目不是单纯的信息展示站，而是把旅游资源、地图规划、AI 建议、订单和个人日程串成一个可操作闭环；同时在基础业务上增加了后端鉴权和输入安全。”

## 2. 系统总体架构

### 2.1 架构模式

系统采用前后端分离的 B/S 架构，但后端分层属于“分层与直接数据访问并存”的课程实现：

- 表现层：`tourism/vue/` 用户 SPA、`tourism/admin/` 管理/商家 SPA。
- 接口层：`controller/` 接收 JSON、查询参数和文件上传。
- 业务层：登录、邮件、AI、天气和登录失败限制位于 `service/`；多数资源 CRUD、订单和行程业务直接写在 Controller。
- 数据访问层：MyBatis-Plus `BaseMapper` 与少量 `JdbcTemplate`。
- 存储层：MySQL 业务数据、Redis 临时状态与天气缓存、`files/` 上传目录。
- 外部服务：DeepSeek、OpenWeatherMap、天地图 WMTS、公共 OSRM；未发现高德地图 SDK/Web API 调用。

```mermaid
flowchart LR
    U[用户/管理员浏览器]
    UF[Vue 2 用户前台<br/>3000]
    AF[Vue 2 管理/商家后台<br/>3001 /admin/]
    C[Spring MVC Controller<br/>8082 /api]
    S[Service<br/>认证/邮件/AI/天气/登录限制]
    M[MyBatis-Plus Mapper<br/>及 JdbcTemplate]
    DB[(MySQL 8<br/>业务表)]
    R[(Redis<br/>验证码/登录失败/天气缓存)]
    D[DeepSeek Chat API]
    W[OpenWeatherMap]
    T[天地图 WMTS]
    O[公共 OSRM]
    A[高德地图 API<br/>当前未集成]

    U --> UF
    U --> AF
    UF -->|Axios /api| C
    AF -->|Axios /api| C
    C --> S
    C --> M
    S --> M
    M --> DB
    S --> R
    S --> D
    S --> W
    UF --> T
    UF --> O
    A -. 无代码调用 .- UF
```

> 图中 Controller 直接连接 Mapper 是实际结构，不代表推荐所有复杂业务都这样实现。

## 3. 真实目录结构

```text
tourism/
├─ springboot/                     Spring Boot Maven 工程
│  └─ src/main/java/com/guilin/tourism/
│     ├─ common/                   统一 Result
│     ├─ config/                   MVC、Redis、MyBatis-Plus 配置
│     ├─ controller/               18 个 REST Controller
│     ├─ dto/                      登录、注册、用户、路线等输入 DTO
│     ├─ entity/                   16 个 MyBatis-Plus 实体
│     ├─ exception/                业务异常与全局异常处理
│     ├─ interceptor/              JWT 与角色拦截器
│     ├─ mapper/                   16 个 BaseMapper
│     ├─ service/                  认证、邮件、AI、天气等业务服务
│     └─ util/                     JWT、密码、分页、输入清理
├─ vue/                            用户前台 Vue 2
│  └─ src/{components,layouts,router,store,utils,views}/
├─ admin/                          管理/商家后台 Vue 2
│  └─ src/{assets,layouts,router,store,utils,views}/
└─ database/                       基础 SQL、增量脚本、种子与触发器
docs/                              项目事实、安全、测试及答辩文档
```

项目中没有 `vo/`、`security/`、`audit/`、`trips` 或 `trip_stops` 目录/模块。上传目录由 `file.upload-path` 指定，默认 `./files/`，运行数据不得提交。

## 4. 典型请求处理流程

### 4.1 用户登录

1. `Login.vue` 向 `POST /api/auth/login` 发送账号、密码、登录方式与期望角色。
2. `LoginDTO` 做非空、长度和枚举校验。
3. `UserServiceImpl.login` 先由 `LoginAttemptService` 查询 Redis 锁定状态，再按用户名或邮箱查 `user`。
4. `PasswordUtil.matches` 验证 BCrypt，随后核对角色和账号状态。
5. 成功时 `JwtUtil` 生成 HS256 Token，前端保存到 localStorage；失败累计到 Redis，达到 5 次锁定 5 分钟。

**通俗解释：** 登录不仅比较密码，还检查“从哪个角色入口登录”和账号是否被禁用；失败太多会临时锁定。

**答辩表达：** “前端只负责收集登录信息，真正可信的用户 ID 和角色来自后端签发并验证的 JWT。”

### 4.2 创建并保存路线

1. 用户在 `RoutePlan.vue` 从地图添加地点或调用 AI。
2. 前端把途经点名称、经纬度、天次、备注、类型和顺序组装成 `RoutePlanDTO`。
3. `AuthInterceptor` 验证 JWT，`RoutePlanController.save` 使用请求属性中的用户 ID，忽略客户端身份。
4. `sanitizeRoute` 校验/清理文字，Bean Validation 校验天数、数量和坐标范围。
5. Mapper 将途经点序列化到 `route_plan.waypoints` JSON 字段。
6. 用户选择出发日期后，前端逐项调用 `/api/schedule/save` 写入 `trip_schedule`。

**通俗解释：** 当前路线站点不是一站一行数据库记录，而是按顺序放在一段 JSON 中；个人日历则拆成多条日程记录。

**答辩表达：** “路线 JSON 让课程项目快速保存复杂面板状态，但不如独立 `trip_stops` 表适合复杂查询，这是我后续会规范化的地方。”

## 5. 数据流

### 5.1 登录认证流程

```mermaid
flowchart TD
    A[输入账号密码与角色] --> B[POST /api/auth/login]
    B --> C[LoginDTO 参数校验]
    C --> D{Redis 是否锁定}
    D -- 是 --> E[返回业务码 429]
    D -- 否 --> F[按用户名或邮箱查询 user]
    F --> G{密码/角色/状态均正确}
    G -- 否 --> H[累计失败次数]
    H --> I[返回业务码 401]
    G -- 是 --> J[清除失败计数]
    J --> K[HS256 签发 JWT]
    K --> L[前端 localStorage 保存]
    L --> M[后续请求携带 Bearer Token]
```

### 5.2 AI 行程规划数据流

```mermaid
flowchart TD
    A[用户输入天数/预算/偏好] --> B[POST /api/route/ai-plan]
    B --> C[输入清理与会话 ID]
    C --> D[保存 user 消息到 ai_chat]
    D --> E[读取同 session 最近 10 条对话]
    E --> F[硬编码系统提示词 + 对话历史]
    F --> G[DeepSeek chat/completions]
    G -->|成功| H[保存 assistant 回复]
    G -->|异常| I[返回演示路线]
    H --> J[后端提取代码块 JSON]
    I --> J
    J --> K[前端以 map_place/酒店数据核验和替换地点]
    K --> L[地图与规划面板展示]
```

> DeepSeek 不直接访问数据库；当前后端也没有把景点表动态拼入 Prompt。数据库只用于对话历史，地点真实性主要由前端加载的 `map_place`/`hotel` 数据再次核验。

### 5.3 自定义行程保存流程

```mermaid
flowchart LR
    A[地图选点/调整顺序] --> B[RoutePlanDTO]
    B --> C[JWT 身份与输入校验]
    C --> D[waypoints 序列化 JSON]
    D --> E[(route_plan)]
    E --> F[选择出发日期]
    F --> G[按站点生成日程]
    G --> H[(trip_schedule)]
```

### 5.4 管理员后台流程

```mermaid
flowchart TD
    A[后台登录 admin] --> B[保存 admin_token]
    B --> C[路由守卫调用 /api/user/me]
    C --> D{后端确认 admin}
    D -- 否 --> E[退出到登录页]
    D -- 是 --> F[进入管理页面]
    F --> G[资源 CRUD/用户状态/评价审核]
    G --> H[AuthInterceptor]
    H --> I[RoleGuardInterceptor]
    I --> J[Controller 参数与业务校验]
    J --> K[Mapper/JdbcTemplate]
    K --> L[(MySQL)]
```

> 当前没有审计日志表或统一审计切面，因此管理员操作不会形成完整、可检索的审计记录。

## 6. 部署架构

### 6.1 本地开发

| 服务 | 实际端口/路径 | 说明 |
| --- | --- | --- |
| 用户前台 | `3000` | Vue CLI，代理 `/api`、`/files`，并把 `/admin` 转发到 3001 |
| 管理/商家后台 | `3001/admin/` | Vue CLI，`publicPath=/admin/` |
| Spring Boot | `8082` | REST API、上传文件访问 |
| MySQL | `3306` | 运行配置默认库名 `guilin_tour` |
| Redis | `6379` | 验证码、登录失败状态、天气缓存 |

### 6.2 建议上线拓扑

```mermaid
flowchart TB
    I[互联网用户] --> H[HTTPS 443 / Nginx]
    H --> U[用户前端静态文件 /]
    H --> A[管理前端静态文件 /admin/]
    H -->|/api /files| B[Spring Boot Jar<br/>127.0.0.1:8082]
    B --> M[(MySQL 8<br/>仅内网)]
    B --> R[(Redis<br/>仅内网)]
    B --> F[(上传目录<br/>持久化/备份)]
    B --> D[DeepSeek/OpenWeather/SMTP]
    U --> T[天地图/OSRM]
    B --> L[systemd/journald 或受控日志目录]
```

生产环境仅公开 80/443；8082、3306、6379 不对公网开放。项目当前没有现成 Nginx、systemd、Docker 或生产 profile 文件，这些属于部署准备而非已实现功能。配置变量至少包括数据库、Redis、JWT、SMTP、DeepSeek、OpenWeather、天地图和上传绝对路径。

特别注意：`application.yml` 默认激活 `local` 且导入 `application-local.yml`。本地私密文件虽然被 Git 忽略，Maven 打包时仍可能进入 JAR；生产包应从干净检出构建，设置 `SPRING_PROFILES_ACTIVE=prod`，并检查 JAR 中不含 `application-local.yml`。

## 7. 局限与待确认

- 基础脚本创建 `guilin_tourism`，运行配置和多数增量脚本使用 `guilin_tour`；当前没有经过仓库固化的一键空库迁移顺序。
- 高德地图 API 未集成；只有个别图片 URL 来自高德图片域名。
- 餐饮/购物/交通只可能作为 `map_place.category` 的通用地图地点出现，没有独立实体、Controller 或后台管理。
- 路线使用 JSON，不存在 `trips`/`trip_stops`；角色使用 `user.role` 单字段，不存在 `roles`/`user_roles`。
- 当前无审计日志、图形验证码、全局/IP/AI 限流、JWT 撤销和生产监控。
- 当前工作区 Git 版本边界、生产域名、服务器规格与最终数据库迁移顺序需要人工确认。
