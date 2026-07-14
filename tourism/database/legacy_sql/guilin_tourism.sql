-- ============================================================
-- 桂林旅游资源业务规划系统 - 数据库脚本
-- MySQL 8.0  数据库名: guilin_tourism
-- ============================================================
CREATE DATABASE IF NOT EXISTS guilin_tourism DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE guilin_tourism;

-- ----------------------------
-- 用户表
-- ----------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`    VARCHAR(50)  NOT NULL COMMENT '用户名',
  `password`    VARCHAR(255) NOT NULL COMMENT '密码(BCrypt)',
  `email`       VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  `phone`       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  `avatar`      VARCHAR(500) DEFAULT NULL COMMENT '头像URL',
  `nickname`    VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
  `gender`      TINYINT      DEFAULT 0 COMMENT '性别:0未知1男2女',
  `status`      TINYINT      DEFAULT 1 COMMENT '状态:1正常0禁用',
  `role`        VARCHAR(20)  DEFAULT 'user' COMMENT '角色:user/admin',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ----------------------------
-- 景点分类表
-- ----------------------------
DROP TABLE IF EXISTS `category`;
CREATE TABLE `category` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT,
  `name`        VARCHAR(50) NOT NULL COMMENT '分类名称',
  `icon`        VARCHAR(200) DEFAULT NULL COMMENT '图标',
  `sort`        INT         DEFAULT 0 COMMENT '排序',
  `create_time` DATETIME    DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='景点分类';

-- ----------------------------
-- 景点表
-- ----------------------------
DROP TABLE IF EXISTS `scenic_spot`;
CREATE TABLE `scenic_spot` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `name`         VARCHAR(100) NOT NULL COMMENT '景点名称',
  `category_id`  BIGINT       DEFAULT NULL COMMENT '分类ID',
  `province`     VARCHAR(50)  DEFAULT NULL COMMENT '省份',
  `city`         VARCHAR(50)  DEFAULT NULL COMMENT '城市',
  `address`      VARCHAR(200) DEFAULT NULL COMMENT '详细地址',
  `longitude`    DECIMAL(10,6) DEFAULT NULL COMMENT '经度',
  `latitude`     DECIMAL(10,6) DEFAULT NULL COMMENT '纬度',
  `price`        DECIMAL(10,2) DEFAULT 0 COMMENT '门票价格',
  `cover`        VARCHAR(500) DEFAULT NULL COMMENT '封面图',
  `description`  TEXT         DEFAULT NULL COMMENT '描述',
  `open_time`    VARCHAR(100) DEFAULT NULL COMMENT '开放时间',
  `level`        VARCHAR(20)  DEFAULT NULL COMMENT '景区等级',
  `status`       TINYINT      DEFAULT 1 COMMENT '状态',
  `view_count`   INT          DEFAULT 0 COMMENT '浏览量',
  `create_time`  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `update_time`  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='景点表';

-- ----------------------------
-- 轮播图表
-- ----------------------------
DROP TABLE IF EXISTS `banner`;
CREATE TABLE `banner` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT,
  `title`       VARCHAR(100) DEFAULT NULL,
  `image_url`   VARCHAR(500) NOT NULL COMMENT '图片URL',
  `link_url`    VARCHAR(500) DEFAULT NULL COMMENT '跳转链接',
  `sort`        INT          DEFAULT 0,
  `status`      TINYINT      DEFAULT 1,
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='轮播图';

-- ----------------------------
-- 攻略表
-- ----------------------------
DROP TABLE IF EXISTS `travel_guide`;
CREATE TABLE `travel_guide` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT       NOT NULL COMMENT '作者ID',
  `title`       VARCHAR(200) NOT NULL COMMENT '标题',
  `cover`       VARCHAR(500) DEFAULT NULL COMMENT '封面',
  `content`     LONGTEXT     DEFAULT NULL COMMENT '内容(Markdown)',
  `view_count`  INT          DEFAULT 0 COMMENT '浏览量',
  `status`      TINYINT      DEFAULT 1 COMMENT '1正常0下架',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='旅游攻略';

-- ----------------------------
-- 评论表
-- ----------------------------
DROP TABLE IF EXISTS `comment`;
CREATE TABLE `comment` (
  `id`           BIGINT NOT NULL AUTO_INCREMENT,
  `user_id`      BIGINT NOT NULL,
  `target_id`    BIGINT NOT NULL COMMENT '评论目标ID',
  `target_type`  VARCHAR(20) NOT NULL COMMENT 'spot/guide/hotel',
  `content`      TEXT NOT NULL,
  `rating`       TINYINT DEFAULT 5 COMMENT '评分1-5',
  `status`       TINYINT DEFAULT 1,
  `create_time`  DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论';

-- ----------------------------
-- 收藏表
-- ----------------------------
DROP TABLE IF EXISTS `favorite`;
CREATE TABLE `favorite` (
  `id`           BIGINT NOT NULL AUTO_INCREMENT,
  `user_id`      BIGINT NOT NULL,
  `target_id`    BIGINT NOT NULL,
  `target_type`  VARCHAR(20) NOT NULL COMMENT 'spot/guide/hotel',
  `create_time`  DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_target` (`user_id`,`target_id`,`target_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏';

-- ----------------------------
-- 住宿表
-- ----------------------------
DROP TABLE IF EXISTS `hotel`;
CREATE TABLE `hotel` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `name`         VARCHAR(100) NOT NULL COMMENT '酒店名称',
  `type`         VARCHAR(30)  DEFAULT NULL COMMENT '类型:酒店/民宿/客栈',
  `province`     VARCHAR(50)  DEFAULT NULL,
  `city`         VARCHAR(50)  DEFAULT NULL,
  `address`      VARCHAR(200) DEFAULT NULL,
  `longitude`    DECIMAL(10,6) DEFAULT NULL,
  `latitude`     DECIMAL(10,6) DEFAULT NULL,
  `cover`        VARCHAR(500) DEFAULT NULL,
  `price_min`    DECIMAL(10,2) DEFAULT NULL COMMENT '最低价',
  `price_max`    DECIMAL(10,2) DEFAULT NULL COMMENT '最高价',
  `rating`       DECIMAL(3,1)  DEFAULT 5.0,
  `room_count`   INT           DEFAULT NULL,
  `description`  TEXT          DEFAULT NULL,
  `facilities`   VARCHAR(500)  DEFAULT NULL COMMENT '设施(逗号分隔)',
  `status`       TINYINT       DEFAULT 1,
  `create_time`  DATETIME      DEFAULT CURRENT_TIMESTAMP,
  `update_time`  DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='住宿';

-- ----------------------------
-- 门票表
-- ----------------------------
DROP TABLE IF EXISTS `ticket`;
CREATE TABLE `ticket` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `spot_id`      BIGINT       NOT NULL COMMENT '景点ID',
  `name`         VARCHAR(100) NOT NULL COMMENT '票种名称',
  `type`         VARCHAR(30)  DEFAULT NULL COMMENT '成人票/儿童票/老人票/学生票',
  `price`        DECIMAL(10,2) NOT NULL,
  `original_price` DECIMAL(10,2) DEFAULT NULL COMMENT '原价',
  `stock`        INT          DEFAULT 0 COMMENT '库存',
  `description`  TEXT         DEFAULT NULL COMMENT '使用说明',
  `valid_days`   INT          DEFAULT 30 COMMENT '有效天数',
  `status`       TINYINT      DEFAULT 1,
  `create_time`  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门票';

-- ----------------------------
-- 订单表
-- ----------------------------
DROP TABLE IF EXISTS `ticket_order`;
CREATE TABLE `ticket_order` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT,
  `order_no`       VARCHAR(50)  NOT NULL COMMENT '订单号',
  `user_id`        BIGINT       NOT NULL,
  `ticket_id`      BIGINT       NOT NULL,
  `spot_id`        BIGINT       NOT NULL,
  `ticket_name`    VARCHAR(100) DEFAULT NULL,
  `quantity`       INT          DEFAULT 1,
  `unit_price`     DECIMAL(10,2) NOT NULL,
  `total_amount`   DECIMAL(10,2) NOT NULL,
  `status`         VARCHAR(20)  DEFAULT 'pending' COMMENT 'pending/paid/cancelled/refunded',
  `payment_method` VARCHAR(30)  DEFAULT NULL,
  `contact_name`   VARCHAR(50)  DEFAULT NULL,
  `contact_phone`  VARCHAR(20)  DEFAULT NULL,
  `visit_date`     DATE         DEFAULT NULL,
  `pay_time`       DATETIME     DEFAULT NULL,
  `create_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `update_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门票订单';

-- ----------------------------
-- 路线规划表 (天地图+AI)
-- ----------------------------
DROP TABLE IF EXISTS `route_plan`;
CREATE TABLE `route_plan` (
  `id`           BIGINT    NOT NULL AUTO_INCREMENT,
  `user_id`      BIGINT    NOT NULL,
  `title`        VARCHAR(200) NOT NULL COMMENT '路线标题',
  `description`  TEXT      DEFAULT NULL COMMENT 'AI生成说明',
  `waypoints`    JSON      DEFAULT NULL COMMENT '途经点JSON',
  `total_distance` DECIMAL(10,2) DEFAULT NULL COMMENT '总距离km',
  `total_days`   INT       DEFAULT NULL COMMENT '天数',
  `ai_generated` TINYINT   DEFAULT 0 COMMENT '是否AI生成',
  `create_time`  DATETIME  DEFAULT CURRENT_TIMESTAMP,
  `update_time`  DATETIME  DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='路线规划';

-- ----------------------------
-- AI 对话记录表
-- ----------------------------
DROP TABLE IF EXISTS `ai_chat`;
CREATE TABLE `ai_chat` (
  `id`          BIGINT NOT NULL AUTO_INCREMENT,
  `session_id`  VARCHAR(100) NOT NULL COMMENT '会话ID',
  `user_id`     BIGINT DEFAULT NULL,
  `role`        VARCHAR(20) NOT NULL COMMENT 'user/assistant',
  `content`     TEXT NOT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_session` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI对话记录';

-- ============================================================
-- 初始化数据
-- ============================================================

-- 管理员账号 (密码: admin123, BCrypt)
INSERT INTO `user` (`username`,`password`,`email`,`nickname`,`role`,`avatar`) VALUES
('admin','$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH','admin@guilin.com','系统管理员','admin','https://api.dicebear.com/7.x/avataaars/svg?seed=admin'),
('zhangsan','$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH','zhangsan@qq.com','张三','user','https://api.dicebear.com/7.x/avataaars/svg?seed=zhangsan'),
('lisi','$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH','lisi@qq.com','李四','user','https://api.dicebear.com/7.x/avataaars/svg?seed=lisi'),
('wangwu','$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH','wangwu@qq.com','王五','user','https://api.dicebear.com/7.x/avataaars/svg?seed=wangwu');

-- 分类
INSERT INTO `category` (`name`,`icon`,`sort`) VALUES
('自然风光','🏞️',1),
('历史文化','🏛️',2),
('主题公园','🎡',3),
('城市地标','🏙️',4),
('乡村民俗','🌾',5);

-- 景点 (桂林主题)
INSERT INTO `scenic_spot` (`name`,`category_id`,`province`,`city`,`address`,`longitude`,`latitude`,`price`,`description`,`open_time`,`level`,`view_count`) VALUES
('象鼻山',1,'广西壮族自治区','桂林市','桂林市城南滨江路1号',110.290527,25.038611,75.00,'象鼻山是桂林城徽，因山形酷似一头驻足漓江边饮水的大象而得名，是桂林山水的代表与象征。','07:00-18:30','AAAA',8920),
('漓江风景区',1,'广西壮族自治区','桂林市','桂林市秀峰区滨江路',110.299050,25.273611,240.00,'漓江发源于桂林东北兴安县猫儿山，以"山青、水秀、洞奇、石美"四绝著称，有"百里漓江、百里画廊"之称。','全天',  'AAAAA',15630),
('阳朔西街',4,'广西壮族自治区','桂林市','阳朔县阳朔镇西街',110.497360,24.778056,0.00,'阳朔西街是阳朔最繁华的商业街，全长约800米，因外国游客聚集而被称为"洋人街"。','全天','AAA',6240),
('龙脊梯田',5,'广西壮族自治区','桂林市','龙胜各族自治县龙脊镇',110.012500,25.741944,100.00,'龙脊梯田始建于元朝，距今已有650多年历史，梯田从山脚盘绕到山顶，层层叠叠，高低错落，气势磅礴。','07:30-18:00','AAAA',9870),
('桂林叠彩山',1,'广西壮族自治区','桂林市','桂林市叠彩区叠彩路',110.296667,25.298333,35.00,'叠彩山因山石层层横断，宛如彩缎相叠，故得名叠彩山，是俯瞰桂林城景的绝佳之处。','08:00-17:30','AAA',4520),
('银子岩溶洞',1,'广西壮族自治区','桂林市','荔浦市马岭镇银子村',110.345278,24.497222,120.00,'银子岩溶洞是目前国内洞体规模最大的溶洞之一，洞内钟乳石晶莹剔透、如银似玉，被誉为"地下银河"。','08:00-17:30','AAAA',7350),
('桂林七星公园',3,'广西壮族自治区','桂林市','桂林市七星区七星路1号',110.326944,25.280833,65.00,'七星公园因七星山七峰酷似北斗七星而得名，园内有驼峰山、月牙山、普陀山等，岩洞、岩壁留有历代摩崖石刻2000余件。','06:00-21:00','AAAA',5890),
('两江四湖',1,'广西壮族自治区','桂林市','桂林市叠彩区环城北二路',110.290000,25.285000,150.00,'两江四湖是桂林城内以漓江、桃花江及木龙湖、桂湖、榕湖、杉湖四个湖泊为主体的环城水系，夜间灯光景色尤为壮观。','08:00-22:00','AAAA',8140),
('冠岩溶洞',1,'广西壮族自治区','桂林市','桂林市雁山区草坪乡冠岩村',110.366667,25.023889,90.00,'冠岩溶洞是漓江精华段唯一对外开放的地下河溶洞，全洞长约12公里，游览路段约2.4公里。','08:30-17:00','AAA',3260),
('桂林独秀峰',1,'广西壮族自治区','桂林市','桂林市秀峰区王城景区内',110.290833,25.278333,130.00,'独秀峰孤峰突起，陡峭峻拔，素有"南天一柱"之称，登顶可俯瞰桂林全城风光。','08:00-18:00','AAAA',6780);

-- 轮播图
INSERT INTO `banner` (`title`,`image_url`,`link_url`,`sort`) VALUES
('发现桂林之美','https://picsum.photos/seed/guilin1/1200/400','/scenic',1),
('漓江精华游','https://picsum.photos/seed/lijiang/1200/400','/scenic/2',2),
('龙脊梯田秋色','https://picsum.photos/seed/longji/1200/400','/scenic/4',3);

-- 住宿
INSERT INTO `hotel` (`name`,`type`,`province`,`city`,`address`,`longitude`,`latitude`,`price_min`,`price_max`,`rating`,`room_count`,`description`,`facilities`) VALUES
('桂林漓江大瀑布饭店','酒店','广西壮族自治区','桂林市','桂林市象山区滨江路1号',110.288611,25.041389,680,2800,4.9,388,'坐落漓江之畔，正对象鼻山，是桂林标志性五星级酒店，客房均可欣赏漓江美景。','WiFi,停车场,游泳池,健身中心,餐厅,SPA'),
('阳朔糖舍酒店','精品酒店','广西壮族自治区','桂林市','阳朔县阳朔镇糖厂路2号',110.491667,24.775556,880,3600,4.9,117,'由上世纪60年代的老糖厂改造而成，保留工业遗址之美，融入漓江山水之中，是阳朔最具代表性的设计酒店。','WiFi,停车场,游泳池,餐厅,亲子设施'),
('桂林山水情大酒店','酒店','广西壮族自治区','桂林市','桂林市七星区解放东路16号',110.318056,25.278889,380,1280,4.7,260,'位于桂林市中心七星公园旁，交通便利，设施完善，性价比高。','WiFi,停车场,餐厅,会议室'),
('漓江渔村客栈','民宿','广西壮族自治区','桂林市','阳朔县兴坪镇画山村',110.418056,24.865278,280,680,4.8,18,'藏于漓江精华段画山脚下的特色民宿，主人是世代渔民，可安排竹筏漂流和垂钓体验，独享漓江日出。','WiFi,餐厅,竹筏体验'),
('龙脊梯田景区民宿','民宿','广西壮族自治区','桂林市','龙胜各族自治县龙脊镇平安村',110.023611,25.749722,220,480,4.6,12,'坐落梯田之间的壮族特色民宿，晨雾中的梯田景色绝美，可体验壮族传统饮食文化。','WiFi,餐厅,观景台'),
('桂林榕湖饭店','酒店','广西壮族自治区','桂林市','桂林市秀峰区滨湖路17号',110.285278,25.268056,480,1600,4.7,150,'始建于1950年代，是桂林历史最悠久的国宾级酒店，毗邻榕湖，园林式环境幽雅宁静。','WiFi,停车场,游泳池,餐厅,花园');

-- 门票
INSERT INTO `ticket` (`spot_id`,`name`,`type`,`price`,`original_price`,`stock`,`description`,`valid_days`) VALUES
(1,'象鼻山-成人票','成人票',75,90,1000,'凭票进入象鼻山景区，含水月洞游览',30),
(1,'象鼻山-儿童票','儿童票',40,50,500,'1.2米以下儿童免费，1.2-1.4米享儿童价',30),
(2,'漓江精华游-竹筏票','成人票',240,280,500,'桂林至阳朔段竹筏漂流，全程约4.5小时',7),
(2,'漓江游览船票','成人票',210,250,800,'大型游览船，桂林至阳朔，含导游讲解',7),
(4,'龙脊梯田-成人票','成人票',100,120,800,'含景区内观光车，可游览平安壮寨和金坑红瑶寨',30),
(4,'龙脊梯田-学生票','学生票',50,80,300,'凭学生证购买，景区内观光车费用自理',30),
(6,'银子岩溶洞-成人票','成人票',120,140,600,'含导游讲解服务，游览时间约90分钟',30),
(7,'七星公园-成人票','成人票',65,75,1200,'含普陀山、骆驼山、月牙山游览',30),
(8,'两江四湖-夜游票','成人票',150,180,400,'晚间游览，含漓江+桃花江+四湖，全程约2小时',3);

-- 攻略
INSERT INTO `travel_guide` (`user_id`,`title`,`cover`,`content`,`view_count`) VALUES
(2,'桂林漓江三日精华游完全攻略','https://picsum.photos/seed/guide1/600/400',
'# 桂林漓江三日精华游

## 第一天：桂林市区
- **上午**：象鼻山公园，感受桂林城徽之美，水月洞倒影如明镜
- **中午**：品尝正宗桂林米粉（推荐香草美食城）
- **下午**：叠彩山登高，俯瞰桂林全城，四峰并排气势雄浑
- **晚上**：两江四湖夜游，灯光璀璨，宛如仙境

## 第二天：漓江漂流
- **早上**：竹寮码头乘坐竹筏，全程约45公里
- **途中**：画山、黄布倒影、兴坪古镇（20元人民币背面风景地）
- **下午**：抵达阳朔，漫步西街，体验中西融合风情
- **晚上**：阳朔遇龙河夜景，品尝啤酒鱼

## 第三天：龙脊梯田
- **早上**：包车前往龙胜（约2小时）
- **上午**：平安壮寨，晨雾中的梯田如诗如画
- **中午**：品尝竹筒饭、腊肉等壮族特色美食
- **下午**：金坑红瑶寨，遇见梯田金秋盛景

## 实用Tips
- 最佳游览季节：4-5月（春绿）、9-10月（金秋）
- 桂林到阳朔建议乘坐漓江游船或竹筏，不走高速
- 漓江漂流全程约4-5小时，注意防晒防雨',
3280),
(3,'阳朔骑行攻略 - 遇龙河一日游','https://picsum.photos/seed/guide2/600/400',
'# 阳朔遇龙河骑行一日游

遇龙河被誉为"小漓江"，河道蜿蜒，田园风光无限，骑行是最惬意的游览方式。

## 路线规划
**西街出发 → 遇龙桥 → 旧县村 → 遇龙堡 → 骥马村 → 返回西街**
总距离约25公里，用时约4-6小时

## 必打卡景点
1. **遇龙桥**：建于明代的石拱桥，桥边可下水嬉戏
2. **旧县村**：千年古村，保存完好的明清建筑群
3. **遇龙堡**：视野开阔，是拍摄遇龙河全景的绝佳位置
4. **富里桥**：单孔大石拱桥，桥洞框景如画

## 租车建议
- 西街有大量单车、电动车出租，押金+日租约50-80元
- 建议早出发，避开正午烈日',
2150),
(4,'龙脊梯田2天1夜深度游','https://picsum.photos/seed/guide3/600/400',
'# 龙脊梯田 - 2天1夜深度体验

## 行程安排
### 第一天
- 12:00 桂林出发，包车/拼车约2小时
- 14:00 抵达景区，入住平安村民宿
- 15:00 徒步平安壮寨梯田观景台（一号、二号、三号台)
- 18:00 夕阳西下，梯田在金光中闪耀，绝美
- 19:00 品尝壮族长桌宴（需提前预订）

### 第二天  
- 05:30 起床，观梯田日出+晨雾（必须体验！）
- 08:00 早餐后前往金坑红瑶寨
- 10:00 参观红瑶博物馆，体验长发梳理表演
- 12:00 返回桂林

## 住宿推荐
龙脊梯田景区内民宿：金坑大寨的"天空之境"民宿，观景台正对梯田，日出视角极佳，均价约220-350元/晚',
4570);

-- 收藏
INSERT INTO `favorite` (`user_id`,`target_id`,`target_type`) VALUES
(2,2,'spot'),(2,1,'spot'),(2,4,'spot'),
(3,1,'spot'),(3,2,'guide'),
(4,4,'spot'),(4,3,'guide');

-- 评论
INSERT INTO `comment` (`user_id`,`target_id`,`target_type`,`content`,`rating`) VALUES
(2,1,'spot','象鼻山真的很美，清晨去人少，漓江边上拍照特别出片！',5),
(3,2,'spot','漓江漂流是此生最美的体验，竹筏在山水间穿行，仿佛置身于画卷之中。',5),
(4,4,'spot','龙脊梯田秋天去的，金黄色的梯田太震撼了，建议住一晚看日出。',5),
(2,1,'guide','攻略写得很详细，按照路线玩下来体验非常好，特别是两江四湖夜游，推荐！',5),
(3,2,'guide','骑行遇龙河太棒了，一路风景如画，比漓江更安静惬意。',4);

-- 订单示例
INSERT INTO `ticket_order` (`order_no`,`user_id`,`ticket_id`,`spot_id`,`ticket_name`,`quantity`,`unit_price`,`total_amount`,`status`,`contact_name`,`contact_phone`,`visit_date`) VALUES
('GL20260101001',2,1,1,'象鼻山-成人票',2,75.00,150.00,'paid','张三','13800138001','2026-01-05'),
('GL20260102001',3,3,2,'漓江精华游-竹筏票',1,240.00,240.00,'paid','李四','13800138002','2026-01-10'),
('GL20260103001',4,5,4,'龙脊梯田-成人票',3,100.00,300.00,'paid','王五','13800138003','2026-01-15');
