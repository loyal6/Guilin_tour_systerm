![系统登录界面](readme-cover.png)

# 桂林旅游资源业务规划系统

一个面向桂林旅游场景的前后端分离全栈项目：景点、攻略、住宿、门票的浏览与预订，AI 行程规划与地图可视化，多人行程协作，以及管理后台和商家工作台。

- 后端：Java 8 语法目标 + Spring Boot 2.7.18 + MyBatis-Plus + MySQL 8 + Redis + JWT
- 前端：Vue 2.6 + Element UI + Axios + Leaflet + ECharts
- 外部服务：DeepSeek（行程规划）、OpenWeatherMap（天气）、天地图（地图瓦片）

> 本文档依据仓库源码、`tourism/database/guilin_tour.sql` 以及本地实际执行的构建、测试与运行时验证结果整理。凡本次未运行验证的内容，均明确标注「未验证」。

## 项目界面

以下截图来自本地实际运行，使用演示账号 `TEST` 与 `系统管理员`，未展示真实用户数据。截图中的天气数值为页面当时展示；本次命令行复测发现的天气接口超时问题见 2.5。部分页面图片素材带 VCG 水印，仅用于界面结构展示。

**系统首页**

![系统首页](screenshots/home.png)

图：首页主视觉、AI 路线规划入口与三步式规划引导。

**景点浏览**

![景点浏览](screenshots/scenic-gallery.png)

图：景点卡片、分类筛选、票价、地区与详情入口。

**旅行灵感与路线**

![旅行灵感与路线](screenshots/travel-inspiration.png)

图：把旅行灵感组织成路线，展示攻略封面、标题与浏览量。

**中英双语 FAQ**

![中英双语 FAQ](screenshots/faq-bilingual.png)

图：顶部可切换 `EN/中文`；FAQ 以英文界面展示规划、预订、地图和账号等 10 条常见问题。

**景点详情页**

![景点详情页](screenshots/scenic-detail.png)

图：票价、开放时间、浏览量、当地天气、用户评价与收藏/预订入口。

**地点卡片**

![地点卡片](screenshots/place-card.png)

图：地图地点卡片，展示景点简介、经纬度，以及加入行程、查看详情、去订票入口。

**酒店详情与房型**

![酒店详情页](screenshots/hotel-detail.png)

图：酒店基本信息、可订房型、价格与剩余库存。

**门票预订页**

![门票预订页](screenshots/ticket-list.png)

图：按景点与票种展示余票、价格和下单入口。

**订票模拟界面**

![订票模拟界面](screenshots/ticket-order.png)

图：确认订单、联系人、游览日期、门票数量与金额，并选择模拟支付方式；不会产生真实扣款。

**地图与 AI 路线规划**

![地图与 AI 路线规划](screenshots/route-map-ai.png)

图：地图 POI 筛选、AI 旅行助手对话，以及按天展开的行程面板。

**最终规划结果**

![最终规划结果](screenshots/route-result.png)

图：按天输出行程、交通建议与景点备忘，形成可保存或导出的完整旅行计划。

**管理后台登录页**

![管理后台登录页](screenshots/login.png)

图：管理员与商家共用登录入口，通过页签切换角色。

**管理后台首页**

![管理后台首页](screenshots/admin-dashboard.png)

图：景点、注册用户、门票订单、住宿数量统计，以及各业务管理入口。

---

## 功能概览

**用户前台（:3000）**

- 首页、景点列表与详情、攻略、住宿、门票
- 中英双语切换：顶部 `EN/中文` 按钮，当前覆盖主导航、页脚和 FAQ
- FAQ（Q&A）：10 条中英文常见问题，折叠展示，覆盖规划、预订、地图与账号
- 邮箱验证码注册、账号/邮箱登录、找回密码（图形验证码 + 邮箱验证码）
- AI 对话式行程规划，返回自然语言说明 + 可在地图展示的 waypoints
- 路线保存、行程日程、收藏、评论、个人中心
- 多人行程协作房间：邀请加入、需求提议、投票、AI 局部调整、全员确认

**管理后台（:3001/admin/）**

- 数据看板与运营统计
- 用户、景点、分类、评论、攻略、收藏、门票、订单、住宿、轮播图管理
- 安全审计日志查询与风险定位

**商家工作台（复用管理后台入口，角色 `merchant`）**

- 查看名下酒店、房型、订单
- 所有写操作在后端按 JWT 中的商家身份校验酒店归属

---

## 技术栈

| 层次 | 技术 | 版本/说明 |
|---|---|---|
| 后端框架 | Spring Boot | 2.7.18（`spring-boot-starter-parent`） |
| Web | Spring MVC | 随 Boot 2.7 |
| ORM | MyBatis-Plus | 3.5.3.1 |
| 数据库 | MySQL | 脚本由 MySQL 8.0.46 导出 |
| 缓存 | Redis | 验证码、登录锁定、天气缓存 |
| 认证 | JJWT | 0.11.5，HS256 |
| 密码 | spring-security-crypto | BCrypt |
| JSON | FastJSON2 | 2.0.32 |
| 接口文档 | Knife4j | 4.3.0（`/doc.html`，本次实测 HTTP 200） |
| 邮件 | spring-boot-starter-mail | SMTP |
| 用户前台 | Vue 2 / Vue Router 3 / Vuex 3 | 2.6.14，hash 路由 |
| UI | Element UI | 2.15.x |
| 地图 | Leaflet | 1.9.4 + 天地图 WMTS |
| 图表 | ECharts | 5.4.x |
| 构建 | Maven 3.9 / Vue CLI 5 | 本次在 Node 22.23.2 构建通过；`package.json` 未声明 `engines` |

---

## 一、项目架构

### 1.1 代码模块

| 模块 | 路径 | 说明 |
|---|---|---|
| 后端 | `tourism/springboot/` | Maven 单模块工程，入口 `com.guilin.tourism.TourismApplication` |
| 用户前台 | `tourism/vue/` | Vue CLI 工程，devServer 端口 3000 |
| 管理后台 | `tourism/admin/` | Vue CLI 工程，`publicPath: /admin/`，端口 3001 |
| 数据库脚本 | `tourism/database/guilin_tour.sql` | 建表 + 触发器 + 定时事件 + 演示数据（不含建库语句） |
| 增量迁移 | `tourism/springboot/src/main/resources/db/migration/` | 目前仅有协作房间表脚本 |
| 文档 | `docs/`、`prd.md`、`guilin-tourism-*.png`、`guilin-tourism-tfd*.html` | 需求、协作设计、架构图与变换流图 |
| 运行截图 | `screenshots/` | README「运行界面」章节使用的实际页面截图 |

### 1.2 运行时拓扑

```text
浏览器
 ├─ 用户前台  localhost:3000
 │    ├─ /api、/files  ──代理──┐
 │    └─ /admin        ──代理──┼─→ localhost:3001
 │                             │
 └─ 管理后台  localhost:3001/admin/
      └─ /api、/files ──代理──┘
                              ▼
                    Spring Boot  localhost:8082
                      ├─ MySQL   guilin_tour
                      ├─ Redis   localhost:6379 / db 0
                      ├─ DeepSeek Chat API
                      ├─ OpenWeatherMap API
                      └─ 天地图 WMTS（浏览器直接请求）
```

关键点：

- 两个前端都通过 devServer 代理 `/api` 和 `/files`，默认目标 `http://localhost:8082`，可用 `VUE_APP_API_TARGET` 覆盖。
- 天地图 Key 有两条来源：构建期 `VUE_APP_TIANDITU_KEY`，或运行时 `GET /api/map/config`。没有 Key 时前端会回退到 OSM 图层（见 `RoutePlan.vue`）。
- 后端通过 `server.port` 默认监听 8082；`spring.profiles.active` 默认 `local`，并 `optional` 导入 `classpath:application-local.yml`。

系统框架图（整体架构）如下：

![系统整体架构图](guilin-tourism-architecture.png)

图：系统整体架构图（系统框架图）。前端通过 HTTP/JSON 调用后端 REST API；后端在业务逻辑层完成 JWT 校验、预编译 SQL 与事务控制，并读写 MySQL 与 Redis。

### 1.3 后端分层与请求链路

```text
HTTP 请求
  → SecurityTraceFilter          生成/透传 X-Request-Id，写入 MDC
  → AuthInterceptor              校验 Bearer JWT，注入 userId/username/role
  → RoleGuardInterceptor         按路径 + 角色做边界校验
  → SecurityAuditInterceptor     记录写操作审计（afterCompletion）
  → Controller                   DTO 校验、参数清洗、组装 Result
  → Service / ServiceImpl        业务规则、事务
  → Mapper（MyBatis-Plus）        BaseMapper CRUD / LambdaQueryWrapper
  → MySQL
```

| 包 | 职责 | 代表类 |
|---|---|---|
| `controller` | HTTP 入口，统一返回 `Result<T>` | `AuthController`、`OrderController`、`CollaborationController` |
| `service` / `service.impl` | 业务逻辑 | `UserServiceImpl`、`DeepSeekServiceImpl`、`WeatherServiceImpl`、`CollaborationService` |
| `mapper` | 数据访问，继承 `BaseMapper<T>` | `UserMapper`、`TicketOrderMapper` |
| `entity` | 表映射 | `User`、`ScenicSpot`、`TicketOrder`、`CollaborationRoom` |
| `dto` | 请求体与校验注解 | `LoginDTO`、`RegisterDTO`、`CollaborationDTO` |
| `config` | Web/Redis/MyBatis-Plus/迁移/备份配置 | `WebMvcConfig`、`RedisConfig`、`CollaborationSchemaInitializer` |
| `interceptor` | 认证、角色、审计 | `AuthInterceptor`、`RoleGuardInterceptor` |
| `util` | JWT、BCrypt、输入清洗、分页 | `JwtUtil`、`PasswordUtil`、`InputSanitizer` |
| `exception` | 业务异常与全局处理 | `BusinessException`、`GlobalExceptionHandler` |

**注意（代码事实）**：并非所有业务都经过 Service 层。`OrderController`、`RoutePlanController`、`MapController`、`AnalyticsController` 直接使用 Mapper 或 `JdbcTemplate` 完成查询和写入。这在小型项目中可行，但业务规则会分散在 Controller 中。

### 1.4 数据模型

`guilin_tour.sql` 共 17 张表：

| 领域 | 表 |
|---|---|
| 账号 | `user` |
| 内容 | `scenic_spot`、`category`、`travel_guide`、`comment`、`favorite`、`banner`、`map_place` |
| 门票交易 | `ticket`、`ticket_order` |
| 住宿交易 | `hotel`、`hotel_room`、`hotel_order` |
| 行程 | `route_plan`、`trip_schedule`、`ai_chat` |
| 安全 | `security_audit_log` |

协作房间使用独立表 `trip_collaboration_room`（`db/migration/V20260923__trip_collaboration.sql`），**不包含在主 SQL 中**，详见 2.3 与启动章节。

脚本还包含：

- 触发器 `trg_ticket_order_cancel_restore`、`trg_hotel_order_cancel_restore`：订单变为 `cancelled` 时回补库存。
- 定时事件 `ev_cancel_expired_orders`：每分钟把超过 15 分钟的 `pending` 订单改为 `cancelled`。

### 1.5 前端结构

用户前台 `tourism/vue/src/`：

- `utils/request.js`：Axios 实例，`baseURL: '/api'`，自动加 `Authorization: Bearer <token>`；`code === 401` 时清空登录态并跳转 `/login`。
- `store/index.js`：Vuex 保存 `user` / `token`，并持久化到 `localStorage`。
- `router/index.js`：hash 路由；`/profile` 下页面通过 `meta.requiresAuth` 做前端守卫。
- `views/RoutePlan.vue`：AI 对话、地图渲染、天气展示的主页面。
- `views/TripCollaboration.vue` + `components/Trip*.vue`：协作房间、路线编辑、实时地图。

管理后台 `tourism/admin/src/`：

- `publicPath: /admin/`，hash 路由，`base: '/admin/'`。
- `utils/request.js` 同样注入 JWT（管理后台读取 `admin_token`，用户前台读取 `token`）。
- 路由覆盖 Dashboard、Analytics、Users、Scenic、Tickets、Orders、Hotels、Security 等。

---

## 二、核心实现

### 2.1 认证、授权与账号安全

**登录链路**

```text
views/Login.vue#handleLogin
  → POST /api/auth/login
  → AuthController#login
  → UserServiceImpl#login
      ├─ LoginAttemptService#assertAllowed       Redis 锁定检查
      ├─ 按 username/email 查询 user
      ├─ PasswordUtil#matches                   BCrypt 校验
      ├─ 角色必须与登录入口一致，status 必须为 1
      ├─ LoginAttemptService#recordFailure/clear
      └─ JwtUtil#generateToken                  HS256，默认 24h
  → 返回 { token, user }（password 已置空）
  → 前端写入 Vuex + localStorage
```

**受保护接口**

`AuthInterceptor` 拦截 `/api/**`，放行登录注册、景点/攻略/酒店/门票/评论列表、地图、天气、`/api/route/ai-plan` 等公开路径。校验通过后把 `userId`、`username`、`role` 写入 `request` 属性，供 Controller 使用。

**角色边界**

`RoleGuardInterceptor` 的规则（源码 `isAdminOnly` / `isAuditPath`）：

- `/api/merchant/**`：仅 `merchant`
- `/api/security/**`、评论后台列表/修改/删除：仅 `admin`
- `/api/user/**`：除 `/api/user/me`、`/api/user/me/password` 外仅 `admin`
- 对 `scenic`、`ticket`、`hotel`、`banner`、`category` 的 `add/update/delete` 写操作：仅 `admin`

**账号安全细节**

- 密码只以 BCrypt 存储；`PasswordUtil.isSupportedHash` 先用正则限制为 BCrypt 格式，避免历史明文/弱哈希被误判。
- 登录失败计数写入 Redis，键为账号的 SHA-256 摘要，默认 5 次失败锁定 5 分钟（`security.login.*`）。
- 注册必须校验邮箱验证码；角色只允许 `user` 或 `merchant`，不能自助注册 `admin`。
- 找回密码需要图形验证码 + 邮箱验证码，且新密码不能与原密码相同。
- 审计日志记录登录成功/失败、令牌拒绝、越权访问、数据写操作；`SecurityTraceFilter` 为每个请求生成 `X-Request-Id`。

**相关文件**

- `controller/AuthController.java`
- `service/impl/UserServiceImpl.java`
- `service/LoginAttemptService.java`
- `util/PasswordUtil.java`、`util/JwtUtil.java`
- `interceptor/AuthInterceptor.java`、`interceptor/RoleGuardInterceptor.java`
- `config/WebMvcConfig.java`

### 2.2 AI 行程规划

**入口**：`POST /api/route/ai-plan`（`RoutePlanController#aiPlan`），允许未登录体验，此时 `userId` 为 `null`。

处理步骤：

1. `InputSanitizer.plainText` 清洗需求文本，长度上限 2000。
2. 没有 `sessionId` 时生成 UUID。
3. `DeepSeekServiceImpl#chat` 保存用户消息，读取该会话按时间升序的前 10 条历史，调用 DeepSeek。
4. 从回复中提取 fenced JSON 代码块，解析 `waypoints`（数组或 `{title, waypoints}`）。
5. 从可见回复中移除 JSON 代码块，避免前端重复展示原始 JSON。
6. 返回 `{ sessionId, reply, waypoints, title }`。

`DeepSeekServiceImpl` 的系统提示词约束了角色、可用住宿与交通枢纽、150 字以内的可见回复，以及末尾必须输出 `title + waypoints` JSON；`placeType` 只允许 `scenic` 或 `hotel`。

失败处理：HTTP 调用异常时返回内置的桂林三日示例路线，文本带 `【演示模式】` 标记。这意味着**接口异常不会以 5xx 暴露，而是返回可展示的降级数据**，调用方需要识别该标记。

**相关文件**

- `controller/RoutePlanController.java`
- `service/impl/DeepSeekServiceImpl.java`
- `entity/AiChat.java`、`mapper/AiChatMapper.java`
- `vue/src/views/RoutePlan.vue`

### 2.3 多人行程协作

**接口**（`/api/collaboration`）

| 方法与路径 | 作用 |
|---|---|
| `GET /rooms` | 我参与的房间 |
| `POST /rooms` | 创建房间（房主自动加入） |
| `GET /rooms/{id}` | 读取房间快照 |
| `POST /rooms/{id}/actions` | 统一动作入口：`join`、`message`、`proposal`、`vote`、`generate`、`manual`、`publish`、`confirm`、`reopen` |
| `GET /rooms/{id}/events` | SSE 推送房间变更 |

**存储与并发**

- 房间的完整状态存于 `trip_collaboration_room.state_json`（MySQL JSON 列），包括成员、提议、投票、消息、路线、确认记录与历史版本。
- 写入使用数据库 compare-and-set：`UPDATE ... WHERE id=? AND version=?`，影响行数必须为 1，否则返回 409。客户端可对 `message/vote/proposal/join/manual` 自动重试最多 4 次。
- 房间上限 12 人，状态 JSON 上限 600 KB，消息保留最近 200 条，历史保留 20 条。

**业务规则**

- 加入必须提供正确邀请码，比较使用 `MessageDigest.isEqual`。
- 只有房主能 `generate`、`manual`、`publish`、`reopen`。
- 生成 AI 方案前，要求至少 2 名成员，且每名成员对所有提议完成投票；赞成票必须**严格过半**。
- AI 只允许局部修改：返回的 `changes` 必须命中已有站点与日期，不允许新增地点、换天或改变顺序；时间需符合 `HH:mm`，修改后还要通过时间递增校验。
- `publish` 再次校验草案与原路线的地点 ID、天数、顺序完全一致，防止 AI 越权重排。
- `confirm` 按当前 `revision` 记录每人确认，全员确认后进入 `CONFIRMED`。

**建表要求**

`CollaborationSchemaInitializer` 只有在配置 `collaboration.schema.init=true` 时才执行迁移脚本；仓库默认的 `application.yml` 没有该配置。因此首次使用协作功能需要：

- 手工执行 `src/main/resources/db/migration/V20260923__trip_collaboration.sql`，或
- 启动时显式设置 `collaboration.schema.init=true`。

**相关文件**

- `controller/CollaborationController.java`
- `service/CollaborationService.java`、`service/CollaborationEvents.java`
- `entity/CollaborationRoom.java`、`mapper/CollaborationRoomMapper.java`
- `vue/src/views/TripCollaboration.vue`、`vue/src/utils/roomEvents.js`

### 2.4 订单、库存与行程联动

**下单**（`OrderController#add`）

1. 校验数量 1–20、游览日期不早于今天、联系人姓名与电话格式。
2. 读取门票，要求存在、已上架、价格非空。
3. 若关联行程，先校验 `route_plan.user_id` 归属。
4. 原子扣减库存：

```sql
update ticket set stock = stock - ? where id = ? and status = 1 and stock >= ?
```

影响行数为 0 即返回 409「余票不足」。

5. 订单号、用户、景点、单价、总价、状态全部由服务端重算，忽略客户端提交的同名字段。

**支付**（`OrderController#pay`，`@Transactional`）

- 校验订单归属与 `pending` 状态。
- 超过 15 分钟：条件更新为 `cancelled`，由触发器回补库存。
- 正常支付：以 `id + userId + status='pending'` 为条件更新为 `paid`，避免并发重复支付。
- 支付成功后若该订单还没有日程，自动插入一条 `trip_schedule`（类型 `ticket`）。

**超时取消**

- 数据库事件 `ev_cancel_expired_orders` 每分钟扫描并取消超时订单。
- 取消动作触发 `trg_ticket_order_cancel_restore` / `trg_hotel_order_cancel_restore` 回补库存。
- **前提**：MySQL 必须开启 `event_scheduler`，脚本本身没有开启。

**状态机**

- 用户：`pending → cancelled`
- 管理员：`pending → cancelled`、`paid → refunded`
- 删除仅允许 `cancelled` 或 `refunded`

**相关文件**

- `controller/OrderController.java`
- `entity/TicketOrder.java`、`mapper/TicketOrderMapper.java`
- `database/guilin_tour.sql`（触发器与事件）

### 2.5 地图、天气与文件

**地图**（`MapController`）

- `GET /api/map/config`：返回天地图浏览器 Key（该 Key 会进入前端，必须配置域名白名单与调用额度）。
- `GET /api/map/places`：按关键词、分类查询 `map_place`。
- `GET /api/map/place-image/{id}`：代理数据库中登记的外链图片，限制 8 MB，按上游响应头设置图片类型（非图片时回退 `image/jpeg`），避免 Canvas 导出时跨域污染。

**天气**（`WeatherServiceImpl`）

- 按城市、坐标查询当前天气与预报。
- Redis 缓存 30 分钟。
- 外部接口异常时返回固定模拟数据，并带 `mock: true`，前端应据此提示。
- **已验证的缺陷**：`WeatherServiceImpl#doGet` 的 Apache HttpClient 未设置连接/读取超时。本次外部网络不可达时，请求 75 秒仍未返回，降级逻辑没有机会触发；需要在构建客户端时设置 `connectTimeout` / `socketTimeout`。
- 路线详情会从站点名称粗略推断城市（阳朔/龙胜/桂林）。

**文件上传**（`FileController`）

- `POST /api/file/upload`，UUID 重命名后写入 `file.upload-path`，返回 `/files/<name>`。
- 当前实现**没有**扩展名、MIME、大小校验，详见「已知限制」。

### 2.6 安全审计与运维

- `SecurityAuditService#record` 写入 `security_audit_log`，字段包括事件类型、级别、成功标记、用户、角色、IP、方法、路径、traceId。
- 审计写入失败只记录错误日志，不中断业务，也不输出请求内容。
- 每天 03:30 清理超过 `retention-days`（默认 90 天）的日志。
- `GET /api/security/**` 提供分页查询、汇总与风险定位，仅管理员。
- `DatabaseBackupService` 支持 `mysqldump` 定时备份，默认关闭（`DB_BACKUP_ENABLED=false`），保留天数与超时可配置。

### 2.7 中英双语与 FAQ

桂林入境游客较多，前台在导航层和帮助内容上提供中英切换，降低国际游客的阅读门槛。

- **语言状态**：`store/index.js` 从 `localStorage.locale` 初始化语言，非 `en` 一律回退 `zh`；`SET_LOCALE` 切换后写回 `localStorage`，刷新页面仍保持选择。
- **导航与页脚**：`layouts/MainLayout.vue` 用 `messages.zh` / `messages.en` 维护 logo、主导航、用户菜单和页脚文案；右上角按钮在当前语言为中文时显示 `EN`，在英文时显示 `中文`。
- **FAQ 页面**：`views/Faq.vue` 对应路由 `/faq`，内置 10 组中英文问答，按当前 `locale` 选择语言，用 Element UI `el-collapse` 折叠展示。内容覆盖行程规划、日程生成、模拟支付、地图降级、收藏、评价审核、找回密码、AI 不可用和语言切换。
- **当前范围**：双语覆盖主导航、页脚和 FAQ；景点、酒店、订单等业务正文仍以中文为主，不是全站 i18n。若要扩展到全站，需要把各页面的硬编码文案迁移到统一词条表。

---

## 三、启动方式

### 3.1 环境要求

| 组件 | 要求 | 本次验证情况 |
|---|---|---|
| JDK | 8+（`pom.xml` 目标 1.8） | 使用 JDK 21.0.12 编译与测试通过；JDK 8 未验证 |
| Maven | 3.6+ | 3.9.16 通过 |
| MySQL | 8.0+ | 本机 8.0.46 已连通；空库导入在临时 8.0.46 实例验证通过 |
| Redis | 5.0+ | 本机 6379 已连通；验证码接口实际读写成功 |
| Node.js | 建议 16+（`package.json` 未声明 `engines`） | 22.23.2 构建通过 |
| 邮箱 SMTP | 注册/找回密码需要 | 未验证（无可用邮箱凭据） |
| 外部 Key | DeepSeek、OpenWeatherMap、天地图 | DeepSeek 实测成功；天气接口超时；天地图 Key 下发成功（值不公开） |

### 3.2 初始化数据库

本脚本是 Navicat 导出的表结构与数据，**不包含 `CREATE DATABASE` / `USE`**，需要先建库再指定库导入：

```bash
# 1. 建库（库名必须与 DB_URL 中的库名一致）
mysql -u <user> -p -e "CREATE DATABASE IF NOT EXISTS guilin_tour CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"

# 2. 导入表结构与演示数据
mysql -u <user> -p --default-character-set=utf8mb4 guilin_tour < tourism/database/guilin_tour.sql
```

`application.yml` 的默认连接库名就是 `guilin_tour`。随后按需处理：

```sql
-- 超时订单自动取消依赖事件调度器；脚本不会自动开启
SET GLOBAL event_scheduler = ON;
```

```bash
# 如使用多人协作功能，执行房间表迁移
mysql -u <user> -p guilin_tour < tourism/springboot/src/main/resources/db/migration/V20260923__trip_collaboration.sql
```

`SET GLOBAL` 在 MySQL 重启后失效，生产环境应写入配置文件。也可在启动后端时设置 `collaboration.schema.init=true`，由 `CollaborationSchemaInitializer` 执行迁移。

> `guilin_tour.sql` 已完成字段级脱敏：46 个用户的 `username` 改为 `user01`…`user46`，`password` 统一替换为不可用的占位 BCrypt，邮箱改为 `@example.com`，手机号改为 `00000000000`，订单联系人/住客姓名改为占位文本，审计日志的用户名与 IP 分别映射为 `demo-user-*` 和 RFC 5737 文档网段。表数、行数、INSERT 条数均未变化；**原演示口令已不可用**，首次部署需重新创建或重置账号。
>
> 本次在临时 MySQL 8.0.46 空库实际导入成功：17 张表、1,047 条 INSERT、2 个触发器、1 个事件，耗时约 3.6 秒。脱敏前的 Git 历史仍含原始数据，公开前必须处理（见「已知限制」）。

### 3.3 配置环境变量

所有真实配置都通过环境变量注入，仓库只保留占位符。完整清单见根目录 `.env.example` 与 `tourism/springboot/src/main/resources/application-example.yml`。

| 变量 | 作用 | 必需 |
|---|---|---|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | MySQL 连接 | 是 |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` | Redis 连接 | 是（验证码、登录锁定、天气缓存） |
| `JWT_SECRET` | HS256 密钥，至少 32 字节 | 是 |
| `MAIL_USERNAME` / `MAIL_PASSWORD` / `MAIL_HOST` / `MAIL_PORT` | 邮件验证码 | 注册/找回密码时必需 |
| `DEEPSEEK_API_KEY` / `DEEPSEEK_BASE_URL` / `DEEPSEEK_MODEL` | AI 规划 | 否（缺失时走演示路线） |
| `OPENWEATHER_API_KEY` / `WEATHER_BASE_URL` | 天气 | 否（缺失时返回模拟天气） |
| `TIANDITU_API_KEY` | 后端下发给前端的地图 Key | 否（缺失时前端回退 OSM） |
| `VUE_APP_TIANDITU_KEY` | 前端构建期地图 Key | 否 |
| `VUE_APP_API_TARGET` | 前端代理目标，默认 `http://localhost:8082` | 否 |
| `FILE_UPLOAD_PATH` | 上传目录 | 否；访问前缀在 `WebMvcConfig` 中固定为 `/files/` |
| `DB_BACKUP_*` | 数据库备份 | 否，默认关闭 |

PowerShell 示例（值请自行替换，不要提交）：

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/guilin_tour?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false"
$env:DB_USERNAME = "tourism_app"
$env:DB_PASSWORD = "<your-password>"
$env:REDIS_HOST = "localhost"
$env:JWT_SECRET = "<at-least-32-bytes-random-string>"
$env:MAIL_USERNAME = "<sender@example.com>"
$env:MAIL_PASSWORD = "<smtp-app-password>"
$env:DEEPSEEK_API_KEY = "<key>"
$env:OPENWEATHER_API_KEY = "<key>"
$env:TIANDITU_API_KEY = "<domain-restricted-key>"
```

本地也可以使用被 `.gitignore` 忽略的 `application-local.yml`；`application.yml` 通过 `spring.config.import` 以 optional 方式导入它。

### 3.4 启动后端

```bash
cd tourism/springboot
mvn spring-boot:run
```

默认地址 `http://localhost:8082`。接口文档配置为 Knife4j，路径 `/doc.html`，本次实测返回 HTTP 200，无需额外设置 `spring.mvc.pathmatch.matching-strategy`。

### 3.5 启动用户前台

```bash
cd tourism/vue
npm install
npm run serve
```

访问 `http://localhost:3000`。`/api`、`/files` 会代理到 8082，`/admin` 代理到 3001。

### 3.6 启动管理后台

```bash
cd tourism/admin
npm install
npm run serve
```

访问 `http://localhost:3001/admin/`。管理员与商家都从该入口登录，前端会校验返回的 `user.role` 与入口角色是否一致。

仓库不预置可公开使用的管理员口令。演示数据中的密码已替换为不可用占位哈希，不能直接登录。首次部署需要在数据库中受控写入新的 BCrypt 哈希，或由已有管理员调用 `POST /api/user/add` 创建；不要恢复旧口令。

### 3.7 启动后自检

```bash
# 公开接口，应返回 code=200
curl http://localhost:8082/api/scenic/list
curl http://localhost:8082/api/banner/list
curl http://localhost:8082/api/map/places

# 登录，应返回 token 与 user
curl -X POST http://localhost:8082/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"<user>","password":"<password>","loginType":"account","role":"user"}'

# 携带 token 访问受保护接口
curl http://localhost:8082/api/user/me -H "Authorization: Bearer <token>"

# 未携带 token 访问受保护接口，应返回 401
curl -i http://localhost:8082/api/user/me
```

---

## 四、测试结果

### 4.1 后端单元测试

执行时间：2026-12-05；环境：Windows 11、JDK 21.0.12、Maven 3.9.16。

```bash
cd tourism/springboot
mvn -B clean test
```

结果：

| 指标 | 数值 |
|---|---|
| 测试类 | 13 |
| 用例总数 | 30 |
| 失败 | 0 |
| 错误 | 0 |
| 跳过 | 0 |
| 构建结果 | BUILD SUCCESS |
| 总耗时 | 约 52 秒 |

覆盖范围：

- 控制器：`CommentController`、`FavoriteController`、`UserController`
- 参数校验：`RequestValidationTest`
- 权限边界：`RoleGuardInterceptor`
- 安全组件：`CaptchaServiceImpl`、`EmailCodeServiceImpl`、`LoginAttemptService`、`SecurityAuditService`
- 账号逻辑：`UserServiceImpl`（重置密码写入 BCrypt、清理登录锁定）
- 工具类：`InputSanitizer`、`PasswordUtil`
- 运维：`DatabaseBackupService`

### 4.2 前端构建

| 工程 | 命令 | 结果 | 耗时 |
|---|---|---|---|
| 用户前台 | `npm run build` | 成功，生成 `dist/` | 约 57 秒 |
| 管理后台 | `npm run build` | 成功，生成 `dist/` | 约 47 秒 |

### 4.3 运行时验证（本次实测）

验证时间：2026-12-05；方式：本机启动后端、两个前端，并用 HTTP 请求与临时 MySQL 空库导入复核。

| 验证项 | 操作 | 结果 |
|---|---|---|
| 后端启动 | `mvn -B spring-boot:run`（默认 `local` profile） | 启动成功，8082 监听 |
| 公开查询接口 | `/api/scenic/list`、`/api/banner/list`、`/api/map/places`、`/api/map/config`、`/api/category/list`、`/api/guide/list`、`/api/hotel/list`、`/api/ticket/list`、`/api/comment/list` | 均为 HTTP 200 且 `code=200` |
| 受保护接口 | `/api/user/me`、`/api/analytics/overview`、`/api/security/logs`、`/api/route/my-list`（不带 token） | 均为 HTTP 401，body `{"code":401,"message":"未授权，请先登录"}` |
| Knife4j | `GET /doc.html` | HTTP 200，返回 1,892 字节 |
| Redis | `GET /api/auth/password-reset/captcha` | HTTP 200，返回 `captchaId` 与 base64 PNG，证明 Redis 读写正常 |
| 业务异常约定 | 错误账号登录 `probe_not_exist/WrongPass123` | **HTTP 200**，body `{"code":401,"message":"账号或密码错误"}`；与拦截器的真实 401 不同 |
| 参数校验 | 非法注册请求 | HTTP 200，body `code=400`，提示「验证码必须为6位数字」；`role:"admin"` 未被接受 |
| AI 规划 | `POST /api/route/ai-plan` | 约 2 秒返回 200，含 `reply`、`waypoints`、`title`；代码路径会写入 `ai_chat`（未单独核对入库行数） |
| 天气 | `GET /api/weather/current?city=Guilin` | **75 秒仍未返回**，客户端超时；见 2.5 的超时缺陷 |
| 用户前台 | `npm run serve`，访问 `/` 与 `/#/scenic` | 3000 监听，均返回 200；`/api/banner/list` 经 devServer 代理返回后端数据 |
| 管理后台 | `npm run serve`，访问 `/admin/` | 3001 监听，返回 200 |
| SQL 空库导入 | 临时 MySQL 8.0.46 实例导入脱敏脚本 | 成功；17 表、1,047 条 INSERT、2 触发器、1 事件，约 3.6 秒 |
| 取消回补触发器 | 事务内把订单改为 `pending → cancelled` 后回滚 | 库存 `994 → 996 → 994`，触发器生效且回滚正确 |
| 超时取消事件 | 查看 `ev_cancel_expired_orders` | `ENABLED`，每 1 分钟执行；取消 `create_time` 超过 15 分钟的 `pending` 订单 |

说明：本次临时实例的 `event_scheduler` 为 `ON`，事件在导入后即处于可执行状态；脚本本身没有设置该变量，MySQL 默认值仍应视为 `OFF`。

### 4.4 未覆盖与未验证

- 现有测试是 Mockito 单元测试，**未启动 Spring 容器，也未连接真实 MySQL/Redis**；上面的运行时结论来自手工 HTTP 与数据库验证，不是自动化集成测试。
- 没有覆盖：订单与库存并发、协作房间并发、DeepSeek 返回异常 JSON、地图图片代理、文件上传、JWT 工具、`AuthInterceptor` 的完整分支。
- 没有前端单元测试、接口集成测试或端到端测试；前端只验证了页面与代理可访问，未逐页操作。
- 未验证：SMTP 实际发信、支付渠道回调、浏览器端完整业务流程、JDK 8 运行。
- `mvn test` 在 JDK 21 上通过，但项目声明目标为 Java 8，建议在 JDK 8 上再跑一次。

---

## 五、已知限制与公开前检查

以下均可在源码中直接核对，按影响排序：

1. **文件上传缺少校验**：`FileController#upload` 直接取客户端文件名后缀并落盘，未校验扩展名、MIME、大小；`WebMvcConfig` 又把 `./files/` 映射为静态资源。生产环境应增加白名单、大小上限，并放在独立域名或对象存储。
2. **CORS 过宽**：`WebMvcConfig#addCorsMappings` 使用 `allowedOriginPatterns("*")` 且 `allowCredentials(true)`，生产环境应收窄到明确域名。
3. **JWT 存在 localStorage**：前端把 token 持久化在 `localStorage`，一旦发生 XSS 可直接被读取。可评估改为 HttpOnly Cookie + CSRF 防护。
4. **SQL 日志输出到控制台**：`application.yml` 配置了 `log-impl: StdOutImpl`，生产环境应关闭或改为文件日志。
5. **脱敏只覆盖工作区，Git 历史仍含原始数据**：`guilin_tour.sql` 工作区文件已完成字段级脱敏，但历史提交 `375a6eb` 中的旧 blob 仍包含原始邮箱、手机号和密码哈希。直接公开仓库会通过历史泄露；公开前必须重写历史（如 `git filter-repo`）或改用全新仓库。
6. **天气请求没有超时**：`WeatherServiceImpl#doGet` 未设置连接/读取超时，外部网络不可达时请求会长期挂起，降级逻辑无法触发（本次实测 75 秒未返回）。
7. **协作表默认不自动创建**：主 SQL 没有 `trip_collaboration_room`，自动初始化开关默认未开启。
8. **超时订单依赖 MySQL 事件**：`event_scheduler` 默认关闭，脚本未开启；关闭时订单不会自动取消，库存也不会回补。事件每 1 分钟执行，取消 `create_time` 超过 15 分钟的 `pending` 订单。
9. **AI 与天气的降级是静默的**：AI 返回 `【演示模式】`，天气返回 `mock: true`，前端需要显式提示，否则用户会误以为是真实结果。
10. **部分业务绕过 Service 层**：订单、路线、地图、统计逻辑集中在 Controller，后续维护和测试成本较高。
11. **旧文档不一致**：`tourism/README.md` 仍写着 `guilin_tourism.sql`、13 张表等旧信息，与当前代码不符；本 README 为准。
12. **未声明许可证**：仓库没有 `LICENSE` 文件，公开前需明确授权方式。

---

## 六、目录结构

```text
tourism_guilin_system/
├── README.md                     # 本文件
├── readme-cover.png              # 系统登录界面 / README 首图
├── .env.example                  # 环境变量占位清单
├── AGENTS.md                     # 协作与修改规范
├── prd.md                        # 需求说明
├── docs/                         # 设计与协作文档
├── guilin-tourism-architecture.png # 系统整体架构图
├── guilin-tourism-transform-flow.png # 系统变换流图（TFD）
├── guilin-tourism-tfd*.png/html  # 旧版数据流图及其源文件
├── screenshots/                  # 实际运行界面截图
├── backups/                      # 备份输出（忽略提交）
├── logs/                         # 运行日志（忽略提交）
└── tourism/
    ├── database/
    │   └── guilin_tour.sql       # 建表、触发器、事件、演示数据
    ├── springboot/
    │   ├── pom.xml
    │   └── src/
    │       ├── main/java/com/guilin/tourism/
    │       │   ├── controller/   # 20 个控制器
    │       │   ├── service/      # 业务接口与实现
    │       │   ├── mapper/       # MyBatis-Plus Mapper
    │       │   ├── entity/       # 18 个实体
    │       │   ├── dto/          # 请求 DTO
    │       │   ├── config/       # Web、Redis、迁移、备份
    │       │   ├── interceptor/  # 认证、角色、审计
    │       │   ├── util/         # JWT、BCrypt、清洗
    │       │   └── exception/    # 全局异常
    │       ├── main/resources/
    │       │   ├── application.yml
    │       │   ├── application-example.yml
    │       │   └── db/migration/ # 协作房间增量脚本
    │       └── test/java/        # 13 个测试类
    ├── vue/                      # 用户前台 :3000
    └── admin/                    # 管理后台 :3001/admin/
```

## 七、系统变换流图（TFD）

![桂林旅游系统变换流图（TFD）](guilin-tourism-transform-flow.png)

图：桂林旅游系统变换流图（TFD）。游客与注册用户发起注册、查询、互动、行程规划、预订支付等业务流，管理员与商家分别进入运营管理和酒店管理；数据落在用户库、旅游内容库、互动信息库、行程规划库、票务库与酒店业务库。
