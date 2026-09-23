-- 桂林文化场馆补充数据（MySQL 8.0，可重复执行）
-- 坐标和地址用于课程项目地图展示；
-- 开放时间与活动安排以场馆当日公告为准。

SET NAMES utf8mb4;
USE guilin_tour;

-- 解决 icon 字段长度不足以及 Emoji 字符集问题
ALTER TABLE category
MODIFY COLUMN icon VARCHAR(20)
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

START TRANSACTION;

-- 1. 新增历史文化分类
INSERT INTO category (name, icon, sort)
SELECT '历史文化', '🏛', 2
WHERE NOT EXISTS (
    SELECT 1
    FROM category
    WHERE name = '历史文化'
);

-- 如果分类已经存在，则同步更新图标和排序
UPDATE category
SET icon = '🏛',
    sort = 2
WHERE name = '历史文化';


-- 2. 新增地图文化场馆
-- 使用 NOT EXISTS 判断，不依赖唯一索引，可重复执行
INSERT INTO map_place
    (name, category, latitude, longitude, address, description, cover)
SELECT
    v.name,
    v.category,
    v.latitude,
    v.longitude,
    v.address,
    v.description,
    v.cover
FROM (
    SELECT
        '桂林博物馆' AS name,
        'culture' AS category,
        25.248169 AS latitude,
        110.160650 AS longitude,
        '桂林市临桂区平桂西路' AS address,
        '国家一级博物馆，以桂林历史、民俗、明代梅瓶和书画等专题展览展示地方文化。' AS description,
        'https://govt.chinadaily.com.cn/images/202102/25/60375ab8498e7a0257382e56.jpeg' AS cover

    UNION ALL

    SELECT
        '桂林美术馆',
        'culture',
        25.279298,
        110.291756,
        '桂林市秀峰区解放西路15号',
        '桂林城市文化场馆，收藏并展示绘画、雕塑、民间艺术等作品，展览信息以场馆公告为准。',
        'https://ak-d.tripcdn.com/images/0100j12000a86k69i53B2_W_960_0_R5_Q60.webp?proc=source%2Ftrip'

    UNION ALL

    SELECT
        '桂林大剧院',
        'culture',
        25.246400,
        110.161100,
        '桂林市临桂区凤凰路88号',
        '桂林大型综合表演艺术中心，设有主剧场、小剧场及排练空间。',
        'https://commons.wikimedia.org/wiki/Special:Redirect/file/%E6%A1%82%E6%9E%97%E5%A4%A7%E5%89%A7%E9%99%A2.jpg?width=1200'

    UNION ALL

    SELECT
        '桂海碑林博物馆',
        'culture',
        25.273863,
        110.300784,
        '桂林市七星区龙隐路1号',
        '以龙隐岩、龙隐洞摩崖石刻和桂林历代碑刻为核心的专题博物馆。',
        'https://commons.wikimedia.org/wiki/Special:Redirect/file/%E6%A1%82%E6%B5%B7%E7%A2%91%E6%9E%97%E5%8D%9A%E7%89%A9%E9%A6%86.jpg?width=1200'
) AS v
WHERE NOT EXISTS (
    SELECT 1
    FROM map_place m
    WHERE m.name = v.name
);

-- 修正已经执行过旧版脚本的记录；旧版临时复用了无关景点图片。
UPDATE map_place
SET cover = CASE name
    WHEN '桂林博物馆' THEN 'https://govt.chinadaily.com.cn/images/202102/25/60375ab8498e7a0257382e56.jpeg'
    WHEN '桂林美术馆' THEN 'https://ak-d.tripcdn.com/images/0100j12000a86k69i53B2_W_960_0_R5_Q60.webp?proc=source%2Ftrip'
    WHEN '桂林大剧院' THEN 'https://commons.wikimedia.org/wiki/Special:Redirect/file/%E6%A1%82%E6%9E%97%E5%A4%A7%E5%89%A7%E9%99%A2.jpg?width=1200'
    WHEN '桂海碑林博物馆' THEN 'https://commons.wikimedia.org/wiki/Special:Redirect/file/%E6%A1%82%E6%B5%B7%E7%A2%91%E6%9E%97%E5%8D%9A%E7%89%A9%E9%A6%86.jpg?width=1200'
    ELSE cover
END
WHERE name IN ('桂林博物馆', '桂林美术馆', '桂林大剧院', '桂海碑林博物馆');


-- 3. 将文化场馆同步到景点表
INSERT INTO scenic_spot
    (
        name,
        category_id,
        province,
        city,
        address,
        longitude,
        latitude,
        price,
        cover,
        description,
        open_time,
        level,
        status,
        view_count
    )
SELECT
    m.name,
    c.id,
    '广西壮族自治区',
    '桂林市',
    m.address,
    m.longitude,
    m.latitude,
    0,
    m.cover,
    m.description,
    '开放时间以场馆当日公告为准',
    NULL,
    1,
    800
FROM map_place m
JOIN category c
    ON c.name = '历史文化'
LEFT JOIN scenic_spot s
    ON s.name = m.name
WHERE m.category = 'culture'
  AND s.id IS NULL;

-- 景点列表使用 scenic_spot.cover，保持与规划地图的 map_place.cover 一致。
UPDATE scenic_spot s
JOIN map_place m ON m.name = s.name
SET s.cover = m.cover
WHERE m.category = 'culture'
  AND m.name IN ('桂林博物馆', '桂林美术馆', '桂林大剧院', '桂海碑林博物馆');


-- 4. 将景点主键回写到地图地点表
UPDATE map_place m
JOIN scenic_spot s
    ON s.name = m.name
JOIN category c
    ON c.id = s.category_id
   AND c.name = '历史文化'
SET m.source_id = s.id
WHERE m.category = 'culture';


-- 5. 为文化场馆创建免费预约票
INSERT INTO ticket
    (
        spot_id,
        name,
        type,
        price,
        original_price,
        stock,
        description,
        valid_days,
        status
    )
SELECT
    s.id,
    CONCAT(s.name, '-免费预约'),
    '免费预约',
    0,
    0,
    1000,
    CONCAT(
        '适用于',
        s.name,
        '。是否需要预约及开放时间以场馆当日公告为准。'
    ),
    30,
    1
FROM scenic_spot s
JOIN map_place m
    ON m.source_id = s.id
   AND m.category = 'culture'
LEFT JOIN ticket t
    ON t.spot_id = s.id
   AND t.name = CONCAT(s.name, '-免费预约')
WHERE t.id IS NULL;

COMMIT;


-- 6. 检查导入结果
SELECT id, name, icon, sort
FROM category
WHERE name = '历史文化';

SELECT id, name, category, source_id
FROM map_place
WHERE category = 'culture';

SELECT id, name, category_id, price, status
FROM scenic_spot
WHERE name IN (
    '桂林博物馆',
    '桂林美术馆',
    '桂林大剧院',
    '桂海碑林博物馆'
);

SELECT t.id, t.spot_id, t.name, t.type, t.price, t.stock, t.status
FROM ticket t
JOIN scenic_spot s ON s.id = t.spot_id
WHERE s.name IN (
    '桂林博物馆',
    '桂林美术馆',
    '桂林大剧院',
    '桂海碑林博物馆'
);
