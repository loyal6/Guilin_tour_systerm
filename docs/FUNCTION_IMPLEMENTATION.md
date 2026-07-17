# 桂林旅游规划系统功能实现说明

> “完成情况”只依据当前代码。接口明细见 `docs/API_OVERVIEW.md`，表结构见 `docs/DATABASE_DESIGN.md`。

## 1. 用户注册、登录与个人账号

| 项目 | 实际实现 |
| --- | --- |
| 模块名称 | 用户认证与账号资料 |
| 功能目标 | 邮箱验证注册，按账号/邮箱和角色登录，通过图形验证码与邮箱验证码重置密码，维护本人资料和密码 |
| 使用角色 | `user`、`merchant`、`admin`；公开注册只允许 `user` 或 `merchant` |
| 前端入口 | 用户端 `Login.vue`；后台 `Login.vue`；用户个人中心 `MyInfo.vue`；后台 `Profile.vue` |
| 后端接口 | `/api/auth/email-code`、`/login`、`/register`、`/password-reset/captcha`、`/password-reset/email-code`、`/password-reset`；`/api/user/me`、`/me/password` |
| Controller | `AuthController`、`UserController` |
| Service | `UserServiceImpl`、`EmailCodeServiceImpl`、`LoginAttemptService` |
| Mapper | `UserMapper`；验证码和登录失败状态不进 MySQL |
| 数据库/Redis | `user`；`tourism:email:code:*`、`tourism:email:rate:*`、登录失败/锁定键 |
| 核心流程 | 邮件验证码 3 分钟有效、同邮箱 60 秒间隔；密码重置先核验 5 分钟有效的一次性图形验证码，再发送独立用途的邮箱验证码；登录校验密码、角色、状态，签发 JWT |
| 关键位置 | `dto/LoginDTO.java`、`RegisterDTO.java`、`util/JwtUtil.java`、`util/PasswordUtil.java` |
| 完成情况 | **基本完成**。账号/邮箱登录、验证码注册、图形与邮箱双重验证重置密码、个人资料、禁用账号拒绝登录均有实现 |
| 答辩演示 | 用普通账号成功登录；故意输错密码；展示响应 Token 但不公开完整值；进入个人中心改昵称 |
| 可能问题 | Token 在 localStorage；公开注册可选择 merchant；无服务端注销黑名单；历史 MD5 账号需通过重置密码迁移 |

密码事实必须准确表达：`PasswordUtil.encode` 使用 `BCryptPasswordEncoder` 生成带随机盐的 60 字符哈希，`matches` 只接受标准 BCrypt 格式。数据库 `password` 长度 255 足够保存 BCrypt。历史 MD5 无法直接还原，需通过邮箱重置密码迁移。退出登录由两个 Vuex store 删除 localStorage 中的 Token 和用户对象，后端没有注销接口。

**通俗解释：** 验证码只在 Redis 临时保存，密码不会明文保存；登录成功后浏览器拿到一张有期限的身份凭证。

**答辩时怎么讲：** “当前版本使用 BCrypt 存储和校验密码；算法自带随机盐且成本可调。历史 MD5 账号不再接受登录，需要通过邮箱验证重置为 BCrypt。”

## 2. 角色与权限管理

| 项目 | 实际实现 |
| --- | --- |
| 模块名称 | JWT 身份认证、单角色权限和对象归属 |
| 功能目标 | 阻止未登录访问个人接口，限制普通用户、商家、管理员的操作边界 |
| 使用角色 | `user`：游客业务；`merchant`：归属酒店/房型/订单；`admin`：平台管理 |
| 前端入口 | 用户登录角色切换；后台路由守卫与菜单；商家工作台 |
| 后端接口 | 所有 `/api/**` 经拦截器；公开接口由 `WebMvcConfig` 排除 |
| Controller | 各 Controller 使用请求属性 `userId`、`role` 做二次校验 |
| Service | `UserServiceImpl` 在登录时核对入口角色 |
| Mapper | 用户角色直接来自 `user.role` |
| 数据库表 | `user`，没有 `roles`/`user_roles` |
| 核心流程 | `AuthInterceptor` 验证 Bearer JWT并写入可信身份；`RoleGuardInterceptor` 限制商家路径、评价审核和平台 CRUD |
| 关键位置 | `config/WebMvcConfig.java`、`interceptor/AuthInterceptor.java`、`RoleGuardInterceptor.java`、后台 `router/index.js` |
| 完成情况 | **基本完成**。关键后台边界和多处对象归属已实现，但策略未覆盖所有接口 |
| 答辩演示 | 普通用户直接请求 `/api/user/list` 得到 403；商家只能看到本人酒店；后台篡改 URL 仍由后端拒绝 |
| 可能问题 | 收藏详情/修改/删除缺少归属校验；上传接口仅要求登录；权限策略分散；公开注册 merchant 无审批 |

`auditor` 已删除：`remove_auditor_role_20260715.sql` 删除该角色账号并收紧 CHECK，前后端实际角色只有三种。评价审核由 `admin` 完成。

**答辩时怎么讲：** “前端隐藏菜单只改善体验，真正权限控制在后端拦截器和对象归属判断；这可以防止用户手工拼 URL 绕过页面。”

## 3. 旅游资源管理

| 项目 | 实际实现 |
| --- | --- |
| 模块名称 | 分类、景点、酒店/民宿、门票、攻略与轮播 |
| 功能目标 | 为用户提供查询、分页、筛选和详情，为管理员提供基础 CRUD |
| 使用角色 | 公开查询；admin 管理平台资源；攻略作者可管理本人攻略；merchant 管理已分配酒店的部分资料 |
| 前端入口 | `Scenic.vue`、`ScenicDetail.vue`、`Hotel.vue`、`HotelDetail.vue`、`Ticket.vue`、`Guide.vue`；后台同名管理页 |
| 后端接口 | `/api/scenic`、`category`、`hotel`、`ticket`、`guide`、`banner` |
| Controller | `ScenicController`、`CategoryController`、`HotelController`、`TicketController`、`GuideController`、`BannerController` |
| Service | 这些 CRUD 多数没有独立 Service，Controller 直接调用 Mapper |
| Mapper | 对应 `BaseMapper`；景点、票、酒店查询使用 LambdaQueryWrapper |
| 数据库表 | `category`、`scenic_spot`、`hotel`、`hotel_room`、`ticket`、`travel_guide`、`banner` |
| 核心流程 | 列表分页/状态过滤 → 详情；管理员增删改；商家仅维护本人酒店和房型库存 |
| 关键位置 | `controller/*Controller.java`；前后台 `src/views/` |
| 完成情况 | **基本完成**。景点、酒店、门票、攻略、分类和轮播均可展示与维护 |
| 答辩演示 | 景点按关键词/分类查询；进入详情看天气与评价；后台修改景点后刷新前台 |
| 可能问题 | 多个 CRUD 直接接收 Entity；分类等字段校验较少；删除缺少关联检查；攻略浏览量带随机基数逻辑 |

餐饮信息没有独立实体、接口或后台管理。路线地图可显示 `map_place.category=restaurant` 的通用地点，但这不等于已完成餐饮管理模块。

**答辩时怎么讲：** “资源查询和后台维护是完整的主干，但后端部分简单 CRUD 为课程进度直接写在 Controller，复杂化后应提取 Service 和 DTO。”

## 4. 地图模块

| 项目 | 实际实现 |
| --- | --- |
| 模块名称 | Leaflet 旅游资源地图与驾车路线 |
| 功能目标 | 展示地点标记、切换底图、选点入行程、按天绘制路线 |
| 使用角色 | 公开可体验；保存路线需登录 |
| 前端入口 | 用户端 `/route`，`RoutePlan.vue` |
| 后端接口 | `/api/map/config`、`/map/places`、`/map/place-image/{id}`；酒店列表补齐酒店点 |
| Controller | `MapController`、`HotelController` |
| Service | 无独立地图 Service |
| Mapper | `MapPlaceMapper`、`HotelMapper` |
| 数据库表 | `map_place`、`hotel` |
| 核心流程 | 加载地点 → 坐标转换 → Leaflet 标记 → 选点 → OSRM 请求几何 → Polyline 绘制 |
| 关键位置 | `RoutePlan.vue` 的 `loadMapConfig`、`initMap`、`switchLayer`、`loadPlaces`、`drawRoute` |
| 完成情况 | **基本完成**。天地图/OSM、标记、路线和缺 Key 降级均已编码 |
| 答辩演示 | 切换标准/卫星/地形/简洁底图；筛选标记；加入地点；移动站点顺序观察路线变化 |
| 可能问题 | 天地图 Key 暴露于浏览器；公共 OSRM 无 SLA；坐标转换与外部瓦片依赖网络；高德未集成 |

技术分工如下：

- 天地图：前端直接加载 WMTS 瓦片，Key 来自 `VUE_APP_TIANDITU_KEY` 或 `/api/map/config`。
- OpenStreetMap：天地图 Key 缺失时的简洁底图。
- OSRM：浏览器直接请求 `router.project-osrm.org`，获取驾车 GeoJSON。
- 高德地图：**未发现 SDK/Web API 调用**；脚本里的 `store.is.autonavi.com` 仅为图片 URL。
- 经纬度：来自 `map_place` 和 `hotel`；AI 返回点会用数据库地点匹配并替换，避免直接信任模型坐标。

**答辩时怎么讲：** “地图不是 AI 随便画点。页面先加载数据库地点，AI 结果要通过名称匹配，路线几何再交给 OSRM；底图由天地图提供。”

## 5. 自定义路线与个人日程

| 项目 | 实际实现 |
| --- | --- |
| 模块名称 | 路线规划、保存和日程生成 |
| 功能目标 | 支持手工选点、天次分组、站点排序、保存修改删除和按日期生成日程 |
| 使用角色 | 任意用户可规划草稿；持久化需登录；管理员只能读取路线详情，不能替用户删除 |
| 前端入口 | `RoutePlan.vue`、`MyTrips.vue`、`MySchedules.vue` |
| 后端接口 | `/api/route/save|my-list|update|detail|delete`；`/api/schedule/*` |
| Controller | `RoutePlanController`、`ScheduleController` |
| Service | 无独立路线 Service；天气详情调用 `WeatherService` |
| Mapper | `RoutePlanMapper`、`TripScheduleMapper` |
| 数据库表 | `route_plan`、`trip_schedule`；不存在 `trips`、`trip_stops` |
| 核心流程 | 前端途经点数组 → JSON 保存；数组顺序/`sortOrder` 保留站点顺序；选择日期后逐项生成日程 |
| 关键位置 | `RoutePlanDTO.java`；`RoutePlan.vue` 的 `move`、`savePlan`、`generateSchedule`、`clearPlan` |
| 完成情况 | **已完成课程核心流程**。新增、修改、删除、排序、一键清除、日程增改删均有实现 |
| 答辩演示 | 地图添加 3 个地点 → 调整顺序/天次 → 保存 → 生成日程 → 在“我的日程”编辑一项 |
| 可能问题 | JSON 站点难以 SQL 查询；保存路线未计算 `totalDistance`；批量生成日程由前端多请求完成，非单事务 |

停留时间不是 `trip_stops` 字段。路线途经点可带距离、交通方式和预计时长，个人日程用 `start_time/end_time` 表示具体时间。

**答辩时怎么讲：** “排序靠途经点数组顺序和 `sortOrder` 保存；日历展示使用独立 `trip_schedule`，所以路线规划状态和每天的执行安排可以分开维护。”

## 6. DeepSeek AI 行程规划

| 项目 | 实际实现 |
| --- | --- |
| 模块名称 | AI 对话规划与结构化途经点导入 |
| 功能目标 | 将天数、人数、预算和偏好转换为路线概览与结构化地点 |
| 使用角色 | 匿名也可调用，登录用户可继续保存 |
| 前端入口 | `RoutePlan.vue` AI 面板与快捷条件 |
| 后端接口 | `POST /api/route/ai-plan` |
| Controller | `RoutePlanController.aiPlan` 解析 Markdown JSON 代码块 |
| Service | `DeepSeekServiceImpl.chat`、`callDeepSeek`、`buildMessages` |
| Mapper | `AiChatMapper` 保存/读取会话历史 |
| 数据库表 | `ai_chat`；旅游资源表当前不直接加入 Prompt |
| 核心流程 | 保存用户消息 → 读取最近 10 条会话 → 组织固定系统 Prompt → 调 DeepSeek → 保存回复 → 提取 `title/waypoints` → 前端数据库核验地点 |
| 关键位置 | `DeepSeekServiceImpl.SYSTEM_PROMPT`、`RoutePlanController.aiPlan`、`RoutePlan.vue.importWaypoints` |
| 完成情况 | **基本完成**。真实 API 和失败演示路线均有代码，结构化导入有容错 |
| 答辩演示 | 输入“3 天、两人、舒适型、山水经典” → 展示回复与自动导入站点 → 说明数据库核验替换提示 |
| 可能问题 | 匿名无配额；Prompt 的典型资源是硬编码，不是数据库动态检索；异常静默降级；JSON 解析依赖模型格式 |

AI 不直接访问 MySQL。更精确地说：后端把固定规则和对话历史交给模型；前端随后用已从后端取得的 `map_place`/`hotel` 数据核验模型地点。若答辩老师问“AI 如何使用数据库景点”，应回答“当前是生成后核验，不是 RAG；下一步可由后端查询候选资源后再放入 Prompt”。

超时配置为连接/连接池 10 秒、读取 45 秒。异常时返回带“演示模式”的预设路线，天气也有模拟数据回退，因此演示成功不等同于外部 API 一定调用成功。

## 7. 评价、攻略内容与收藏

| 项目 | 实际实现 |
| --- | --- |
| 模块名称 | 评价审核、Markdown 攻略和收藏 |
| 功能目标 | 用户提交内容，管理员审核评价，用户收藏资源 |
| 使用角色 | 登录用户提交；admin 审核/删除；公开用户看已通过评价 |
| 前端入口 | `ScenicDetail.vue`、`MySchedules.vue`、`GuideDetail.vue`、`MyFavorites.vue`、后台 `Comments.vue` |
| 后端接口 | `/api/comment/*`、`/api/guide/*`、`/api/favorite/*` |
| Controller | `CommentController`、`GuideController`、`FavoriteController` |
| Service | 无独立 Service |
| Mapper | `CommentMapper`、`TravelGuideMapper`、`FavoriteMapper` |
| 数据库表 | `comment`、`travel_guide`、`favorite` |
| 核心流程 | 评价清理文本并以状态 0 入库 → admin 设为 1/2；攻略 Markdown 经前端 `sanitizeHtml` 后显示 |
| 关键位置 | `InputSanitizer.java`、`vue/src/utils/sanitize.js`、`CommentController.add/update` |
| 完成情况 | **评价基本完成；收藏部分完成** |
| 答辩演示 | 提交评价 → 后台审核 → 前台显示；展示脚本输入被拒绝或清理 |
| 可能问题 | 收藏 IDOR；攻略服务端输入未统一清理；通用消毒器不是成熟白名单库；没有独立留言/反馈模块 |

评价目标通过 `target_type` 区分 `spot/guide/hotel`。管理员页面可公开、驳回、删除。项目未发现留言/反馈 Controller、表或页面，应标记为尚未实现。

## 8. 后台管理与商家工作台

| 项目 | 实际实现 |
| --- | --- |
| 模块名称 | 平台后台与商家经营管理 |
| 功能目标 | 管理用户和内容，展示统计；商家维护归属酒店、房型库存和订单状态 |
| 使用角色 | admin、merchant |
| 前端入口 | 后台 `/admin/`：Dashboard、Analytics、Users、Profile、Scenic、Category、Comments、Guides、Favorites、Tickets、Orders、Hotels、Banners、Merchant |
| 后端接口 | 管理 CRUD、`/api/analytics/overview`、`/api/merchant/**` |
| Controller | `AnalyticsController`、`UserController`、`MerchantController` 及资源 Controller |
| Service | 无统一后台 Service |
| Mapper | 用户、资源、订单、房型 Mapper；统计使用固定 `JdbcTemplate` SQL |
| 数据库表 | 相关业务表，无后台专用表 |
| 核心流程 | 路由守卫验证 `/user/me` → 后端角色拦截 → 管理操作；商家每次按 JWT 用户 ID 和酒店归属过滤 |
| 关键位置 | `admin/src/router/index.js`、`AdminLayout.vue`、`Users.vue`、`Profile.vue`、`Merchant.vue` |
| 完成情况 | **基本完成**。用户启停、资料/改密、资源管理、评价审核、分析概览和商家隔离已实现 |
| 答辩演示 | 管理员禁用非当前账号；修改景点；审核评价；商家只看到分配酒店与本店订单 |
| 可能问题 | 后台 Favorites 页面对应后端权限不完整；无审计日志；部分资源删除无关联检查；统计 SQL 写在 Controller |

后台不存在独立“旅游路线管理”页面，也没有管理员全量路线列表接口；不要在答辩中把它列为已实现后台模块。

## 9. 门票和酒店预订

| 项目 | 实际实现 |
| --- | --- |
| 模块名称 | 本地门票/酒店订单和模拟支付 |
| 功能目标 | 下单、原子扣库存、15 分钟超时、模拟支付、取消及写入日程 |
| 使用角色 | 登录用户；admin 管门票订单；merchant 管本店酒店订单 |
| 前端入口 | `Ticket.vue`、`HotelDetail.vue`、`MyOrders.vue`、`MockPaymentDialog.vue`、`MySchedules.vue` |
| 后端接口 | `/api/order/*`、`/api/hotel/book|pay|cancel|my-orders`、`/api/merchant/order*` |
| Controller | `OrderController`、`HotelController`、`MerchantController` |
| Service | 订单业务直接在 Controller，使用 `@Transactional` |
| Mapper | 票、房型、订单、路线、日程 Mapper；票库存用参数化 `JdbcTemplate` |
| 数据库表 | `ticket`、`ticket_order`、`hotel`、`hotel_room`、`hotel_order`、`trip_schedule` |
| 核心流程 | 服务端读取价格/归属 → 条件更新扣库存 → 建 pending 订单 → 模拟支付设 paid → 生成日程 |
| 关键位置 | `order_timeout_triggers.sql`、`final_schedule_integrity_20260714.sql` |
| 完成情况 | **部分完成**。本地业务闭环已实现，但没有真实支付网关、签名、回调或真实票务/酒店供应商接口 |
| 答辩演示 | 从行程跳转预订 → 模拟支付 → “我的日程”显示已预订；重复支付被 409 拒绝 |
| 可能问题 | 依赖数据库 EVENT/TRIGGER 权限；支付仅模拟；管理员/商家状态流需更多并发测试；没有退款资金流程 |

因此订单不是“仅预留接口”，也不能称为“真实在线订票”。正确状态是“本地订单、库存和模拟支付已实现；第三方交易未接入”。

## 10. 安全增强模块

| 安全项 | 当前状态 | 代码位置 | 测试方式 |
| --- | --- | --- | --- |
| BCrypt | 注册、管理员创建、个人改密和邮箱重置均生成 BCrypt；登录仅校验 BCrypt | `PasswordUtil.encode/matches` | `PasswordUtilTest`、`UserServiceImplTest` |
| 身份认证 | Bearer JWT，HS256，默认 24 小时 | `JwtUtil`、`AuthInterceptor` | 无 Token、篡改 Token、过期 Token |
| 角色权限 | user/merchant/admin，后台和商家路径后端拦截 | `RoleGuardInterceptor` | `RoleGuardInterceptorTest`、普通用户请求管理接口 |
| 参数校验 | 登录/注册/用户/路线 DTO 较完整，其他 Entity 输入不完整 | `dto/`、`PageRequestUtil` | `RequestValidationTest`、非法分页/坐标/日期 |
| SQL 注入防护 | MyBatis-Plus 参数绑定；固定 SQL；未发现 `${}` | Controller/Mapper | 注入字符串查询、源码扫描；关注 `setSql` 的整数拼接 |
| XSS 防护 | 后端危险模式拒绝 + 攻略/AI HTML DOM 清理 | `InputSanitizer`、`sanitize.js` | `InputSanitizerTest`、评论脚本输入、Markdown payload |
| 登录防爆破 | 同账号 5 次失败后锁 5 分钟 | `LoginAttemptService` | `LoginAttemptServiceTest`、第 6 次返回 429 |
| 邮箱验证码 | 注册与密码重置使用独立 Redis 键，3 分钟有效、60 秒发送间隔、成功后删除 | `EmailCodeServiceImpl` | `EmailCodeServiceImplTest`、重复使用/过期/用途隔离 |
| 图形验证码 | 密码重置前置验证，5 分钟有效，验证尝试后删除 | `CaptchaServiceImpl` | `CaptchaServiceImplTest`、正确/错误/一次性使用 |
| 日程稳定加载 | 无行程筛选参数时加载当前用户全部数据库日程，并用请求版本号防止快速切页的旧响应覆盖新响应 | `ScheduleController.list`、用户端 `MySchedules.vue` | 往返页面、带/不带 `planId` 回归 |
| 地点类型隔离 | 景点、酒店的数字 `sourceId` 分属不同表，匹配时必须同时校验 `placeType`，并优先精确名称 | 用户端 `MySchedules.vue`、`RoutePlan.vue` | 象鼻山与同 ID 酒店绑定回归 |
| 攻略收藏 | 攻略列表/详情返回收藏总数，登录用户可收藏或取消并即时刷新数量 | `GuideController`、`FavoriteController`、`Guide.vue`、`GuideDetail.vue` | `FavoriteControllerTest`、前端收藏切换 |
| 驳回评价修改 | 用户可查看自己的待审核、通过和驳回评价；驳回项显示“待修改”，修改后状态回到待审核 | `CommentController`、`MyReviews.vue` | `CommentControllerTest`、用户归属检查 |
| FAQ 与语言入口 | 主导航提供十项中英双语 FAQ，并持久化主导航语言选择 | `Faq.vue`、`MainLayout.vue`、Vuex store | 前端生产构建、中英切换回归 |
| 图形验证码 | 尚未实现 | 无 | 不可演示 |
| 全局/AI 限流 | 尚未实现 | 无 | 匿名高频调用应列风险，不做攻击演示 |
| 敏感配置 | 公共配置用环境变量，本地文件被忽略 | `application.yml`、`.gitignore`、`.env.example` | 文本扫描、检查 JAR 不含本地配置 |
| 统一异常 | 业务码与脱敏通用错误 | `GlobalExceptionHandler` | 畸形 JSON、数据库异常、错误请求方法 |
| 审计日志 | 尚未实现 | 无 audit 实体/表/切面 | 不可演示 |
| 安全日志 | 仅少量异常类型日志，无结构化安全日志 | 异常处理和邮件服务 logger | 只能展示控制台，不应称审计 |

**答辩时怎么讲：** “最稳定的安全演示是 403 权限、登录失败锁定、验证码一次性、XSS 输入拒绝和配置脱敏。不能演示审计日志或 AI 限流，因为当前没有实现。”

## 11. 当前功能结论

### 已实现或基本完成

- 用户/商家/管理员登录、邮件注册、用户启停和资料维护。
- 景点、分类、攻略、酒店、门票、轮播展示及主要后台维护。
- 地图地点、天地图/OSM、OSRM 路线、手工与 AI 规划。
- 路线保存、修改、删除、排序、一键清除和日程生成。
- 门票/酒店本地订单、模拟支付、库存和订单日程。
- 评价提交与管理员审核；商家酒店、房型和订单归属隔离。

### 部分完成

- 安全增强：关键链路已覆盖，但历史 MD5 账号迁移、Token 存储、收藏越权、上传、限流和审计仍有缺口。
- AI：可调用和降级，但没有数据库检索增强、配额和严格 JSON Schema。
- 餐饮/购物：仅通用地图地点类别，没有独立管理和业务表。
- 订单：本地模拟闭环，不是真实支付和供应商订单。

### 尚未实现

- 审核员角色、审计日志、留言反馈、图形验证码、AI/IP 全局限流。
- 高德地图 API、真实支付网关、真实票务/酒店供应商接口。
- 独立 `roles/user_roles`、`trips/trip_stops`、餐饮表和后台路线管理。
