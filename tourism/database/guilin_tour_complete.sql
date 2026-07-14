-- ============================================================================
-- 桂林旅游规划系统：业务完整数据库初始化脚本（整合清洗版）
-- 适用：MySQL 8.0+
-- 数据库：guilin_tour（与 springboot/src/main/resources/application.yml 一致）
-- 生成日期：2026-07-14
--
-- 说明：
-- 1. 已合并原 database 目录中的 13 个 SQL 文件，去除跨库依赖与重复补丁。
-- 2. 本脚本是“从零初始化”脚本，会删除 guilin_tour 中已有同名业务对象和数据。
-- 3. 地图演示资源共 110 条：景点32、酒店31、餐饮30、购物14、交通3。
-- 4. 演示 POI 的坐标/价格仅用于课程项目和功能联调，生产部署前应重新核验。
-- 5. 密码均为 BCrypt 哈希；首次登录后应立即修改演示账号密码。
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `guilin_tour`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;
USE `guilin_tour`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP EVENT IF EXISTS `ev_cancel_expired_orders`;
DROP TRIGGER IF EXISTS `trg_ticket_order_cancel_restore`;
DROP TRIGGER IF EXISTS `trg_hotel_order_cancel_restore`;

DROP TABLE IF EXISTS `trip_schedule`;
DROP TABLE IF EXISTS `hotel_order`;
DROP TABLE IF EXISTS `hotel_room`;
DROP TABLE IF EXISTS `ticket_order`;
DROP TABLE IF EXISTS `ticket`;
DROP TABLE IF EXISTS `favorite`;
DROP TABLE IF EXISTS `comment`;
DROP TABLE IF EXISTS `ai_chat`;
DROP TABLE IF EXISTS `route_plan`;
DROP TABLE IF EXISTS `travel_guide`;
DROP TABLE IF EXISTS `banner`;
DROP TABLE IF EXISTS `map_place`;
DROP TABLE IF EXISTS `hotel`;
DROP TABLE IF EXISTS `scenic_spot`;
DROP TABLE IF EXISTS `category`;
DROP TABLE IF EXISTS `user`;

-- 1. 用户与身份
CREATE TABLE `user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` VARCHAR(50) NOT NULL COMMENT '登录用户名',
  `password` VARCHAR(255) NOT NULL COMMENT 'BCrypt密码哈希',
  `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
  `avatar` VARCHAR(500) DEFAULT NULL COMMENT '头像URL',
  `nickname` VARCHAR(80) DEFAULT NULL COMMENT '昵称/商家显示名',
  `gender` TINYINT NOT NULL DEFAULT 0 COMMENT '0未知1男2女',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1正常0禁用',
  `role` VARCHAR(20) NOT NULL DEFAULT 'user' COMMENT 'user/merchant/admin',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`),
  UNIQUE KEY `uk_user_email` (`email`),
  KEY `idx_user_role_status` (`role`,`status`),
  CONSTRAINT `chk_user_role` CHECK (`role` IN ('user','merchant','admin')),
  CONSTRAINT `chk_user_status` CHECK (`status` IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户';

-- 2. 分类与旅游资源
CREATE TABLE `category` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(50) NOT NULL,
  `icon` VARCHAR(200) DEFAULT NULL,
  `sort` INT NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='景点分类';

CREATE TABLE `scenic_spot` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(120) NOT NULL,
  `category_id` BIGINT DEFAULT NULL,
  `province` VARCHAR(50) DEFAULT NULL,
  `city` VARCHAR(50) DEFAULT NULL,
  `address` VARCHAR(255) DEFAULT NULL,
  `longitude` DECIMAL(10,6) DEFAULT NULL,
  `latitude` DECIMAL(10,6) DEFAULT NULL,
  `price` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `cover` VARCHAR(500) DEFAULT NULL,
  `description` TEXT,
  `open_time` VARCHAR(120) DEFAULT NULL,
  `level` VARCHAR(20) DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1,
  `view_count` INT NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_scenic_name` (`name`),
  KEY `idx_scenic_category` (`category_id`),
  KEY `idx_scenic_city_status` (`city`,`status`),
  KEY `idx_scenic_views` (`view_count`),
  CONSTRAINT `chk_scenic_status` CHECK (`status` IN (0,1)),
  CONSTRAINT `chk_scenic_price` CHECK (`price` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='景区景点';

CREATE TABLE `hotel` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `merchant_id` BIGINT DEFAULT NULL COMMENT '所属商家用户ID，一店一商家',
  `name` VARCHAR(120) NOT NULL,
  `type` VARCHAR(30) DEFAULT '酒店',
  `province` VARCHAR(50) DEFAULT NULL,
  `city` VARCHAR(50) DEFAULT NULL,
  `address` VARCHAR(255) DEFAULT NULL,
  `longitude` DECIMAL(10,6) DEFAULT NULL,
  `latitude` DECIMAL(10,6) DEFAULT NULL,
  `cover` VARCHAR(500) DEFAULT NULL,
  `price_min` DECIMAL(10,2) DEFAULT NULL,
  `price_max` DECIMAL(10,2) DEFAULT NULL,
  `rating` DECIMAL(3,1) NOT NULL DEFAULT 5.0,
  `room_count` INT NOT NULL DEFAULT 0,
  `description` TEXT,
  `facilities` VARCHAR(500) DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_hotel_name` (`name`),
  UNIQUE KEY `uk_hotel_merchant` (`merchant_id`),
  KEY `idx_hotel_city_status` (`city`,`status`),
  KEY `idx_hotel_rating` (`rating`),
  CONSTRAINT `chk_hotel_status` CHECK (`status` IN (0,1)),
  CONSTRAINT `chk_hotel_price` CHECK (`price_min` IS NULL OR `price_max` IS NULL OR `price_max` >= `price_min`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='酒店民宿';

CREATE TABLE `map_place` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `source_id` BIGINT DEFAULT NULL COMMENT '景点或酒店业务表ID',
  `name` VARCHAR(120) NOT NULL,
  `category` VARCHAR(30) NOT NULL COMMENT 'scenic/town/cave/performance/hotel/restaurant/commercial/transport',
  `latitude` DECIMAL(10,6) NOT NULL,
  `longitude` DECIMAL(10,6) NOT NULL,
  `address` VARCHAR(255) DEFAULT NULL,
  `description` TEXT,
  `cover` VARCHAR(500) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_map_place_name` (`name`),
  KEY `idx_map_place_category` (`category`),
  KEY `idx_map_place_source` (`category`,`source_id`),
  KEY `idx_map_place_coordinate` (`latitude`,`longitude`),
  CONSTRAINT `chk_map_latitude` CHECK (`latitude` BETWEEN -90 AND 90),
  CONSTRAINT `chk_map_longitude` CHECK (`longitude` BETWEEN -180 AND 180)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='地图旅游资源';

-- 3. 内容、互动与AI
CREATE TABLE `banner` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(100) DEFAULT NULL,
  `image_url` VARCHAR(500) NOT NULL,
  `link_url` VARCHAR(500) DEFAULT NULL,
  `sort` INT NOT NULL DEFAULT 0,
  `status` TINYINT NOT NULL DEFAULT 1,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_banner_status_sort` (`status`,`sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='首页轮播图';

CREATE TABLE `travel_guide` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `title` VARCHAR(200) NOT NULL,
  `cover` VARCHAR(500) DEFAULT NULL,
  `content` LONGTEXT,
  `view_count` INT NOT NULL DEFAULT 0,
  `status` TINYINT NOT NULL DEFAULT 1,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_guide_user` (`user_id`),
  KEY `idx_guide_status_time` (`status`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='旅游攻略';

CREATE TABLE `comment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `target_id` BIGINT NOT NULL,
  `target_type` VARCHAR(20) NOT NULL COMMENT 'spot/guide/hotel',
  `content` TEXT NOT NULL,
  `rating` TINYINT NOT NULL DEFAULT 5,
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0待审核1通过2拒绝',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_comment_target` (`target_type`,`target_id`,`status`),
  KEY `idx_comment_user` (`user_id`,`create_time`),
  CONSTRAINT `chk_comment_rating` CHECK (`rating` BETWEEN 1 AND 5),
  CONSTRAINT `chk_comment_status` CHECK (`status` IN (0,1,2))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评价与评论';

CREATE TABLE `favorite` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `target_id` BIGINT NOT NULL,
  `target_type` VARCHAR(20) NOT NULL COMMENT 'spot/guide/hotel',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_favorite_user_target` (`user_id`,`target_id`,`target_type`),
  KEY `idx_favorite_user_time` (`user_id`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户收藏';

CREATE TABLE `route_plan` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `title` VARCHAR(200) NOT NULL,
  `description` TEXT,
  `waypoints` JSON DEFAULT NULL,
  `total_distance` DECIMAL(10,2) DEFAULT NULL,
  `total_days` INT DEFAULT NULL,
  `ai_generated` TINYINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_route_user_time` (`user_id`,`create_time`),
  CONSTRAINT `chk_route_days` CHECK (`total_days` IS NULL OR `total_days` > 0),
  CONSTRAINT `chk_route_ai` CHECK (`ai_generated` IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI与自定义路线规划';

CREATE TABLE `ai_chat` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `session_id` VARCHAR(100) NOT NULL,
  `user_id` BIGINT DEFAULT NULL,
  `role` VARCHAR(20) NOT NULL COMMENT 'user/assistant',
  `content` TEXT NOT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ai_chat_session_time` (`session_id`,`create_time`),
  KEY `idx_ai_chat_user` (`user_id`,`create_time`),
  CONSTRAINT `chk_ai_chat_role` CHECK (`role` IN ('user','assistant','system'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI对话记录';

-- 4. 门票与酒店预订
CREATE TABLE `ticket` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `spot_id` BIGINT NOT NULL,
  `name` VARCHAR(120) NOT NULL,
  `type` VARCHAR(30) DEFAULT NULL,
  `price` DECIMAL(10,2) NOT NULL,
  `original_price` DECIMAL(10,2) DEFAULT NULL,
  `stock` INT NOT NULL DEFAULT 0,
  `description` TEXT,
  `valid_days` INT NOT NULL DEFAULT 30,
  `status` TINYINT NOT NULL DEFAULT 1,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ticket_spot_name` (`spot_id`,`name`),
  KEY `idx_ticket_spot_status` (`spot_id`,`status`),
  CONSTRAINT `chk_ticket_price` CHECK (`price` >= 0),
  CONSTRAINT `chk_ticket_stock` CHECK (`stock` >= 0),
  CONSTRAINT `chk_ticket_status` CHECK (`status` IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='景区票种';

CREATE TABLE `ticket_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_no` VARCHAR(50) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `plan_id` BIGINT DEFAULT NULL,
  `ticket_id` BIGINT NOT NULL,
  `spot_id` BIGINT NOT NULL,
  `ticket_name` VARCHAR(120) DEFAULT NULL,
  `quantity` INT NOT NULL DEFAULT 1,
  `unit_price` DECIMAL(10,2) NOT NULL,
  `total_amount` DECIMAL(10,2) NOT NULL,
  `status` VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT 'pending/paid/cancelled/refunded/completed',
  `payment_method` VARCHAR(30) DEFAULT NULL,
  `contact_name` VARCHAR(50) DEFAULT NULL,
  `contact_phone` VARCHAR(20) DEFAULT NULL,
  `visit_date` DATE DEFAULT NULL,
  `pay_time` DATETIME DEFAULT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ticket_order_no` (`order_no`),
  KEY `idx_ticket_order_user` (`user_id`,`create_time`),
  KEY `idx_ticket_order_plan` (`plan_id`),
  KEY `idx_ticket_order_status_time` (`status`,`create_time`),
  CONSTRAINT `chk_ticket_order_quantity` CHECK (`quantity` > 0),
  CONSTRAINT `chk_ticket_order_amount` CHECK (`unit_price` >= 0 AND `total_amount` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门票订单';

CREATE TABLE `hotel_room` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `hotel_id` BIGINT NOT NULL,
  `merchant_id` BIGINT NOT NULL,
  `room_name` VARCHAR(100) NOT NULL,
  `bed_type` VARCHAR(50) DEFAULT NULL,
  `price` DECIMAL(10,2) NOT NULL,
  `stock` INT NOT NULL DEFAULT 0,
  `breakfast` TINYINT NOT NULL DEFAULT 0,
  `status` TINYINT NOT NULL DEFAULT 1,
  `cover` VARCHAR(500) DEFAULT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_hotel_room_name` (`hotel_id`,`room_name`),
  KEY `idx_room_merchant` (`merchant_id`,`status`),
  KEY `idx_room_hotel_price` (`hotel_id`,`status`,`price`),
  CONSTRAINT `chk_room_price` CHECK (`price` >= 0),
  CONSTRAINT `chk_room_stock` CHECK (`stock` >= 0),
  CONSTRAINT `chk_room_flags` CHECK (`breakfast` IN (0,1) AND `status` IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='酒店房型与库存';

CREATE TABLE `hotel_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_no` VARCHAR(50) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `plan_id` BIGINT DEFAULT NULL,
  `merchant_id` BIGINT NOT NULL,
  `hotel_id` BIGINT NOT NULL,
  `room_id` BIGINT NOT NULL,
  `hotel_name` VARCHAR(120) DEFAULT NULL,
  `room_name` VARCHAR(100) DEFAULT NULL,
  `guest_name` VARCHAR(50) DEFAULT NULL,
  `guest_phone` VARCHAR(20) DEFAULT NULL,
  `check_in` DATE NOT NULL,
  `check_out` DATE NOT NULL,
  `nights` INT NOT NULL DEFAULT 1,
  `quantity` INT NOT NULL DEFAULT 1,
  `total_amount` DECIMAL(10,2) NOT NULL,
  `status` VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT 'pending/paid/confirmed/completed/cancelled/refunded',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_hotel_order_no` (`order_no`),
  KEY `idx_hotel_order_user` (`user_id`,`create_time`),
  KEY `idx_hotel_order_plan` (`plan_id`),
  KEY `idx_hotel_order_merchant` (`merchant_id`,`status`),
  KEY `idx_hotel_order_status_time` (`status`,`create_time`),
  CONSTRAINT `chk_hotel_order_dates` CHECK (`check_out` > `check_in`),
  CONSTRAINT `chk_hotel_order_quantity` CHECK (`nights` > 0 AND `quantity` > 0),
  CONSTRAINT `chk_hotel_order_amount` CHECK (`total_amount` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='酒店订单';

-- 5. 行程日程
CREATE TABLE `trip_schedule` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `plan_id` BIGINT DEFAULT NULL,
  `schedule_date` DATE NOT NULL,
  `start_time` TIME DEFAULT NULL,
  `end_time` TIME DEFAULT NULL,
  `title` VARCHAR(150) NOT NULL,
  `schedule_type` VARCHAR(30) NOT NULL DEFAULT 'activity' COMMENT 'activity/ticket/hotel/transport/meal',
  `reference_id` BIGINT DEFAULT NULL,
  `location` VARCHAR(255) DEFAULT NULL,
  `notes` TEXT,
  `travel_advice` TEXT,
  `status` VARCHAR(20) NOT NULL DEFAULT 'planned',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_schedule_order_night` (`user_id`,`schedule_type`,`reference_id`,`schedule_date`),
  KEY `idx_schedule_user_plan` (`user_id`,`plan_id`),
  KEY `idx_schedule_date_time` (`schedule_date`,`start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户行程日程卡片';

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================================
-- 初始化数据
-- ============================================================================

INSERT INTO `user`
(`id`,`username`,`password`,`email`,`nickname`,`role`,`avatar`,`gender`,`status`) VALUES
(1,'admin','$2a$10$z67HeIS.hF4KGHYlfgYrYetoavjXUpinmXE0m8m6ZMJQ5zvUSCM2G','admin@guilin.local','系统管理员','admin','https://api.dicebear.com/7.x/initials/svg?seed=admin',0,1),
(2,'zhangsan','$2a$10$q8p2t0mvbYYHoKPWoe0TOOiPG22Tciy.6rgT29WTchMDTT1wXFU9G','zhangsan@example.com','张三','user','https://api.dicebear.com/7.x/avataaars/svg?seed=zhangsan',1,1),
(3,'lisi','$2a$10$q8p2t0mvbYYHoKPWoe0TOOiPG22Tciy.6rgT29WTchMDTT1wXFU9G','lisi@example.com','李四','user','https://api.dicebear.com/7.x/avataaars/svg?seed=lisi',2,1),
(4,'wangwu','$2a$10$q8p2t0mvbYYHoKPWoe0TOOiPG22Tciy.6rgT29WTchMDTT1wXFU9G','wangwu@example.com','王五','user','https://api.dicebear.com/7.x/avataaars/svg?seed=wangwu',1,1),
(5,'traveler_a','$2a$10$q8p2t0mvbYYHoKPWoe0TOOiPG22Tciy.6rgT29WTchMDTT1wXFU9G','traveler.a@example.com','山水旅人','user','https://api.dicebear.com/7.x/avataaars/svg?seed=traveler-a',0,1),
(6,'traveler_b','$2a$10$q8p2t0mvbYYHoKPWoe0TOOiPG22Tciy.6rgT29WTchMDTT1wXFU9G','traveler.b@example.com','漓江漫游者','user','https://api.dicebear.com/7.x/avataaars/svg?seed=traveler-b',0,1),
(7,'testshop','$2a$10$P/CfmwHUJf/U8qo/X4CMbetHfMLeFCOV5gYk9pxIqtTvYMvZuDvba','testshop@example.com','桂林漓江大瀑布饭店运营部','merchant','https://api.dicebear.com/7.x/initials/svg?seed=testshop',0,1),
(8,'hotel_glbg','$2a$10$P/CfmwHUJf/U8qo/X4CMbetHfMLeFCOV5gYk9pxIqtTvYMvZuDvba','hotel.glbg@example.com','桂林宾馆运营部','merchant','https://api.dicebear.com/7.x/initials/svg?seed=glbg',0,1);

-- 演示账号密码：管理员 AdminDemo2026；普通用户 UserDemo2026；商家 MerchantDemo2026。

INSERT INTO `category` (`id`,`name`,`icon`,`sort`) VALUES
(1,'自然风光','🏞️',1),(2,'历史文化','🏛️',2),(3,'主题演艺','🎭',3),
(4,'城市地标','🏙️',4),(5,'乡村民俗','🌾',5);

INSERT INTO `map_place`
(`name`,`category`,`latitude`,`longitude`,`address`,`description`,`cover`) VALUES
('象鼻山','scenic',25.2706,110.2964,'桂林市象山区滨江路','桂林城市山水地标','/img/xiangbi.jpg'),
('漓江风景区','scenic',25.2736,110.2991,'桂林市漓江沿岸','桂林山水核心游览区','/img/lijiang.jpg'),
('阳朔西街','town',24.7781,110.4974,'阳朔县西街','阳朔历史街区与休闲商业街','/img/yulong.jpg'),
('龙脊梯田','scenic',25.7419,110.0125,'龙胜各族自治县龙脊镇','梯田与民族村寨景观','/img/longji.jpg'),
('叠彩山','scenic',25.2983,110.2967,'桂林市叠彩区叠彩路','俯瞰桂林城区的山岳景区','/img/lijiang.jpg'),
('银子岩','cave',24.4972,110.3453,'荔浦市马岭镇','喀斯特溶洞景观','/img/yulong.jpg'),
('七星公园','scenic',25.2808,110.3269,'桂林市七星区七星路','桂林综合性城市公园','/img/lijiang.jpg'),
('两江四湖','scenic',25.285,110.29,'桂林市中心城区','桂林环城水系夜游景观','/img/lijiang.jpg'),
('冠岩景区','cave',25.0272,110.4356,'桂林市雁山区草坪乡','漓江沿岸岩洞与地下河景观','/img/lijiang.jpg'),
('独秀峰王城景区','scenic',25.2783,110.2908,'桂林市秀峰区王城路','历史文化与山岳景观结合景区','/img/xiangbi.jpg'),
('芦笛岩','cave',25.3069,110.2577,'桂林市秀峰区芦笛路','桂林代表性溶洞景区','/img/lijiang.jpg'),
('遇龙河景区','scenic',24.7755,110.4102,'阳朔县白沙镇','田园河流与竹筏体验区','/img/yulong.jpg'),
('十里画廊','scenic',24.738,110.489,'阳朔县高田镇','阳朔骑行与田园观光线路','/img/yulong.jpg'),
('兴坪古镇','town',24.9178,110.526,'阳朔县兴坪镇','漓江沿岸历史古镇','/img/lijiang.jpg'),
('九马画山','scenic',24.9701,110.5005,'阳朔县兴坪镇','漓江沿岸经典山水景观','/img/lijiang.jpg'),
('黄布倒影','scenic',24.9227,110.5199,'阳朔县兴坪镇','漓江精华段倒影景观','/img/lijiang.jpg'),
('世外桃源景区','scenic',24.8695,110.3975,'阳朔县白沙镇','田园水乡与民族文化体验区','/img/yulong.jpg'),
('月亮山','scenic',24.7272,110.4958,'阳朔县高田镇','天然拱洞山体景观','/img/yulong.jpg'),
('相公山','scenic',24.95,110.5927,'阳朔县兴坪镇','漓江第一湾摄影观景点','/img/lijiang.jpg'),
('桂海晴岚','scenic',25.1955,110.3253,'桂林市七星区航天路','峰林草地郊野景观','/img/lijiang.jpg'),
('尧山景区','scenic',25.3067,110.3945,'桂林市七星区靖江路','桂林市区登高观景地','/img/lijiang.jpg'),
('大圩古镇','town',25.1841,110.4157,'灵川县大圩镇','漓江东岸历史古镇','/img/lijiang.jpg'),
('兴安灵渠','scenic',25.6094,110.6712,'兴安县双灵路','古代水利工程文化景区','/img/longji.jpg'),
('资源八角寨','scenic',26.1112,110.5578,'资源县梅溪镇','丹霞地貌景区','/img/longji.jpg'),
('猫儿山','scenic',25.8945,110.4828,'兴安县华江乡','山地自然保护区与漓江源头','/img/longji.jpg'),
('海洋银杏','scenic',25.1927,110.5691,'灵川县海洋乡','秋季银杏村落景观','/img/longji.jpg'),
('古东瀑布','scenic',25.1026,110.4557,'灵川县大圩镇古东村','森林瀑布与亲水体验区','/img/lijiang.jpg'),
('桂林千古情景区','performance',24.7892,110.4615,'阳朔县千古情大道','桂林文化主题演艺景区','/img/yulong.jpg'),
('日月双塔文化公园','scenic',25.268,110.2916,'桂林市秀峰区文明路','桂林城市湖景与文化地标','/img/xiangbi.jpg'),
('伏波山','scenic',25.2872,110.3034,'桂林市秀峰区滨江路','漓江沿岸山岳与石刻景观','/img/lijiang.jpg'),
('靖江王府','town',25.279,110.2905,'桂林市秀峰区王城路','明代王府历史文化景点','/img/xiangbi.jpg'),
('刘三姐大观园','performance',25.2688,110.2706,'桂林市秀峰区桃花江路','桂林民族文化展示与演艺园区','/img/xiangbi.jpg'),
('桂林漓江大瀑布饭店','hotel',25.245,110.27,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林宾馆','hotel',25.255,110.28,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林榕湖饭店','hotel',25.265,110.29,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林山水情大酒店','hotel',25.275,110.3,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林喜来登饭店','hotel',25.285,110.31,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林香格里拉酒店','hotel',25.295,110.32,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林正阳璞云酒店','hotel',25.245,110.33,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林泊隐一念间酒店','hotel',25.255,110.27,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林璟象酒店','hotel',25.265,110.28,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林静观茗楼度假酒店','hotel',25.275,110.29,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林白公馆','hotel',25.285,110.3,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林会展国际酒店','hotel',25.295,110.31,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林国际饭店','hotel',25.245,110.32,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林桂山华星酒店','hotel',25.255,110.33,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林丽笙酒店','hotel',25.265,110.27,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林中心智选假日酒店','hotel',25.275,110.28,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林象山智选假日酒店','hotel',25.285,110.29,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('桂林临桂花样年福朋喜来登酒店','hotel',25.295,110.3,'桂林市中心城区','桂林旅行住宿演示资源','/img/lijiang.jpg'),
('阳朔糖舍酒店','hotel',24.846,110.45,'阳朔县旅游度假区','桂林旅行住宿演示资源','/img/yulong.jpg'),
('阳朔悦榕庄','hotel',24.868,110.468,'阳朔县旅游度假区','桂林旅行住宿演示资源','/img/yulong.jpg'),
('阳朔河畔度假酒店','hotel',24.78,110.486,'阳朔县旅游度假区','桂林旅行住宿演示资源','/img/yulong.jpg'),
('阳朔碧莲江景大酒店','hotel',24.802,110.504,'阳朔县旅游度假区','桂林旅行住宿演示资源','/img/yulong.jpg'),
('阳朔西街亚朵酒店','hotel',24.824,110.522,'阳朔县旅游度假区','桂林旅行住宿演示资源','/img/yulong.jpg'),
('阳朔遇龙河度假酒店','hotel',24.846,110.54,'阳朔县旅游度假区','桂林旅行住宿演示资源','/img/yulong.jpg'),
('阳朔漓画陈家花园酒店','hotel',24.868,110.45,'阳朔县旅游度假区','桂林旅行住宿演示资源','/img/yulong.jpg'),
('兴坪漓江客栈','hotel',24.78,110.468,'阳朔县旅游度假区','桂林旅行住宿演示资源','/img/yulong.jpg'),
('漓江渔村客栈','hotel',24.802,110.486,'阳朔县旅游度假区','桂林旅行住宿演示资源','/img/yulong.jpg'),
('龙脊梯田景区民宿','hotel',25.748,110.046,'龙胜各族自治县旅游区','桂林旅行住宿演示资源','/img/longji.jpg'),
('龙脊云渡全景山房','hotel',25.7,110.01,'龙胜各族自治县旅游区','桂林旅行住宿演示资源','/img/longji.jpg'),
('龙脊田头寨观景酒店','hotel',25.716,110.022,'龙胜各族自治县旅游区','桂林旅行住宿演示资源','/img/longji.jpg'),
('龙胜温泉度假酒店','hotel',25.732,110.034,'龙胜各族自治县旅游区','桂林旅行住宿演示资源','/img/longji.jpg'),
('椿记烧鹅中山店','restaurant',25.255,110.275,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('椿记烧鹅七星店','restaurant',25.26,110.281,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('阿甘酒家正阳店','restaurant',25.265,110.287,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('阿甘酒家叠彩店','restaurant',25.27,110.293,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('小南国文明路店','restaurant',25.275,110.299,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('桂林人旺角美食街店','restaurant',25.28,110.305,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('崇善米粉总店','restaurant',25.285,110.311,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('石记米粉','restaurant',25.29,110.317,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('明桂米粉','restaurant',25.295,110.323,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('老东江米粉','restaurant',25.3,110.275,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('同来馆米粉','restaurant',25.255,110.281,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('又益轩米粉','restaurant',25.26,110.287,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('王城醋血鸭','restaurant',25.265,110.293,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('金龙寨解放桥店','restaurant',25.27,110.299,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('澳门酒家中心广场店','restaurant',25.275,110.305,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('桂林粥城杉湖店','restaurant',25.28,110.311,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('新郭记油茶','restaurant',25.285,110.317,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('侗家古寨油茶馆','restaurant',25.29,110.323,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/xiangbi.jpg'),
('谢三姐啤酒鱼','restaurant',24.76,110.498,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/yulong.jpg'),
('大师傅金奖啤酒鱼','restaurant',24.775,110.51,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/yulong.jpg'),
('刘姐啤酒鱼','restaurant',24.79,110.522,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/yulong.jpg'),
('阳朔西街啤酒鱼体验店','restaurant',24.805,110.45,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/yulong.jpg'),
('遇龙河农家菜馆','restaurant',24.82,110.462,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/yulong.jpg'),
('兴坪古镇漓江人家','restaurant',24.835,110.474,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/yulong.jpg'),
('龙脊竹筒饭体验店','restaurant',24.76,110.486,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/yulong.jpg'),
('龙胜长桌宴体验馆','restaurant',24.775,110.498,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/yulong.jpg'),
('船家油茶店','restaurant',24.79,110.51,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/yulong.jpg'),
('桂林田螺酿小馆','restaurant',24.805,110.522,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/yulong.jpg'),
('恭城油茶体验馆','restaurant',24.82,110.45,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/yulong.jpg'),
('桂林特色小吃集合店','restaurant',24.835,110.462,'桂林餐饮商圈','桂林特色餐饮演示资源','/img/yulong.jpg'),
('正阳步行街','commercial',25.26,110.28,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('东西巷','commercial',25.268,110.288,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('微笑堂商厦','commercial',25.276,110.296,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('桂林万象城','commercial',25.284,110.304,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('桂林中心广场','commercial',25.292,110.312,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('联达商业广场','commercial',25.3,110.32,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('益华城','commercial',25.308,110.28,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('客世界广场','commercial',25.26,110.288,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('阳朔益田西街','commercial',25.268,110.296,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('阳朔戏楼商业街','commercial',24.787,110.51,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('桂林特产伴手礼中心','commercial',24.799,110.47,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('桂花公社体验店','commercial',24.811,110.48,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('桂林三花酒文化体验店','commercial',24.775,110.49,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('桂林罗汉果特产店','commercial',24.787,110.5,'桂林商业区域','购物与伴手礼演示资源','/img/xiangbi.jpg'),
('桂林站','transport',25.261,110.284,'桂林市象山区中山南路','铁路交通枢纽','/img/xiangbi.jpg'),
('桂林北站','transport',25.3308,110.3012,'桂林市叠彩区站前路','高铁与铁路交通枢纽','/img/lijiang.jpg'),
('桂林两江国际机场','transport',25.2198,110.0392,'桂林市临桂区两江镇','航空交通枢纽','/img/lijiang.jpg');

-- 地图景点同步为可详情展示、可评价、可订票的景点实体。
INSERT INTO `scenic_spot`
(`name`,`category_id`,`province`,`city`,`address`,`longitude`,`latitude`,`price`,`cover`,`description`,`open_time`,`level`,`status`,`view_count`)
SELECT
  m.name,
  CASE WHEN m.category='town' THEN 2 WHEN m.category='performance' THEN 3 ELSE 1 END,
  '广西壮族自治区',
  CASE
    WHEN m.latitude < 25.0 THEN '阳朔县'
    WHEN m.latitude > 25.55 THEN '桂林周边县域'
    ELSE '桂林市'
  END,
  m.address,m.longitude,m.latitude,
  CASE
    WHEN m.name LIKE '%漓江%' THEN 210
    WHEN m.name LIKE '%遇龙河%' THEN 160
    WHEN m.name LIKE '%银子岩%' THEN 65
    WHEN m.name LIKE '%千古情%' THEN 260
    WHEN m.name LIKE '%王城%' OR m.name LIKE '%靖江%' THEN 100
    WHEN m.name LIKE '%两江四湖%' THEN 150
    WHEN m.name LIKE '%龙脊%' THEN 100
    WHEN m.name LIKE '%芦笛岩%' THEN 90
    WHEN m.name LIKE '%冠岩%' THEN 80
    WHEN m.name LIKE '%古东瀑布%' THEN 75
    WHEN m.name LIKE '%尧山%' THEN 45
    ELSE 0
  END,
  m.cover,m.description,'08:00-18:00（以景区公告为准）',NULL,1,
  1200 + MOD(m.id * 37, 1800)
FROM `map_place` m
WHERE m.category IN ('scenic','town','cave','performance')
ORDER BY m.id;

UPDATE `map_place` m
JOIN `scenic_spot` s ON s.name=m.name
SET m.source_id=s.id
WHERE m.category IN ('scenic','town','cave','performance');

-- 地图酒店同步为可维护、可下单的酒店实体。
INSERT INTO `hotel`
(`name`,`type`,`province`,`city`,`address`,`longitude`,`latitude`,`cover`,`price_min`,`price_max`,`rating`,`room_count`,`description`,`facilities`,`status`)
SELECT
  m.name,
  CASE WHEN m.name LIKE '%民宿%' THEN '民宿' WHEN m.name LIKE '%客栈%' OR m.name LIKE '%山房%' THEN '客栈' ELSE '酒店' END,
  '广西壮族自治区',
  CASE WHEN m.latitude < 25.0 THEN '阳朔县' WHEN m.latitude > 25.55 THEN '龙胜各族自治县' ELSE '桂林市' END,
  m.address,m.longitude,m.latitude,m.cover,
  188 + MOD(m.id,8)*55,
  588 + MOD(m.id,8)*120,
  4.3 + MOD(m.id,7)*0.1,
  20,
  CONCAT(m.name,'提供桂林旅行住宿服务，可查看房型、价格和库存并完成模拟预订。'),
  '免费WiFi,行李寄存,24小时前台,空调,独立卫浴',1
FROM `map_place` m
WHERE m.category='hotel'
ORDER BY m.id;

UPDATE `map_place` m JOIN `hotel` h ON h.name=m.name
SET m.source_id=h.id WHERE m.category='hotel';

-- 前两家酒店使用固定演示商家，其余酒店自动创建独立商家账号。
UPDATE `hotel` h
JOIN `user` u ON u.username=CASE
  WHEN h.name='桂林漓江大瀑布饭店' THEN 'testshop'
  WHEN h.name='桂林宾馆' THEN 'hotel_glbg'
  ELSE '__none__' END
SET h.merchant_id=u.id
WHERE h.name IN ('桂林漓江大瀑布饭店','桂林宾馆');

INSERT INTO `user` (`username`,`password`,`email`,`nickname`,`avatar`,`gender`,`status`,`role`)
SELECT CONCAT('hotel_shop_',h.id),'$2a$10$P/CfmwHUJf/U8qo/X4CMbetHfMLeFCOV5gYk9pxIqtTvYMvZuDvba',CONCAT('hotel_shop_',h.id,'@example.com'),
       CONCAT(h.name,'运营账号'),CONCAT('https://api.dicebear.com/7.x/initials/svg?seed=hotel-',h.id),0,1,'merchant'
FROM `hotel` h
WHERE h.merchant_id IS NULL
ORDER BY h.id;

UPDATE `hotel` h JOIN `user` u ON u.username=CONCAT('hotel_shop_',h.id)
SET h.merchant_id=u.id WHERE h.merchant_id IS NULL;

-- 所有景点至少一个票种，免费景点使用0元预约票。
INSERT INTO `ticket`
(`spot_id`,`name`,`type`,`price`,`original_price`,`stock`,`description`,`valid_days`,`status`)
SELECT s.id,
       CONCAT(s.name,IF(s.price=0,'-免费预约票','-成人票')),
       IF(s.price=0,'免费预约','成人票'),s.price,s.price,1000,
       CONCAT('适用于',s.name,'。请按预约日期入园，开放规则以景区公告为准。'),30,1
FROM `scenic_spot` s;

-- 为热门收费景点增加学生/儿童等票种。
INSERT IGNORE INTO `ticket`
(`spot_id`,`name`,`type`,`price`,`original_price`,`stock`,`description`,`valid_days`,`status`)
SELECT id,CONCAT(name,'-学生票'),'学生票',ROUND(price*0.55,2),price,300,'凭有效学生证使用。',30,1
FROM `scenic_spot` WHERE price>0 AND name IN ('象鼻山','漓江风景区','龙脊梯田','银子岩','七星公园');

-- 每家酒店两个基础房型。
INSERT INTO `hotel_room`
(`hotel_id`,`merchant_id`,`room_name`,`bed_type`,`price`,`stock`,`breakfast`,`status`,`cover`)
SELECT h.id,h.merchant_id,'舒适大床房','1张1.8米大床',h.price_min,12,0,1,h.cover FROM `hotel` h;
INSERT INTO `hotel_room`
(`hotel_id`,`merchant_id`,`room_name`,`bed_type`,`price`,`stock`,`breakfast`,`status`,`cover`)
SELECT h.id,h.merchant_id,'山景双床房','2张1.2米单人床',LEAST(h.price_max,h.price_min+180),8,1,1,h.cover FROM `hotel` h;
UPDATE `hotel` h SET h.room_count=(SELECT COALESCE(SUM(r.stock),0) FROM `hotel_room` r WHERE r.hotel_id=h.id AND r.status=1);

INSERT INTO `banner` (`title`,`image_url`,`link_url`,`sort`,`status`) VALUES
('一江碧水入画来','/img/lijiang.jpg','/route',1,1),
('象鼻山水印桂林','/img/xiangbi.jpg','/scenic',2,1),
('遇龙河畔慢旅行','/img/yulong.jpg','/route',3,1),
('龙脊梯田云上行','/img/longji.jpg','/route',4,1);

INSERT INTO `travel_guide` (`user_id`,`title`,`cover`,`content`,`view_count`,`status`) VALUES
(2,'桂林漓江三日精华游完全攻略','/img/lijiang.jpg','# 桂林漓江三日精华游

第一天游览象鼻山、叠彩山和两江四湖；第二天安排漓江与阳朔西街；第三天前往龙脊梯田。',3280,1),
(3,'阳朔骑行攻略：遇龙河一日游','/img/yulong.jpg','# 阳朔遇龙河骑行

推荐西街、遇龙桥、旧县村、十里画廊路线，注意防晒并预留休息时间。',2150,1),
(4,'龙脊梯田两天一夜深度游','/img/longji.jpg','# 龙脊梯田深度体验

建议住景区一晚，分别体验日落、晨雾、壮族村寨与梯田徒步。',4570,1);

-- 每个景点初始化三条已审核演示评价。
INSERT INTO `comment` (`user_id`,`target_id`,`target_type`,`content`,`rating`,`status`)
SELECT 2,s.id,'spot',CONCAT('在',s.name,'游览体验很好，建议提前查看开放时间并尽早到达。'),5,1 FROM `scenic_spot` s
UNION ALL
SELECT 3,s.id,'spot',CONCAT(s.name,'交通指引清楚，现场秩序不错，适合加入桂林旅行日程。'),4,1 FROM `scenic_spot` s
UNION ALL
SELECT 4,s.id,'spot',CONCAT('这次专门安排了',s.name,'，实际游览值得推荐。'),5,1 FROM `scenic_spot` s;

INSERT INTO `comment` (`user_id`,`target_id`,`target_type`,`content`,`rating`,`status`) VALUES
(2,1,'guide','攻略路线清晰，适合第一次到桂林的游客。',5,1),
(3,2,'guide','骑行安排实用，时间和路线建议都很明确。',4,1),
(5,1,'hotel','酒店位置方便，房型信息与预订流程完整。',5,1),
(6,2,'hotel','入住信息展示清楚，适合作为课程项目演示。',4,1),
(5,3,'spot','这是一条待管理员审核的演示评价。',4,0);

INSERT INTO `favorite` (`user_id`,`target_id`,`target_type`) VALUES
(2,1,'spot'),(2,2,'spot'),(2,1,'guide'),(3,4,'spot'),(3,2,'guide'),(4,1,'hotel'),(5,2,'hotel');

-- 示例路线，waypoints字段与前端 RoutePlanDTO 使用结构一致。
INSERT INTO `route_plan`
(`id`,`user_id`,`title`,`description`,`waypoints`,`total_distance`,`total_days`,`ai_generated`) VALUES
(1,2,'桂林山水三日游','AI生成的桂林市区、漓江阳朔和龙脊梯田路线',
 JSON_ARRAY(
   JSON_OBJECT('day',1,'placeId',(SELECT id FROM map_place WHERE name='象鼻山'),'placeName','象鼻山','placeType','scenic','visitDate','2026-08-01'),
   JSON_OBJECT('day',1,'placeId',(SELECT id FROM map_place WHERE name='两江四湖'),'placeName','两江四湖','placeType','scenic','visitDate','2026-08-01'),
   JSON_OBJECT('day',2,'placeId',(SELECT id FROM map_place WHERE name='漓江风景区'),'placeName','漓江风景区','placeType','scenic','visitDate','2026-08-02'),
   JSON_OBJECT('day',2,'placeId',(SELECT id FROM map_place WHERE name='阳朔西街'),'placeName','阳朔西街','placeType','scenic','visitDate','2026-08-02'),
   JSON_OBJECT('day',3,'placeId',(SELECT id FROM map_place WHERE name='龙脊梯田'),'placeName','龙脊梯田','placeType','scenic','visitDate','2026-08-03')
 ),186.50,3,1),
(2,3,'阳朔周末慢旅行','自定义遇龙河、十里画廊与阳朔住宿路线',
 JSON_ARRAY(
   JSON_OBJECT('day',1,'placeId',(SELECT id FROM map_place WHERE name='遇龙河景区'),'placeName','遇龙河景区','placeType','scenic','visitDate','2026-08-08'),
   JSON_OBJECT('day',1,'placeId',(SELECT id FROM map_place WHERE name='十里画廊'),'placeName','十里画廊','placeType','scenic','visitDate','2026-08-08'),
   JSON_OBJECT('day',1,'placeId',(SELECT id FROM map_place WHERE name='阳朔糖舍酒店'),'placeName','阳朔糖舍酒店','placeType','hotel','visitDate','2026-08-08')
 ),28.00,2,0);

INSERT INTO `ai_chat` (`session_id`,`user_id`,`role`,`content`) VALUES
('demo-session-001',2,'user','请帮我安排桂林三日游，偏好山水和摄影。'),
('demo-session-001',2,'assistant','已为你生成桂林市区、漓江阳朔和龙脊梯田三日路线。');

-- 示例门票订单：一笔已支付，一笔待支付。
INSERT INTO `ticket_order`
(`order_no`,`user_id`,`plan_id`,`ticket_id`,`spot_id`,`ticket_name`,`quantity`,`unit_price`,`total_amount`,`status`,`payment_method`,`contact_name`,`contact_phone`,`visit_date`,`pay_time`)
SELECT 'GLT202608010001',2,1,t.id,t.spot_id,t.name,2,t.price,t.price*2,'paid','mock_pay','张三','13800000001','2026-08-01',NOW()
FROM `ticket` t JOIN `scenic_spot` s ON s.id=t.spot_id WHERE s.name='象鼻山' ORDER BY t.id LIMIT 1;
INSERT INTO `ticket_order`
(`order_no`,`user_id`,`plan_id`,`ticket_id`,`spot_id`,`ticket_name`,`quantity`,`unit_price`,`total_amount`,`status`,`contact_name`,`contact_phone`,`visit_date`)
SELECT 'GLT202608020001',3,2,t.id,t.spot_id,t.name,1,t.price,t.price,'pending','李四','13800000002','2026-08-08'
FROM `ticket` t JOIN `scenic_spot` s ON s.id=t.spot_id WHERE s.name='遇龙河景区' ORDER BY t.id LIMIT 1;

-- 示例酒店订单：一笔已支付两晚，一笔待支付。
INSERT INTO `hotel_order`
(`order_no`,`user_id`,`plan_id`,`merchant_id`,`hotel_id`,`room_id`,`hotel_name`,`room_name`,`guest_name`,`guest_phone`,`check_in`,`check_out`,`nights`,`quantity`,`total_amount`,`status`)
SELECT 'GLH202608010001',2,1,h.merchant_id,h.id,r.id,h.name,r.room_name,'张三','13800000001','2026-08-01','2026-08-03',2,1,r.price*2,'paid'
FROM `hotel` h JOIN `hotel_room` r ON r.hotel_id=h.id AND r.room_name='舒适大床房'
WHERE h.name='桂林漓江大瀑布饭店' LIMIT 1;
INSERT INTO `hotel_order`
(`order_no`,`user_id`,`plan_id`,`merchant_id`,`hotel_id`,`room_id`,`hotel_name`,`room_name`,`guest_name`,`guest_phone`,`check_in`,`check_out`,`nights`,`quantity`,`total_amount`,`status`)
SELECT 'GLH202608080001',3,2,h.merchant_id,h.id,r.id,h.name,r.room_name,'李四','13800000002','2026-08-08','2026-08-09',1,1,r.price,'pending'
FROM `hotel` h JOIN `hotel_room` r ON r.hotel_id=h.id AND r.room_name='山景双床房'
WHERE h.name='阳朔糖舍酒店' LIMIT 1;

-- 已支付订单自动形成日程；住宿按每晚生成一张卡片。
INSERT INTO `trip_schedule`
(`user_id`,`plan_id`,`schedule_date`,`start_time`,`end_time`,`title`,`schedule_type`,`reference_id`,`location`,`notes`,`travel_advice`,`status`)
SELECT o.user_id,o.plan_id,o.visit_date,'08:30:00','12:00:00',o.ticket_name,'ticket',o.id,s.name,
       CONCAT('已支付门票 · 数量 ',o.quantity),'建议提前到达并携带有效证件。','planned'
FROM `ticket_order` o JOIN `scenic_spot` s ON s.id=o.spot_id WHERE o.status='paid';

INSERT INTO `trip_schedule`
(`user_id`,`plan_id`,`schedule_date`,`start_time`,`end_time`,`title`,`schedule_type`,`reference_id`,`location`,`notes`,`travel_advice`,`status`)
SELECT o.user_id,o.plan_id,o.check_in,'19:30:00','23:00:00',CONCAT(o.hotel_name,' · ',o.room_name),'hotel',o.id,o.hotel_name,
       CONCAT('已支付住宿 · 第1晚 · 入住 ',o.check_in,'，离店 ',o.check_out),'建议14:00后办理入住并保留订单凭证。','planned'
FROM `hotel_order` o WHERE o.status IN ('paid','confirmed','completed');
INSERT IGNORE INTO `trip_schedule`
(`user_id`,`plan_id`,`schedule_date`,`start_time`,`end_time`,`title`,`schedule_type`,`reference_id`,`location`,`notes`,`travel_advice`,`status`)
SELECT o.user_id,o.plan_id,DATE_ADD(o.check_in,INTERVAL 1 DAY),'19:30:00','23:00:00',CONCAT(o.hotel_name,' · ',o.room_name),'hotel',o.id,o.hotel_name,
       CONCAT('已支付住宿 · 第2晚 · 入住 ',o.check_in,'，离店 ',o.check_out),'可按当天路线安排返店时间。','planned'
FROM `hotel_order` o WHERE o.status IN ('paid','confirmed','completed') AND o.nights>=2;

-- ============================================================================
-- 库存回补触发器与超时取消事件
-- ============================================================================
DELIMITER $$
CREATE TRIGGER `trg_ticket_order_cancel_restore`
AFTER UPDATE ON `ticket_order`
FOR EACH ROW
BEGIN
  IF OLD.status NOT IN ('cancelled','refunded') AND NEW.status IN ('cancelled','refunded') THEN
    UPDATE `ticket` SET `stock`=`stock`+OLD.quantity WHERE `id`=OLD.ticket_id;
  END IF;
END$$

CREATE TRIGGER `trg_hotel_order_cancel_restore`
AFTER UPDATE ON `hotel_order`
FOR EACH ROW
BEGIN
  IF OLD.status NOT IN ('cancelled','refunded') AND NEW.status IN ('cancelled','refunded') THEN
    UPDATE `hotel_room` SET `stock`=`stock`+OLD.quantity WHERE `id`=OLD.room_id;
  END IF;
END$$

CREATE EVENT `ev_cancel_expired_orders`
ON SCHEDULE EVERY 1 MINUTE
ON COMPLETION PRESERVE
ENABLE
DO
BEGIN
  UPDATE `ticket_order`
  SET `status`='cancelled',`update_time`=NOW()
  WHERE `status`='pending' AND `create_time`<DATE_SUB(NOW(),INTERVAL 15 MINUTE);

  UPDATE `hotel_order`
  SET `status`='cancelled',`update_time`=NOW()
  WHERE `status`='pending' AND `create_time`<DATE_SUB(NOW(),INTERVAL 15 MINUTE);
END$$
DELIMITER ;

-- MySQL 服务需开启事件调度器，通常由 root 执行：SET GLOBAL event_scheduler = ON;

-- ============================================================================
-- 初始化结果检查
-- ============================================================================
SELECT 'user' AS table_name, COUNT(*) AS row_count FROM `user`
UNION ALL SELECT 'map_place',COUNT(*) FROM `map_place`
UNION ALL SELECT 'scenic_spot',COUNT(*) FROM `scenic_spot`
UNION ALL SELECT 'hotel',COUNT(*) FROM `hotel`
UNION ALL SELECT 'hotel_room',COUNT(*) FROM `hotel_room`
UNION ALL SELECT 'ticket',COUNT(*) FROM `ticket`
UNION ALL SELECT 'travel_guide',COUNT(*) FROM `travel_guide`
UNION ALL SELECT 'comment',COUNT(*) FROM `comment`
UNION ALL SELECT 'route_plan',COUNT(*) FROM `route_plan`
UNION ALL SELECT 'ticket_order',COUNT(*) FROM `ticket_order`
UNION ALL SELECT 'hotel_order',COUNT(*) FROM `hotel_order`
UNION ALL SELECT 'trip_schedule',COUNT(*) FROM `trip_schedule`;

SELECT category,COUNT(*) AS resource_count FROM `map_place` GROUP BY category ORDER BY category;
SELECT COUNT(*) AS map_hotels_without_booking_resource
FROM `map_place` m LEFT JOIN `hotel` h ON h.id=m.source_id AND h.status=1
WHERE m.category='hotel' AND h.id IS NULL;
SELECT COUNT(*) AS map_scenics_without_ticket
FROM `map_place` m LEFT JOIN `ticket` t ON t.spot_id=m.source_id AND t.status=1
WHERE m.category IN ('scenic','town','cave','performance') AND t.id IS NULL;
