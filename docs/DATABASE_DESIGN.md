# 桂林旅游规划系统数据库设计

> 依据 `tourism/database/` 下基础脚本与增量脚本，以及 `entity/`、Mapper 和 Controller 核验。关系图表示代码中的逻辑关联；当前 SQL **没有定义 FOREIGN KEY**。

## 1. 数据库概述

运行配置默认连接 `guilin_tour`，但基础脚本 `guilin_tourism.sql` 创建的是 `guilin_tourism`。多数增量脚本显式操作 `guilin_tour`，因此答辩可说明当前运行库为 `guilin_tour`，同时必须把“数据库名未统一”列为部署问题。

基础脚本和安全迁移均使用 `utf8mb4`；安全迁移指定 `utf8mb4_unicode_ci`。按当前实体可确认 16 张业务表：12 张基础表，加 `map_place`、`hotel_room`、`hotel_order`、`trip_schedule`。

主要业务对象是用户、分类、景点、攻略、评价、收藏、酒店/房型、门票/订单、路线、日程、地图地点和 AI 会话。没有 `roles`、`user_roles`、`trips`、`trip_stops`、留言、餐饮、审计日志表。

## 2. 数据表说明

| 表名 | 业务含义 | 主键与重要字段 | 约束/索引 | 逻辑关系与代码 |
| --- | --- | --- | --- | --- |
| `user` | 用户、商家、管理员账号 | `id`；`username`、`password`、`email`、`status`、`role` | `uk_username`；安全迁移增加 `uk_user_email`、`idx_user_role_status`、角色/哈希 CHECK | 由 `User`、`UserMapper` 使用；一个角色直接存在 `role` 字段 |
| `category` | 景点分类 | `id`；`name`、`icon`、`sort` | 仅主键 | `scenic_spot.category_id` 逻辑引用 |
| `scenic_spot` | 景区景点 | `id`；`category_id`、经纬度、价格、状态、浏览量 | `idx_scenic_category_status` | 关联分类、门票和评论目标 |
| `banner` | 首页轮播 | `id`；标题、图片、链接、排序、状态 | 仅主键 | `BannerController` 与首页使用 |
| `travel_guide` | Markdown 旅游攻略 | `id`；`user_id`、标题、内容、状态、浏览量 | 仅主键 | `user_id` 逻辑关联作者；评论/收藏可用 `target_type=guide` |
| `comment` | 景点/攻略/酒店评价 | `id`；`user_id`、`target_id`、`target_type`、内容、评分、审核状态 | `idx_comment_target_status`、`idx_comment_user`；评分和状态 CHECK | 多态目标，不能由单一外键表达 |
| `favorite` | 用户收藏 | `id`；用户、目标 ID、目标类型 | `uk_user_target(user_id,target_id,target_type)` | 防止同一用户重复收藏同一对象 |
| `hotel` | 酒店/民宿资料 | `id`；增量字段 `merchant_id`；名称、类型、坐标、价格区间、库存汇总 | `merchant_hotel_isolation_20260713.sql` 可增加 `uk_hotel_merchant` | 商家归属、房型与酒店订单的上层对象 |
| `hotel_room` | 酒店房型和库存 | `id`；`hotel_id`、`merchant_id`、价格、库存、早餐、状态 | `idx_room_hotel`、`idx_room_merchant` | 逻辑关联酒店与商家用户 |
| `hotel_order` | 酒店预订 | `id`；订单号、用户、路线、商家、酒店、房型、日期、金额、状态 | 订单号唯一；用户/路线/商家索引 | 支付后按住宿夜晚写入 `trip_schedule` |
| `ticket` | 景点票种与库存 | `id`；`spot_id`、名称、类型、价格、库存、状态 | 仅主键 | `spot_id` 逻辑关联景点 |
| `ticket_order` | 门票订单 | `id`；订单号、`user_id`、增量字段 `plan_id`、票/景点、数量、金额、状态、日期 | `uk_order_no`、用户索引、路线索引 | 支付后生成门票日程 |
| `route_plan` | 用户保存的路线 | `id`；`user_id`、标题、`waypoints` JSON、天数、AI 标志 | `idx_route_plan_user` | 途经点顺序按 JSON 数组顺序保存 |
| `trip_schedule` | 个人日程项 | `id`；用户、路线、日期时间、类型、引用订单、位置、建议 | 用户/路线/日期索引；`uk_schedule_order_night` | `reference_id` 关联票务或酒店订单，取决于 `schedule_type` |
| `map_place` | 地图统一地点库 | `id`；`source_id`、名称、类别、坐标、说明、封面 | `uk_map_name` | `source_id` 可指向酒店等来源，但没有数据库外键 |
| `ai_chat` | AI 会话历史 | `id`；`session_id`、可空用户、角色、内容 | `idx_session` | DeepSeek 读取同一 session 最近 10 条 |

### 2.1 不存在但需求中容易误写的表

- `roles`、`user_roles`：未实现。当前 `user.role` 只能保存一个角色。
- `trips`、`trip_stops`：未实现。对应能力由 `route_plan` 和 `waypoints` JSON 完成。
- 评价表实际名为 `comment`，不是 `review`。
- 留言/反馈表、审计日志表、餐饮表不存在。

## 3. E-R 图

```mermaid
erDiagram
    USER ||--o{ TRAVEL_GUIDE : authors
    USER ||--o{ COMMENT : writes
    USER ||--o{ FAVORITE : owns
    USER ||--o{ ROUTE_PLAN : saves
    USER ||--o{ TICKET_ORDER : places
    USER ||--o{ HOTEL_ORDER : places
    USER ||--o{ TRIP_SCHEDULE : owns
    USER ||--o{ AI_CHAT : may_create
    USER ||--o{ HOTEL : manages_as_merchant

    CATEGORY ||--o{ SCENIC_SPOT : classifies
    SCENIC_SPOT ||--o{ TICKET : offers
    TICKET ||--o{ TICKET_ORDER : ordered_as
    HOTEL ||--o{ HOTEL_ROOM : contains
    HOTEL ||--o{ HOTEL_ORDER : booked_as
    HOTEL_ROOM ||--o{ HOTEL_ORDER : selected_as
    ROUTE_PLAN ||--o{ TICKET_ORDER : optional_source
    ROUTE_PLAN ||--o{ HOTEL_ORDER : optional_source
    ROUTE_PLAN ||--o{ TRIP_SCHEDULE : generates

    USER {
      bigint id PK
      varchar username UK
      varchar password
      varchar email UK
      varchar role
      tinyint status
    }
    CATEGORY {
      bigint id PK
      varchar name
    }
    SCENIC_SPOT {
      bigint id PK
      bigint category_id
      decimal longitude
      decimal latitude
    }
    ROUTE_PLAN {
      bigint id PK
      bigint user_id
      json waypoints
      int total_days
    }
    TRIP_SCHEDULE {
      bigint id PK
      bigint user_id
      bigint plan_id
      varchar schedule_type
      bigint reference_id
    }
    HOTEL {
      bigint id PK
      bigint merchant_id
      varchar name
    }
    HOTEL_ROOM {
      bigint id PK
      bigint hotel_id
      bigint merchant_id
      int stock
    }
    HOTEL_ORDER {
      bigint id PK
      bigint user_id
      bigint plan_id
      bigint hotel_id
      bigint room_id
      varchar status
    }
    TICKET {
      bigint id PK
      bigint spot_id
      int stock
    }
    TICKET_ORDER {
      bigint id PK
      bigint user_id
      bigint plan_id
      bigint ticket_id
      varchar status
    }
    COMMENT {
      bigint id PK
      bigint user_id
      bigint target_id
      varchar target_type
      tinyint status
    }
    FAVORITE {
      bigint id PK
      bigint user_id
      bigint target_id
      varchar target_type
    }
    TRAVEL_GUIDE {
      bigint id PK
      bigint user_id
    }
    AI_CHAT {
      bigint id PK
      varchar session_id
      bigint user_id
    }
```

> Mermaid 连线表示应用逻辑，不表示数据库已创建外键。

## 4. 关键关系说明

### 4.1 用户与角色

当前不是多对多设计。`user.role` 的 CHECK 允许 `user`、`merchant`、`admin`，审核员已由 `remove_auditor_role_20260715.sql` 删除。优点是实现简单，缺点是一个用户无法同时拥有多个角色，权限扩展时需要引入角色表和关联表。

### 4.2 分类与景点

`scenic_spot.category_id` 逻辑引用 `category.id`。景点列表可按分类过滤，安全迁移增加 `(category_id,status)` 组合索引。由于无外键，删除分类不会由数据库自动阻止孤儿景点。

### 4.3 行程与地点

`route_plan.waypoints` 是 JSON 数组，每项可包含名称、坐标、天次、备注、地点类型、访问日期、交通方式、距离、时长和 `sortOrder`。数组位置就是主要顺序来源，`sortOrder` 作为额外字段保留。系统没有 `trip_stops` 中间表，因此这不是数据库层面的多对多关系。

### 4.4 路线、订单和日程

门票/酒店订单可选保存 `plan_id`。支付成功后：

- 门票写一条 `schedule_type=ticket` 日程；
- 酒店按入住到离店之间的每晚写一条 `schedule_type=hotel` 日程；
- `uk_schedule_order_night(user_id,schedule_type,reference_id,schedule_date)` 防止订单日程重复。

### 4.5 评价与用户/目标

`comment.user_id` 指向提交用户；`target_type + target_id` 多态指向景点、攻略或酒店。新增评价状态为 0，管理员可改为公开 1 或驳回 2。多态设计灵活，但数据库无法用普通外键保证目标存在。

### 4.6 审计日志

当前没有审计日志表，也没有用户与审计日志的关系。答辩中应标记为“尚未实现”，不能展示为安全亮点。

## 5. 数据库设计特点与取舍

- **主键：** 所有实体使用自增 BIGINT，便于 MyBatis-Plus 按 ID 操作。
- **唯一约束：** 用户名、邮箱、订单号、收藏组合、地图地点名和订单日程组合用于防重复。
- **索引：** 为角色/状态、评论目标、路线用户、订单用户、房型酒店、商家和日程日期等常用筛选提供索引。
- **CHECK：** MySQL 8 安全迁移约束角色、密码哈希形态、评论评分和审核状态。
- **字符集：** `utf8mb4` 支持中文和 Emoji，适合攻略、评论和地点描述。
- **外键：** 当前没有外键，初始化顺序较宽松，但孤儿数据风险由业务代码承担。
- **扩展性：** `map_place` 和 JSON 途经点适合快速扩展类别；如果需要复杂统计、协作编辑或站点级查询，应新增规范化路线/站点表。

**答辩时怎么讲：** “数据库以 16 张表覆盖用户、资源、订单、路线和日程。课程项目为了快速保存复杂规划面板，将站点存在 JSON 中；订单日程则独立成表以支持按日期查询。数据库没有外键是当前不足，现阶段通过后端归属检查和唯一索引维持关键完整性。”

## 6. 初始化与已知问题

1. `guilin_tourism.sql` 创建 `guilin_tourism`，应用默认连接 `guilin_tour`。
2. `map_places_110.sql` 从旧库 `guilin_tourism.places` 迁移数据，而该表不在当前基础脚本中。
3. 基础脚本不预置用户，但攻略、评论、收藏和订单种子引用用户 ID 2、3、4；无外键时可以插入，但业务身份数据不完整。
4. `merchant_hotel_schema.sql` 包含绑定演示商家的数据语句，依赖特定用户名。
5. 触发器/事件脚本要求数据库账号拥有 `TRIGGER`、`EVENT` 和开启 `event_scheduler` 的权限。

因此当前不能宣称“所有脚本可原样一键从零初始化”。答辩前应准备一份经过空库验证的权威迁移顺序或数据库快照，并明确该快照不含真实账号密码。
