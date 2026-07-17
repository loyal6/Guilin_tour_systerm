# PROJECT FACTS

> 记录日期：2026-07-15。仅记录仓库代码可确认的事实；路径均相对仓库根目录。

## 系统架构与技术栈

- 三个独立工程：Vue 2 用户前台、Vue 2 管理/商家后台、Spring Boot REST 后端；开发环境由两个 Vue CLI 代理把 `/api`、`/files` 转发到 8082。[`tourism/vue/vue.config.js`](../tourism/vue/vue.config.js)、[`tourism/admin/vue.config.js`](../tourism/admin/vue.config.js)、[`tourism/springboot/pom.xml`](../tourism/springboot/pom.xml)
- 后端使用 MyBatis-Plus 访问 MySQL，RedisTemplate/StringRedisTemplate 访问 Redis，JWT Bearer Token 认证。[`tourism/springboot/src/main/java/com/guilin/tourism/config/RedisConfig.java`](../tourism/springboot/src/main/java/com/guilin/tourism/config/RedisConfig.java)、[`tourism/springboot/src/main/java/com/guilin/tourism/interceptor/AuthInterceptor.java`](../tourism/springboot/src/main/java/com/guilin/tourism/interceptor/AuthInterceptor.java)
- 启动类为 `com.guilin.tourism.TourismApplication`。[`tourism/springboot/src/main/java/com/guilin/tourism/TourismApplication.java`](../tourism/springboot/src/main/java/com/guilin/tourism/TourismApplication.java)

## 已实现功能

- 账号/邮箱登录、邮件验证码注册、BCrypt 密码哈希、JWT 签发；角色为 `user`、`merchant`、`admin`。[`AuthController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/AuthController.java)、[`UserServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/UserServiceImpl.java)、[`PasswordUtil.java`](../tourism/springboot/src/main/java/com/guilin/tourism/util/PasswordUtil.java)
- 景点、分类、轮播、攻略、评论、收藏、门票、酒店、用户的列表/详情及相应管理操作。[`tourism/springboot/src/main/java/com/guilin/tourism/controller`](../tourism/springboot/src/main/java/com/guilin/tourism/controller)
- 门票下单/模拟支付、酒店房型下单/模拟支付、取消、库存处理；支付成功可生成行程日程。[`OrderController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/OrderController.java)、[`HotelController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/HotelController.java)、[`MockPaymentDialog.vue`](../tourism/vue/src/components/MockPaymentDialog.vue)
- AI 对话规划、路线保存/更新/删除、个人日程生成与维护；“我的日程”可跳转预订门票/酒店，并依据当前订单显示已预订。[`RoutePlanController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/RoutePlanController.java)、[`ScheduleController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/ScheduleController.java)、[`MySchedules.vue`](../tourism/vue/src/views/profile/MySchedules.vue)
- 商家仅按 JWT 用户 ID 管理归属酒店、房型和酒店订单；管理端有统计概览。[`MerchantController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/MerchantController.java)、[`AnalyticsController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/AnalyticsController.java)

## 部分实现功能

- DeepSeek 或天气请求失败时返回演示路线/模拟天气，不能代表外部服务真实可用。[`DeepSeekServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/DeepSeekServiceImpl.java)、[`WeatherServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/WeatherServiceImpl.java)
- 支付仅由本地对话框和后端状态更新模拟，没有支付网关、签名或回调。[`MockPaymentDialog.vue`](../tourism/vue/src/components/MockPaymentDialog.vue)、[`OrderController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/OrderController.java)
- 邮件验证码有 3 分钟有效期和单邮箱 60 秒发送间隔，但没有图形验证码、IP 限流、失败次数锁定或登录防爆破。[`EmailCodeServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/EmailCodeServiceImpl.java)
- 角色拦截器覆盖商家路径及部分后台 CRUD；部分 Controller 另做角色/归属判断，策略尚未集中。[`RoleGuardInterceptor.java`](../tourism/springboot/src/main/java/com/guilin/tourism/interceptor/RoleGuardInterceptor.java)、[`WebMvcConfig.java`](../tourism/springboot/src/main/java/com/guilin/tourism/config/WebMvcConfig.java)

## 尚未实现或仓库未发现

- 未发现高德地图 SDK/Web API 调用；SQL 里有 `store.is.autonavi.com` 图片 URL，这不是高德地图功能调用。[`tourism/database/fix_content_images.sql`](../tourism/database/fix_content_images.sql)
- 未发现图形验证码、登录失败锁定、全局接口限流、JWT 刷新/注销黑名单、审计日志、生产配置、容器/反向代理/CI 部署文件。
- 后端已有密码、验证码、登录防爆破、输入清理、角色边界和管理员账号维护测试；前端以生产构建及浏览器回归为主。[`tourism/springboot/src/test`](../tourism/springboot/src/test)、[`tourism/vue/package.json`](../tourism/vue/package.json)、[`tourism/admin/package.json`](../tourism/admin/package.json)

## 前端页面

- 用户端：首页、登录/注册、景点列表/详情、攻略列表/详情、酒店列表/详情、门票、路线规划、个人信息、我的攻略/收藏/订单/路线/日程。[`tourism/vue/src/router/index.js`](../tourism/vue/src/router/index.js)
- 管理/商家端：登录、仪表盘、分析、商家中心、用户、个人资料、景点、分类、评论、攻略、收藏、门票、订单、酒店、轮播管理。[`tourism/admin/src/router/index.js`](../tourism/admin/src/router/index.js)

## 后端模块与真实接口

所有接口以 Controller 注解为准：

- 认证 `/api/auth`：`POST /email-code`、`/login`、`/register`。[`AuthController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/AuthController.java)
- 用户 `/api/user`：`GET/PUT /me`，`GET /list`、`/detail/{id}`，`POST /add`，`PUT /update`，`DELETE /delete/{id}`。[`UserController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/UserController.java)
- 资源 CRUD：`/api/scenic`、`/api/category`、`/api/banner`、`/api/ticket` 均有 `list`、`detail/{id}`、`add`、`update`、`delete/{id}`。[`tourism/springboot/src/main/java/com/guilin/tourism/controller`](../tourism/springboot/src/main/java/com/guilin/tourism/controller)
- 攻略 `/api/guide`：`list`、`detail/{id}`、`my-list`、`add`、`update`、`delete/{id}`；评论 `/api/comment`：`list`、`detail/{id}`、`admin-list`、`add`、`update`、`delete/{id}`；收藏 `/api/favorite`：`list`、`detail/{id}`、`add`、`update`、`delete/{id}`。
- 门票订单 `/api/order`：`pay/{id}`、`list`、`detail/{id}`、`add`、`update`、`delete/{id}`。[`OrderController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/OrderController.java)
- 酒店 `/api/hotel`：`list`、`detail/{id}`、`rooms/{hotelId}`、`book`、`my-orders`、`pay/{id}`、`cancel/{id}`、管理 CRUD。[`HotelController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/HotelController.java)
- 商家 `/api/merchant`：`overview`、`hotels`、`POST /hotel`、`rooms`、`POST/DELETE /room...`、`orders`、`PUT/DELETE /order...`。[`MerchantController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/MerchantController.java)
- 路线 `/api/route`：`ai-plan`、`save`、`my-list`、`update`、`detail/{id}`、`delete/{id}`；日程 `/api/schedule`：`my-list`、`save`、删除规划生成项、删除单项。
- 地图 `/api/map`：`places`、`place-image/{id}`、`config`；天气 `/api/weather`：`current`、`forecast`、`coords`、`batch`；文件 `/api/file/upload`；分析 `/api/analytics/overview`。

## 数据库表与关系

- 基础脚本定义 12 表：`user`、`category`、`scenic_spot`、`banner`、`travel_guide`、`comment`、`favorite`、`hotel`、`ticket`、`ticket_order`、`route_plan`、`ai_chat`。[`tourism/database/guilin_tourism.sql`](../tourism/database/guilin_tourism.sql)
- 增量脚本另定义 `map_place`、`hotel_room`、`hotel_order`、`trip_schedule`，并给 `hotel` 增加 `merchant_id`、给订单增加 `plan_id`。[`map_places_110.sql`](../tourism/database/map_places_110.sql)、[`merchant_hotel_schema.sql`](../tourism/database/merchant_hotel_schema.sql)、[`schedule_schema.sql`](../tourism/database/schedule_schema.sql)
- 代码中的主要逻辑关系：用户→攻略/评论/收藏/订单/路线/日程/AI 对话；分类→景点；景点→门票→门票订单；商家用户→酒店→房型/酒店订单；路线→订单/日程。脚本只建主键、唯一键和普通索引，未发现 `FOREIGN KEY`，关系完整性主要由业务代码维护。
- 数据库命名不一致：`application.yml` 和多数增量脚本使用 `guilin_tour`，基础脚本创建 `guilin_tourism`；README 仍指示直接导入基础脚本。[`application.yml`](../tourism/springboot/src/main/resources/application.yml)、[`tourism/README.md`](../tourism/README.md)

## 认证、角色与 Redis

- 登录按用户名或邮箱查用户，仅校验 BCrypt 哈希，再校验入口角色；连续失败5次锁定5分钟，密码重置成功后清除用户名和邮箱的失败锁。JWT 使用 HS256，载荷含 userId、username、role，默认 24 小时。[`UserServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/UserServiceImpl.java)、[`PasswordUtil.java`](../tourism/springboot/src/main/java/com/guilin/tourism/util/PasswordUtil.java)、[`JwtUtil.java`](../tourism/springboot/src/main/java/com/guilin/tourism/util/JwtUtil.java)
- 前台和后台分别把 Token 保存到 localStorage，请求时发送 `Authorization: Bearer ...`。[`tourism/vue/src/utils/request.js`](../tourism/vue/src/utils/request.js)、[`tourism/admin/src/utils/request.js`](../tourism/admin/src/utils/request.js)
- Redis 保存注册邮件验证码 `tourism:email:code:*`、发送频率键 `tourism:email:rate:*`，并缓存天气 30 分钟 `weather:*`。[`EmailCodeServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/EmailCodeServiceImpl.java)、[`WeatherServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/WeatherServiceImpl.java)

## 外部服务调用

- DeepSeek：后端 Apache HttpClient 向配置的 `{base-url}/chat/completions` POST，Bearer API Key，模型 `deepseek-chat`；匿名可调用 `/api/route/ai-plan`，会话写入 `ai_chat`。[`DeepSeekServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/DeepSeekServiceImpl.java)、[`WebMvcConfig.java`](../tourism/springboot/src/main/java/com/guilin/tourism/config/WebMvcConfig.java)
- 天地图：用户前端 Leaflet 直接请求 `https://t{s}.tianditu.gov.cn/.../wmts`；Key 优先由构建环境注入，缺失时通过 `/api/map/config` 从后端运行时配置读取，源码不保存真实值。[`RoutePlan.vue`](../tourism/vue/src/views/RoutePlan.vue)、[`MapController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/MapController.java)
- 高德地图：未发现地图 API/SDK；仅数据脚本引用高德图片域名。路线驾车几何实际由前端直接请求公共 OSRM。[`RoutePlan.vue`](../tourism/vue/src/views/RoutePlan.vue)、[`fix_content_images.sql`](../tourism/database/fix_content_images.sql)
- 天气：后端请求 OpenWeatherMap `/weather`、`/forecast`，失败回退模拟数据。[`WeatherServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/WeatherServiceImpl.java)

## 配置、密钥与本地启动

- 主应用配置是 `application.yml`；数据库、Redis、邮件、JWT、天地图、天气、DeepSeek 和上传路径现均从环境变量读取，并提供无真实值的 `.env.example`、`application-example.yml`。历史中原值仍须轮换。[`tourism/springboot/src/main/resources/application.yml`](../tourism/springboot/src/main/resources/application.yml)、[`../.env.example`](../.env.example)
- 当前不能给出“一键导库”流程：必须先统一 `guilin_tour`/`guilin_tourism` 和增量脚本顺序。代码侧运行要求为 MySQL 8 的 `guilin_tour`、Redis、可选 SMTP/外部 API；然后在 `tourism/springboot` 运行 `mvn spring-boot:run`，在 `tourism/vue`、`tourism/admin` 分别运行 `npm run serve`。[`application.yml`](../tourism/springboot/src/main/resources/application.yml)、两个 `vue.config.js`
