# 桂林旅游规划系统完成状态

> 状态限定为：已完成、基本完成、部分完成、预留接口、尚未实现。是否可演示指在依赖与测试数据准备好的情况下。

| 功能 | 完成状态 | 代码位置 | 数据表 | 是否可演示 | 备注 |
| --- | --- | --- | --- | --- | --- |
| 账号/邮箱登录 | 已完成 | `AuthController`、`UserServiceImpl`、两个 `Login.vue` | `user` | 是 | 校验入口角色和账号状态 |
| 邮件验证码注册 | 基本完成 | `EmailCodeServiceImpl`、用户端 `Login.vue` | Redis、`user` | 是 | 3 分钟有效、60 秒间隔；依赖 SMTP |
| 用户忘记密码 | 基本完成 | `AuthController`、`CaptchaServiceImpl`、`UserServiceImpl`、用户端 `Login.vue` | Redis、SMTP、`user` | 是 | 图形验证码 5 分钟一次性；重置邮件码 3 分钟一次性 |
| JWT 登录状态 | 基本完成 | `JwtUtil`、`AuthInterceptor`、前后台 store/request | 无 | 是 | localStorage；无刷新/撤销 |
| 用户个人资料 | 已完成 | `UserController`、`MyInfo.vue`、后台 `Profile.vue` | `user` | 是 | 密码不返回前端 |
| 管理员用户管理/禁用 | 已完成 | `UserController`、后台 `Users.vue` | `user` | 是 | 不能自我禁用/改角色 |
| user/merchant/admin 三角色 | 基本完成 | `RoleGuardInterceptor`、后台路由 | `user.role` | 是 | 单角色字段，策略仍分散 |
| auditor 审核员 | 尚未实现 | `remove_auditor_role_20260715.sql` | 无 | 否 | 已明确删除，审核归 admin |
| 景点查询/筛选/详情 | 已完成 | `ScenicController`、`Scenic.vue`、`ScenicDetail.vue` | `scenic_spot`、`category` | 是 | 详情增加浏览量 |
| 景点后台 CRUD | 基本完成 | 后台 `Scenic.vue`、`ScenicController` | `scenic_spot` | 是 | 输入校验有覆盖，删除关联检查不足 |
| 分类管理 | 基本完成 | `CategoryController`、后台 `Category.vue` | `category` | 是 | 直接 Entity CRUD |
| 轮播管理 | 基本完成 | `BannerController`、后台 `Banners.vue` | `banner` | 是 | 直接 Entity CRUD |
| 攻略展示/发布 | 基本完成 | `GuideController`、`Guide*.vue` | `travel_guide` | 是 | Markdown 显示有前端消毒；服务端输入需加强 |
| 酒店/民宿查询 | 已完成 | `HotelController`、`Hotel.vue`、`HotelDetail.vue` | `hotel`、`hotel_room` | 是 | 可查询可售房型 |
| 商家酒店与房型管理 | 已完成 | `MerchantController`、后台 `Merchant.vue` | `hotel`、`hotel_room` | 是 | JWT 商家 ID + 酒店归属双重校验 |
| 商家订单管理 | 基本完成 | `MerchantController`、后台 `Merchant.vue` | `hotel_order` | 是 | 本地状态流，无真实供应商 |
| 门票展示与管理 | 基本完成 | `TicketController`、前后台 `Ticket(s).vue` | `ticket` | 是 | 本地票种和库存 |
| 门票下单/模拟支付 | 基本完成 | `OrderController`、`MockPaymentDialog.vue` | `ticket_order`、`ticket` | 是 | 原子扣库存，无真实支付网关 |
| 酒店下单/模拟支付 | 基本完成 | `HotelController`、`MockPaymentDialog.vue` | `hotel_order`、`hotel_room` | 是 | 支付后生成每晚日程 |
| 超时订单自动取消 | 部分完成 | `order_timeout_triggers.sql`、订单 Controller | 两类订单/库存表 | 条件演示 | 依赖 MySQL EVENT/TRIGGER 权限 |
| 地图地点查询 | 已完成 | `MapController`、`RoutePlan.vue` | `map_place`、`hotel` | 是 | 通用地点类别包含景点/酒店等 |
| 天地图底图 | 基本完成 | `RoutePlan.vue`、`MapController.mapConfig` | 无 | 是 | 依赖 Key、域名白名单和网络 |
| OSM 简洁地图降级 | 已完成 | `RoutePlan.vue.switchLayer` | 无 | 是 | 天地图缺 Key 时自动切换 |
| OSRM 驾车路线 | 基本完成 | `RoutePlan.vue.drawRoute` | 无 | 是 | 依赖公共 OSRM，无 SLA |
| 高德地图 API | 尚未实现 | 无 SDK/Web API 调用 | 无 | 否 | 高德图片域名不等于地图集成 |
| 手工自定义路线 | 已完成 | `RoutePlan.vue`、`RoutePlanController` | `route_plan` | 是 | 地图加点、排序、分天、保存 |
| 一键清除当前规划 | 已完成 | `RoutePlan.vue.clearPlan` | 本地草稿 | 是 | 不删除历史已保存路线 |
| 路线新增/修改/删除 | 已完成 | `RoutePlanController`、`MyTrips.vue` | `route_plan` | 是 | 后端校验本人归属 |
| 独立 trips/trip_stops 模型 | 尚未实现 | 无 | 无 | 否 | 站点存在 `waypoints` JSON |
| 个人日程增改删 | 已完成 | `ScheduleController`、`MySchedules.vue` | `trip_schedule` | 是 | 支持按路线筛选 |
| 路线批量生成日程 | 基本完成 | `RoutePlan.vue`、`MySchedules.vue` | `route_plan`、`trip_schedule` | 是 | 前端多请求，非后端单事务 |
| 日程预订跳转/已预订状态 | 已完成 | `MySchedules.vue` | 两类订单、`trip_schedule` | 是 | 根据当前订单关联判断 |
| DeepSeek AI 规划 | 基本完成 | `DeepSeekServiceImpl`、`RoutePlanController`、`RoutePlan.vue` | `ai_chat` | 是 | 外部失败返回演示路线 |
| AI 数据库地点核验 | 基本完成 | `RoutePlan.vue.importWaypoints/loadPlaces` | `map_place`、`hotel` | 是 | 前端生成后核验，不是后端 RAG |
| AI 匿名配额/限流 | 尚未实现 | 无 | Redis 未使用 | 否 | 公网费用风险 |
| 实时天气 | 基本完成 | `WeatherServiceImpl`、天气接口 | Redis 缓存 | 是 | 失败返回 `mock=true` 模拟数据 |
| 评价提交与审核 | 已完成 | `CommentController`、`Comments.vue` | `comment` | 是 | admin 公开/驳回/删除 |
| 收藏 | 部分完成 | `FavoriteController`、`MyFavorites.vue` | `favorite` | 是 | 详情/修改/删除缺少归属校验 |
| 留言与反馈 | 尚未实现 | 未发现页面/接口 | 无 | 否 | 不应写入答辩已实现功能 |
| 餐饮管理 | 尚未实现 | 仅地图通用类别 | 无独立表 | 否 | 可显示地点，不可独立 CRUD |
| 后台统计概览 | 已完成 | `AnalyticsController`、后台 `Analytics.vue` | 用户/订单/地图表 | 是 | 固定统计 SQL |
| 后台路线管理 | 尚未实现 | 未发现管理页/全量接口 | `route_plan` | 否 | 用户只管理自己的路线 |
| BCrypt 密码存储 | 已完成 | `PasswordUtil`、`UserServiceImpl`、`UserController` | `user.password` | 是 | 新密码只写入/校验 BCrypt；历史 MD5 需重置迁移 |
| 登录失败锁定 | 已完成 | `LoginAttemptService` | Redis | 是 | 5 次失败锁 5 分钟 |
| 参数校验 | 部分完成 | `dto/`、多个 Controller | 多表 | 是 | 关键 DTO 完整，通用 Entity CRUD 不完整 |
| SQL 注入防护 | 基本完成 | MyBatis-Plus Wrapper、参数化 JdbcTemplate | 多表 | 是 | 未发现用户字符串拼 SQL；仍需持续审计 |
| XSS 防护 | 基本完成 | `InputSanitizer`、`sanitize.js` | 评论/攻略/路线 | 是 | 覆盖关键显示，未统一覆盖全部写接口 |
| 文件上传 | 部分完成 | `FileController` | 文件系统 | 不建议公网演示 | 缺 MIME/大小/白名单校验 |
| 统一异常处理 | 基本完成 | `GlobalExceptionHandler`、`Result` | 无 | 是 | 业务码统一，HTTP 状态语义不完全统一 |
| 敏感配置环境变量化 | 基本完成 | `application.yml`、`.gitignore`、示例配置 | 无 | 是 | 发布 JAR 仍需检查不含本地配置 |
| 审计日志 | 尚未实现 | 无实体/表/切面 | 无 | 否 | 不能作为答辩亮点 |
| 结构化安全日志 | 尚未实现 | 仅少量普通 logger | 无 | 否 | 无请求 ID、操作者审计事件 |
| Nginx/systemd/HTTPS | 尚未实现 | 仅 `DEPLOYMENT_GUIDE.md` 建议 | 无 | 否 | 仓库没有生产配置文件 |
| cpolar 临时访问 | 部分完成 | 用户端开发代理配置 | 无 | 是 | 适合演示，不是正式部署 |

## 总体结论

系统已经具备课程答辩所需的核心业务闭环：资源查询、地图选点、AI 建议、路线保存、日程、模拟预订、后台与三角色权限。最容易被夸大的部分是高德、餐饮管理、留言、审计日志、真实支付、AI 限流和规范化 `trip_stops`，这些在当前代码中均未完成。
