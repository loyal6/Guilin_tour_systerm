# 桂林旅游规划系统 API 概览

> 接口以 `tourism/springboot/src/main/java/com/guilin/tourism/controller/` 的注解为准。统一前缀为 `/api`，返回主体通常为 `{code,message,data}`。公开接口来自 `WebMvcConfig` 的认证排除清单。

## 1. 认证与用户

| 模块 | 请求方式 | 接口路径 | 功能 | 是否登录 | 所需角色 | 请求参数 | 返回结果 | 对应代码 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 认证 | POST | `/api/auth/email-code` | 发送 6 位邮件验证码 | 否 | 公开 | JSON：`email` | 发送提示 | `AuthController.sendEmailCode` |
| 认证 | POST | `/api/auth/login` | 账号/邮箱登录 | 否 | 公开 | `LoginDTO`：账号、密码、`loginType`、`role` | Token 与脱敏用户 | `AuthController.login` |
| 认证 | POST | `/api/auth/register` | 验证邮箱并注册 | 否 | 公开 | `RegisterDTO` | 脱敏用户 | `AuthController.register` |
| 认证 | GET | `/api/auth/password-reset/captcha` | 获取密码重置图形验证码 | 否 | 公开 | 无 | `captchaId` 与 PNG Data URI | `AuthController.passwordResetCaptcha` |
| 认证 | POST | `/api/auth/password-reset/email-code` | 图形验证通过后发送重置邮件验证码 | 否 | 公开 | `PasswordResetCodeRequestDTO` | 发送提示 | `AuthController.sendPasswordResetCode` |
| 认证 | POST | `/api/auth/password-reset` | 通过邮箱验证码设置新密码 | 否 | 公开 | `PasswordResetDTO` | 重置结果 | `AuthController.resetPassword` |
| 攻略 | GET | `/api/guide/list` | 分页搜索已发布攻略并返回收藏数 | 否 | 公开 | `page`、`size`、`keyword` | `TravelGuide.favoriteCount` | `GuideController.list` |
| 收藏 | GET | `/api/favorite/status` | 查询当前用户对目标的收藏状态及实时总数 | 是 | 登录用户 | `targetId`、`targetType` | `favorited`、`favoriteId`、`count` | `FavoriteController.status` |
| 收藏 | DELETE | `/api/favorite/target` | 按目标取消当前用户收藏 | 是 | 登录用户 | `targetId`、`targetType` | 最新收藏总数 | `FavoriteController.deleteTarget` |
| 评价 | GET | `/api/comment/my-list` | 查询当前用户全部审核状态评价 | 是 | 登录用户 | `page`、`size` | 分页评价 | `CommentController.myList` |
| 评价 | PUT | `/api/comment/my-update` | 修改本人被驳回评价并重新送审 | 是 | 登录用户 | `id`、`rating`、`content` | 状态重置为待审核 | `CommentController.updateRejected` |
| 个人 | GET | `/api/user/me` | 当前账号资料 | 是 | 任意登录角色 | 无 | 脱敏用户 | `UserController.me` |
| 个人 | PUT | `/api/user/me` | 修改个人资料 | 是 | 任意登录角色 | `ProfileUpdateDTO` | 脱敏用户 | `UserController.updateMe` |
| 个人 | PUT | `/api/user/me/password` | 修改本人密码 | 是 | 任意登录角色 | 当前密码、新密码 | 成功结果 | `UserController.changePassword` |
| 用户管理 | GET | `/api/user/list` | 用户分页、筛选 | 是 | admin | `page,size,keyword,role,status` | `Page<User>`，密码为空 | `UserController.list` |
| 用户管理 | POST | `/api/user/add` | 管理员创建账号 | 是 | admin | `AdminUserCreateDTO` | 脱敏用户 | `UserController.add` |
| 用户管理 | PUT | `/api/user/update` | 管理员编辑账号/角色/可选改密 | 是 | admin | `AdminUserUpdateDTO` | 脱敏用户 | `UserController.update` |
| 用户管理 | PUT | `/api/user/{id}/status` | 启用/禁用账号 | 是 | admin | 路径 ID；`status` 0/1 | 脱敏用户 | `UserController.updateStatus` |
| 用户管理 | DELETE | `/api/user/delete/{id}` | 删除已禁用账号 | 是 | admin | 路径 ID | 成功结果 | `UserController.delete` |

## 2. 景点、分类、轮播和攻略

| 模块 | 请求方式 | 接口路径 | 功能 | 是否登录 | 所需角色 | 请求参数 | 返回结果 | 对应代码 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 景点 | GET | `/api/scenic/list` | 景点分页与筛选 | 否 | 公开 | `page,size,categoryId,keyword,city` | `Page<ScenicSpot>` | `ScenicController.list` |
| 景点 | GET | `/api/scenic/detail/{id}` | 景点详情并增加浏览量 | 否 | 公开 | 路径 ID | `ScenicSpot` | `ScenicController.detail` |
| 景点 | POST | `/api/scenic/add` | 新增景点 | 是 | admin | `ScenicSpot` | 成功结果 | `ScenicController.add` |
| 景点 | PUT | `/api/scenic/update` | 修改景点 | 是 | admin | `ScenicSpot` | 成功结果 | `ScenicController.update` |
| 景点 | DELETE | `/api/scenic/delete/{id}` | 删除景点 | 是 | admin | 路径 ID | 成功结果 | `ScenicController.delete` |
| 分类 | GET | `/api/category/list` | 分类分页 | 否 | 公开 | `page,size` | `Page<Category>` | `CategoryController.list` |
| 分类 | GET | `/api/category/detail/{id}` | 分类详情 | 是 | 任意登录角色 | 路径 ID | `Category` | `CategoryController.detail` |
| 分类 | POST | `/api/category/add` | 新增分类 | 是 | admin | `Category` | 分类对象 | `CategoryController.add` |
| 分类 | PUT | `/api/category/update` | 修改分类 | 是 | admin | `Category` | 成功结果 | `CategoryController.update` |
| 分类 | DELETE | `/api/category/delete/{id}` | 删除分类 | 是 | admin | 路径 ID | 成功结果 | `CategoryController.delete` |
| 轮播 | GET | `/api/banner/list` | 轮播分页 | 否 | 公开 | `page,size` | `Page<Banner>` | `BannerController.list` |
| 轮播 | GET | `/api/banner/detail/{id}` | 轮播详情 | 是 | 任意登录角色 | 路径 ID | `Banner` | `BannerController.detail` |
| 轮播 | POST | `/api/banner/add` | 新增轮播 | 是 | admin | `Banner` | 轮播对象 | `BannerController.add` |
| 轮播 | PUT | `/api/banner/update` | 修改轮播 | 是 | admin | `Banner` | 成功结果 | `BannerController.update` |
| 轮播 | DELETE | `/api/banner/delete/{id}` | 删除轮播 | 是 | admin | 路径 ID | 成功结果 | `BannerController.delete` |
| 攻略 | GET | `/api/guide/list` | 攻略分页 | 否 | 公开 | `page,size` | `Page<TravelGuide>` | `GuideController.list` |
| 攻略 | GET | `/api/guide/detail/{id}` | 攻略详情 | 否 | 公开 | 路径 ID | `TravelGuide` | `GuideController.detail` |
| 攻略 | GET | `/api/guide/my-list` | 我的攻略 | 是 | 任意登录角色 | `page,size` | 本人攻略分页 | `GuideController.myList` |
| 攻略 | POST | `/api/guide/add` | 发布攻略 | 是 | 任意登录角色 | `TravelGuide` | 攻略对象 | `GuideController.add` |
| 攻略 | PUT | `/api/guide/update` | 修改攻略 | 是 | 作者或 admin | `TravelGuide` | 成功结果 | `GuideController.update` |
| 攻略 | DELETE | `/api/guide/delete/{id}` | 删除攻略 | 是 | 作者或 admin | 路径 ID | 成功结果 | `GuideController.delete` |

## 3. 评价与收藏

| 模块 | 请求方式 | 接口路径 | 功能 | 是否登录 | 所需角色 | 请求参数 | 返回结果 | 对应代码 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 评价 | GET | `/api/comment/list` | 公开评价分页 | 否 | 公开 | `page,size,targetId,targetType` | 非管理员仅状态 1 | `CommentController.list` |
| 评价 | GET | `/api/comment/detail/{id}` | 评价详情 | 是 | 公开评价/本人/admin | 路径 ID | `Comment` | `CommentController.detail` |
| 评价 | GET | `/api/comment/admin-list` | 全部评价与待审核项 | 是 | admin | `page,size` | `Page<Comment>` | `CommentController.adminList` |
| 评价 | POST | `/api/comment/add` | 提交待审核评价 | 是 | 任意登录角色 | 目标、类型、内容、评分 | 状态 0 的评价 | `CommentController.add` |
| 评价 | PUT | `/api/comment/update` | 修改审核状态 | 是 | admin | `id,status(0/1/2)` | 成功结果 | `CommentController.update` |
| 评价 | DELETE | `/api/comment/delete/{id}` | 删除评价 | 是 | admin | 路径 ID | 成功结果 | `CommentController.delete` |
| 收藏 | GET | `/api/favorite/list` | 收藏分页 | 是 | user/merchant 本人；admin 全部 | `page,size` | `Page<Favorite>` | `FavoriteController.list` |
| 收藏 | GET | `/api/favorite/detail/{id}` | 收藏详情 | 是 | 当前代码未做归属检查 | 路径 ID | `Favorite` | `FavoriteController.detail` |
| 收藏 | POST | `/api/favorite/add` | 添加收藏 | 是 | 任意登录角色 | `targetId,targetType` | 收藏对象/已收藏提示 | `FavoriteController.add` |
| 收藏 | PUT | `/api/favorite/update` | 修改收藏 | 是 | 当前代码未做归属检查 | `Favorite` | 成功结果 | `FavoriteController.update` |
| 收藏 | DELETE | `/api/favorite/delete/{id}` | 删除收藏 | 是 | 当前代码未做归属检查 | 路径 ID | 成功结果 | `FavoriteController.delete` |

> 收藏详情、修改、删除存在对象归属缺口，文档如实标记，不应作为安全演示项目。

## 4. 酒店、商家、门票和订单

| 模块 | 请求方式 | 接口路径 | 功能 | 是否登录 | 所需角色 | 请求参数 | 返回结果 | 对应代码 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 酒店 | GET | `/api/hotel/list` | 上架酒店分页 | 否 | 公开 | `page,size` | `Page<Hotel>` | `HotelController.list` |
| 酒店 | GET | `/api/hotel/detail/{id}` | 酒店详情 | 否 | 公开 | 路径 ID | `Hotel` | `HotelController.detail` |
| 酒店 | GET | `/api/hotel/rooms/{hotelId}` | 可售房型 | 否 | 公开 | 酒店 ID | `List<HotelRoom>` | `HotelController.rooms` |
| 酒店 | POST | `/api/hotel/book` | 创建酒店订单并扣库存 | 是 | 任意登录角色 | 酒店/房型、日期、数量、住客、可选 `planId` | 待支付 `HotelOrder` | `HotelController.book` |
| 酒店 | GET | `/api/hotel/my-orders` | 我的酒店订单 | 是 | 任意登录角色 | 无 | `List<HotelOrder>` | `HotelController.myOrders` |
| 酒店 | POST | `/api/hotel/pay/{id}` | 模拟支付并生成住宿日程 | 是 | 订单本人 | 可选 `planId` | 已支付订单 | `HotelController.pay` |
| 酒店 | PUT | `/api/hotel/cancel/{id}` | 取消本人待支付订单 | 是 | 订单本人 | 路径 ID | 成功结果 | `HotelController.cancel` |
| 酒店管理 | POST | `/api/hotel/add` | 新增酒店 | 是 | admin | `Hotel` | 酒店对象 | `HotelController.add` |
| 酒店管理 | PUT | `/api/hotel/update` | 修改酒店 | 是 | admin | `Hotel` | 成功结果 | `HotelController.update` |
| 酒店管理 | DELETE | `/api/hotel/delete/{id}` | 删除酒店 | 是 | admin | 路径 ID | 成功结果 | `HotelController.delete` |
| 商家 | GET | `/api/merchant/overview` | 商家经营概览 | 是 | merchant | 无 | 酒店/房型/库存/订单/收入汇总 | `MerchantController.overview` |
| 商家 | GET | `/api/merchant/hotels` | 归属酒店 | 是 | merchant | 无 | `List<Hotel>` | `MerchantController.hotels` |
| 商家 | POST | `/api/merchant/hotel` | 维护已分配酒店 | 是 | merchant | 酒店资料，必须已有 ID | 酒店对象 | `MerchantController.saveHotel` |
| 商家 | GET | `/api/merchant/rooms` | 本店房型 | 是 | merchant | `hotelId` | 房型列表 | `MerchantController.rooms` |
| 商家 | POST | `/api/merchant/room` | 新增/修改本店房型库存 | 是 | merchant | `HotelRoom` | 房型对象 | `MerchantController.saveRoom` |
| 商家 | DELETE | `/api/merchant/room/{id}` | 删除无进行中订单的房型 | 是 | merchant | 路径 ID | 成功结果 | `MerchantController.deleteRoom` |
| 商家 | GET | `/api/merchant/orders` | 本商家酒店订单分页 | 是 | merchant | `page,size,status` | `Page<HotelOrder>` | `MerchantController.orders` |
| 商家 | PUT | `/api/merchant/order` | 变更本商家订单状态 | 是 | merchant | `id,status` | 订单对象 | `MerchantController.updateOrder` |
| 商家 | DELETE | `/api/merchant/order/{id}` | 删除完成/取消订单 | 是 | merchant | 路径 ID | 成功结果 | `MerchantController.deleteOrder` |
| 门票 | GET | `/api/ticket/list` | 上架门票分页 | 否 | 公开 | `page,size` | `Page<Ticket>` | `TicketController.list` |
| 门票 | GET | `/api/ticket/detail/{id}` | 门票详情 | 否 | 公开 | 路径 ID | `Ticket` | `TicketController.detail` |
| 门票管理 | POST | `/api/ticket/add` | 新增票种 | 是 | admin | `Ticket` | 票种对象 | `TicketController.add` |
| 门票管理 | PUT | `/api/ticket/update` | 修改票种 | 是 | admin | `Ticket` | 成功结果 | `TicketController.update` |
| 门票管理 | DELETE | `/api/ticket/delete/{id}` | 删除票种 | 是 | admin | 路径 ID | 成功结果 | `TicketController.delete` |
| 门票订单 | POST | `/api/order/add` | 创建门票订单并原子扣库存 | 是 | 任意登录角色 | 票种、数量、日期、联系人、可选 `planId` | 待支付订单 | `OrderController.add` |
| 门票订单 | POST | `/api/order/pay/{id}` | 模拟支付并生成门票日程 | 是 | 订单本人 | 路径 ID；可选 `planId,method` | 已支付订单 | `OrderController.pay` |
| 门票订单 | GET | `/api/order/list` | 订单分页 | 是 | 普通账号本人；admin 全部 | `page,size` | `Page<TicketOrder>` | `OrderController.list` |
| 门票订单 | GET | `/api/order/detail/{id}` | 订单详情 | 是 | 订单本人或 admin | 路径 ID | `TicketOrder` | `OrderController.detail` |
| 门票订单 | PUT | `/api/order/update` | 用户取消或管理员状态维护 | 是 | 本人/admin | `TicketOrder` 的受控字段 | 成功结果 | `OrderController.update` |
| 门票订单 | DELETE | `/api/order/delete/{id}` | 删除取消/退款订单 | 是 | admin | 路径 ID | 成功结果 | `OrderController.delete` |

## 5. 路线、日程、地图与天气

| 模块 | 请求方式 | 接口路径 | 功能 | 是否登录 | 所需角色 | 请求参数 | 返回结果 | 对应代码 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| AI 路线 | POST | `/api/route/ai-plan` | DeepSeek 对话规划 | 否 | 公开 | `AiChatDTO`：`sessionId,message` | 会话、回复、标题、途经点 | `RoutePlanController.aiPlan` |
| 路线 | POST | `/api/route/save` | 保存路线 | 是 | 任意登录角色 | `RoutePlanDTO` | `RoutePlan` | `RoutePlanController.save` |
| 路线 | GET | `/api/route/my-list` | 我的路线 | 是 | 任意登录角色 | 无 | 路线列表 | `RoutePlanController.myList` |
| 路线 | PUT | `/api/route/update` | 修改本人路线 | 是 | 路线本人 | 查询 `id` + `RoutePlanDTO` | 路线对象 | `RoutePlanController.update` |
| 路线 | GET | `/api/route/detail/{id}` | 路线详情和沿途天气 | 是 | 路线本人或 admin | 路径 ID | `{plan,weather}` | `RoutePlanController.detail` |
| 路线 | DELETE | `/api/route/delete/{id}` | 删除本人路线 | 是 | 路线本人 | 路径 ID | 成功结果 | `RoutePlanController.delete` |
| 日程 | GET | `/api/schedule/my-list` | 我的日程 | 是 | 任意登录角色 | 可选 `planId` | 日程列表 | `ScheduleController.list` |
| 日程 | POST | `/api/schedule/save` | 新增/修改本人日程 | 是 | 任意登录角色 | `TripSchedule` | 日程对象 | `ScheduleController.save` |
| 日程 | DELETE | `/api/schedule/plan/{planId}/generated` | 清除系统生成项，保留订单项 | 是 | 路线本人 | 路线 ID | 删除数量 | `ScheduleController.clearGenerated` |
| 日程 | DELETE | `/api/schedule/{id}` | 删除本人日程 | 是 | 日程本人 | 路径 ID | 成功结果 | `ScheduleController.delete` |
| 地图 | GET | `/api/map/config` | 返回浏览器天地图 Key | 否 | 公开 | 无 | `{tiandituKey}` | `MapController.mapConfig` |
| 地图 | GET | `/api/map/places` | 地图地点查询 | 否 | 公开 | `keyword,category` | `List<MapPlace>` | `MapController.places` |
| 地图 | GET | `/api/map/place-image/{id}` | 代理登记地点图片 | 否 | 公开 | 地点 ID | 图片字节/404/502/413 | `MapController.placeImage` |
| 天气 | GET | `/api/weather/current` | 城市当前天气 | 否 | 公开 | `city` | 天气对象/模拟标记 | `WeatherController.current` |
| 天气 | GET | `/api/weather/forecast` | 城市预报 | 否 | 公开 | `city` | 预报对象/模拟标记 | `WeatherController.forecast` |
| 天气 | GET | `/api/weather/coords` | 坐标天气 | 否 | 公开 | `lat,lon` | 天气对象/模拟标记 | `WeatherController.coords` |
| 天气 | POST | `/api/weather/batch` | 多城市天气 | 否 | 公开 | 城市字符串数组 | 城市到天气的 Map | `WeatherController.batch` |

## 6. 文件与分析

| 模块 | 请求方式 | 接口路径 | 功能 | 是否登录 | 所需角色 | 请求参数 | 返回结果 | 对应代码 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 文件 | POST | `/api/file/upload` | 上传文件到配置目录 | 是 | 任意登录角色 | multipart `file` | `/files/{随机名}` | `FileController.upload` |
| 分析 | GET | `/api/analytics/overview` | 用户、订单、资源概览 | 是 | admin | 无 | 角色/订单分布、JVM 与汇总 | `AnalyticsController.overview` |

## 7. 主要错误码与语义

| 业务码 | 含义 | 典型场景 |
| ---: | --- | --- |
| 200 | 成功 | 查询、保存、支付状态变更成功 |
| 400 | 输入或业务参数错误 | 日期、数量、邮箱、坐标、状态流转参数不合法 |
| 401 | 未认证/登录失败 | Token 缺失或无效、账号密码错误 |
| 403 | 已认证但无权访问 | 普通用户调用管理接口、跨用户/跨商家资源 |
| 404 | 资源不存在 | 订单、酒店、评价不存在 |
| 405 | 请求方法错误 | 用 GET 打开仅允许 POST 的验证码接口 |
| 409 | 状态冲突或完整性冲突 | 库存不足、订单状态变化、唯一约束冲突 |
| 429 | 频率/锁定限制 | 邮件 60 秒间隔、登录失败锁定 |
| 500 | 未处理异常 | 统一隐藏内部细节 |
| 503 | 依赖服务不可用 | SMTP、Redis 验证码服务异常 |

`AuthInterceptor` 对未认证请求设置 HTTP 401，`RoleGuardInterceptor` 设置 HTTP 403；多数 Controller/异常处理器只返回带业务码的 `Result`，HTTP 状态可能仍为 200。前端请求封装以响应体 `code` 判断成功与否。

## 8. 接口设计局限

- 多个管理 CRUD 直接接收 Entity，DTO 和字段白名单覆盖不完整。
- `/api/route/ai-plan` 匿名开放且无 AI/IP 配额。
- `/api/map/config` 必须向浏览器返回天地图 Key，只能通过域名白名单、权限和额度限制降低风险。
- `/api/file/upload` 未校验扩展名白名单、MIME、内容与大小，且会把底层异常消息返回前端。
- 收藏详情/修改/删除缺少后端对象归属校验。
- 攻略新增/更新未统一调用后端 `InputSanitizer`；显示端已有 HTML 消毒，但服务端仍应补强。
