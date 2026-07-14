# 数据库初始化说明

项目当前统一使用数据库 `guilin_tour`，与 Spring Boot 的默认连接地址一致。

## 从零初始化

在项目根目录执行：

```powershell
mysql -u root -p --default-character-set=utf8mb4 < database/guilin_tour_complete.sql
```

也可以在 MySQL Workbench 中打开 `guilin_tour_complete.sql` 并整份执行。

该脚本会删除 `guilin_tour` 中已有的同名业务表，然后重新创建和初始化数据。已有重要数据时，请先备份。

## 包含的业务

- 用户注册登录、用户/商家/管理员身份
- 景点分类、景点详情、地图资源
- 110 条地图演示资源：32 景点、31 酒店、30 餐饮、14 购物、3 交通
- 旅游攻略、评论审核、收藏
- AI 对话记录与路线规划
- 景区票种、门票订单、模拟支付
- 酒店、独立商家账号、房型库存、酒店订单
- 已支付订单自动关联行程日程
- 订单超时取消、取消/退款库存回补

## 演示账号

| 身份 | 用户名 | 密码 |
|---|---|---|
| 管理员 | `admin` | `AdminDemo2026` |
| 普通用户 | `zhangsan` / `lisi` / `wangwu` | `UserDemo2026` |
| 商家 | `testshop` / `hotel_glbg` | `MerchantDemo2026` |

其他酒店商家用户名按 `hotel_shop_酒店ID` 自动生成，密码均为 `MerchantDemo2026`。这些账号只用于本地课程项目演示，部署前必须修改。

## 事件调度器

脚本会创建每分钟检查一次待支付订单的事件。MySQL 需要开启事件调度器：

```sql
SET GLOBAL event_scheduler = ON;
```

可检查：

```sql
SHOW VARIABLES LIKE 'event_scheduler';
SHOW EVENTS FROM guilin_tour;
SHOW TRIGGERS FROM guilin_tour;
```

## 旧 SQL

旧脚本已移入 `legacy_sql/`，仅用于追溯，不再需要逐个执行。它们存在数据库名不一致、跨库依赖、重复建表和补丁顺序问题。
