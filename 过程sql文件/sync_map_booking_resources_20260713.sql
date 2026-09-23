USE guilin_tour;

-- 将地图中的真实景点补充到景点库，确保详情与订票入口都有可用实体。
INSERT INTO scenic_spot
  (name, category_id, province, city, address, longitude, latitude, price,
   cover, description, open_time, level, status, view_count)
SELECT
  m.name,
  1,
  '广西壮族自治区',
  CASE
    WHEN m.name LIKE '%阳朔%' OR m.name IN ('遇龙河景区', '兴坪古镇', '十里画廊', '月亮山', '相公山', '世外桃源景区') THEN '阳朔县'
    WHEN m.name LIKE '%资源%' OR m.name LIKE '%八角寨%' THEN '资源县'
    WHEN m.name LIKE '%兴安%' OR m.name LIKE '%灵渠%' OR m.name LIKE '%猫儿山%' THEN '兴安县'
    ELSE '桂林市'
  END,
  COALESCE(NULLIF(m.address, ''), CONCAT('桂林市', m.name)),
  m.longitude,
  m.latitude,
  CASE
    WHEN m.name LIKE '%漓江%' THEN 210
    WHEN m.name LIKE '%芦笛岩%' THEN 90
    WHEN m.name LIKE '%银子岩%' THEN 65
    WHEN m.name LIKE '%千古情%' THEN 260
    WHEN m.name LIKE '%王城%' OR m.name LIKE '%独秀峰%' THEN 100
    WHEN m.name LIKE '%两江四湖%' THEN 150
    WHEN m.name LIKE '%遇龙河%' THEN 160
    WHEN m.name LIKE '%八角寨%' THEN 100
    WHEN m.name LIKE '%猫儿山%' THEN 160
    WHEN m.name LIKE '%冠岩%' THEN 80
    WHEN m.name LIKE '%古东瀑布%' THEN 75
    WHEN m.name LIKE '%尧山%' THEN 45
    WHEN m.name LIKE '%叠彩山%' THEN 25
    WHEN m.name LIKE '%伏波山%' THEN 22
    ELSE 0
  END,
  m.cover,
  COALESCE(NULLIF(m.description, ''), CONCAT(m.name, '是桂林具有代表性的旅游地点，具体开放信息以景区当日公告为准。')),
  '08:00-18:00（以景区公告为准）',
  NULL,
  1,
  1200 + MOD(m.id * 37, 1200)
FROM map_place m
LEFT JOIN scenic_spot s ON s.name = m.name
WHERE m.category IN ('scenic', 'town', 'cave', 'performance')
  AND s.id IS NULL;

UPDATE map_place m
JOIN scenic_spot s ON s.name = m.name
SET m.source_id = s.id
WHERE m.category IN ('scenic', 'town', 'cave', 'performance');

-- 每一个可订景点至少提供一个有效票种；免费景点使用 0 元预约票。
INSERT INTO ticket
  (spot_id, name, type, price, original_price, stock, description, valid_days, status)
SELECT DISTINCT
  s.id,
  CONCAT(s.name, IF(COALESCE(s.price, 0) = 0, '-免费预约票', '-成人票')),
  IF(COALESCE(s.price, 0) = 0, '免费预约', '成人票'),
  COALESCE(s.price, 0),
  COALESCE(s.price, 0),
  1000,
  CONCAT('适用于', s.name, '。请按预约日期入园，开放时间及现场规则以景区公告为准。'),
  30,
  1
FROM map_place m
JOIN scenic_spot s ON s.id = m.source_id
LEFT JOIN ticket t ON t.spot_id = s.id AND t.status = 1
WHERE m.category IN ('scenic', 'town', 'cave', 'performance')
  AND t.id IS NULL;

-- 补齐地图酒店实体，沿用地图中的名称、坐标、地址与图片。
INSERT INTO hotel
  (merchant_id, name, type, province, city, address, longitude, latitude, cover,
   price_min, price_max, rating, room_count, description, facilities, status)
SELECT
  NULL,
  m.name,
  CASE
    WHEN m.name LIKE '%民宿%' THEN '民宿'
    WHEN m.name LIKE '%客栈%' OR m.name LIKE '%小栈%' OR m.name LIKE '%小筑%' OR m.name LIKE '%小院%' THEN '客栈'
    WHEN m.name LIKE '%旅舍%' OR m.name LIKE '%公寓%' THEN '旅舍'
    ELSE '酒店'
  END,
  '广西壮族自治区',
  CASE WHEN m.longitude > 110.38 OR m.name LIKE '%阳朔%' OR m.name LIKE '%西街%' OR m.name LIKE '%遇龙河%' THEN '阳朔县' ELSE '桂林市' END,
  COALESCE(NULLIF(m.address, ''), CONCAT('桂林市', m.name)),
  m.longitude,
  m.latitude,
  m.cover,
  129 + MOD(m.id, 6) * 40,
  529 + MOD(m.id, 6) * 60,
  4.3 + MOD(m.id, 6) * 0.1,
  30,
  COALESCE(NULLIF(m.description, ''), CONCAT(m.name, '提供桂林旅行住宿服务，预订前可查看房型、价格和实时库存。')),
  '免费WiFi,行李寄存,24小时前台,空调,独立卫浴',
  1
FROM map_place m
LEFT JOIN hotel h ON h.name = m.name
WHERE m.category = 'hotel' AND h.id IS NULL;

UPDATE map_place m
JOIN hotel h ON h.name = m.name
SET m.source_id = h.id
WHERE m.category = 'hotel';

-- New hotel resources receive their own merchant login instead of being assigned to testshop.
INSERT INTO user (username, password, nickname, avatar, gender, status, role, create_time, update_time)
SELECT CONCAT('hotel_shop_', h.id), seed.password, CONCAT(h.name, '运营账号'),
       CONCAT('https://api.dicebear.com/7.x/initials/svg?seed=hotel-', h.id),
       0, 1, 'merchant', NOW(), NOW()
FROM hotel h
JOIN map_place m ON m.source_id = h.id AND m.category = 'hotel'
JOIN user seed ON seed.username = 'testshop'
WHERE h.merchant_id IS NULL
  AND NOT EXISTS (SELECT 1 FROM user u WHERE u.username = CONCAT('hotel_shop_', h.id));

UPDATE hotel h
JOIN user u ON u.username = CONCAT('hotel_shop_', h.id)
SET h.merchant_id = u.id
WHERE h.merchant_id IS NULL;

-- 为新补充的酒店生成可维护的基础房型、价格和库存。
INSERT INTO hotel_room
  (hotel_id, merchant_id, room_name, bed_type, price, stock, breakfast, status, cover)
SELECT
  h.id, h.merchant_id, '舒适大床房', '1张1.8米大床',
  h.price_min, 12, 0, 1, h.cover
FROM map_place m
JOIN hotel h ON h.id = m.source_id
WHERE m.category = 'hotel'
  AND NOT EXISTS (SELECT 1 FROM hotel_room r WHERE r.hotel_id = h.id);

INSERT INTO hotel_room
  (hotel_id, merchant_id, room_name, bed_type, price, stock, breakfast, status, cover)
SELECT
  h.id, h.merchant_id, '山景双床房', '2张1.2米单人床',
  LEAST(COALESCE(h.price_max, h.price_min + 180), h.price_min + 180), 8, 1, 1, h.cover
FROM map_place m
JOIN hotel h ON h.id = m.source_id
WHERE m.category = 'hotel'
  AND NOT EXISTS (
    SELECT 1 FROM hotel_room r
    WHERE r.hotel_id = h.id AND r.room_name = '山景双床房'
  );

-- 规范化地图资源的中文展示字段；重复执行不会改变业务主键和库存。
UPDATE scenic_spot s
JOIN map_place m ON m.source_id = s.id
SET s.province = '广西壮族自治区',
    s.city = CASE
      WHEN m.name LIKE '%阳朔%' OR m.name IN ('遇龙河景区', '兴坪古镇', '十里画廊', '月亮山', '相公山', '世外桃源景区') THEN '阳朔县'
      WHEN m.name LIKE '%资源%' OR m.name LIKE '%八角寨%' THEN '资源县'
      WHEN m.name LIKE '%兴安%' OR m.name LIKE '%灵渠%' OR m.name LIKE '%猫儿山%' THEN '兴安县'
      ELSE '桂林市'
    END,
    s.open_time = '08:00-18:00（以景区公告为准）'
WHERE m.category IN ('scenic', 'town', 'cave', 'performance');

UPDATE ticket t
JOIN scenic_spot s ON s.id = t.spot_id
JOIN map_place m ON m.source_id = s.id
SET t.name = CONCAT(s.name, IF(COALESCE(s.price, 0) = 0, '-免费预约票', '-成人票')),
    t.type = IF(COALESCE(s.price, 0) = 0, '免费预约', '成人票'),
    t.description = CONCAT('适用于', s.name, '。请按预约日期入园，开放时间及现场规则以景区公告为准。')
WHERE m.category IN ('scenic', 'town', 'cave', 'performance')
  AND (t.name LIKE '%?%' OR t.type LIKE '%?%');

UPDATE hotel h
JOIN map_place m ON m.source_id = h.id
SET h.type = CASE
      WHEN m.name LIKE '%民宿%' THEN '民宿'
      WHEN m.name LIKE '%客栈%' OR m.name LIKE '%小栈%' OR m.name LIKE '%小筑%' OR m.name LIKE '%小院%' THEN '客栈'
      WHEN m.name LIKE '%旅舍%' OR m.name LIKE '%公寓%' THEN '旅舍'
      ELSE '酒店'
    END,
    h.province = '广西壮族自治区',
    h.city = CASE WHEN m.longitude > 110.38 OR m.name LIKE '%阳朔%' OR m.name LIKE '%西街%' OR m.name LIKE '%遇龙河%' THEN '阳朔县' ELSE '桂林市' END,
    h.facilities = '免费WiFi,行李寄存,24小时前台,空调,独立卫浴'
WHERE m.category = 'hotel';

UPDATE hotel_room r
JOIN map_place m ON m.source_id = r.hotel_id AND m.category = 'hotel'
SET r.room_name = '舒适大床房', r.bed_type = '1张1.8米大床'
WHERE r.room_name LIKE '%?%' OR r.bed_type LIKE '%?%';

-- 已从数据库原始图片地址同步到前端 public/img/places，导出 JPG 时可直接绘制且不受跨域限制。
UPDATE map_place
SET cover = CONCAT('/img/places/', id, '.jpg')
WHERE id IN (
  1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25,26,27,28,29,30,
  32,34,35,36,38,39,40,41,42,43,44,45,46,47,48,49,50,52,53,55,56,57,58,59,60,61,62,63,
  64,65,66,67,68,70,71,72,74,75,76,77,78,79,81,82,83,84,85,86,87,131,136
);

UPDATE scenic_spot s
JOIN map_place m ON m.source_id = s.id AND m.category IN ('scenic', 'town', 'cave', 'performance')
SET s.cover = m.cover
WHERE m.cover IS NOT NULL AND m.cover <> '';

UPDATE hotel h
JOIN map_place m ON m.source_id = h.id AND m.category = 'hotel'
SET h.cover = m.cover
WHERE m.cover IS NOT NULL AND m.cover <> '';

UPDATE hotel_room r
JOIN hotel h ON h.id = r.hotel_id
SET r.cover = h.cover
WHERE h.cover IS NOT NULL AND h.cover <> '';

-- 数据完整性检查：以下两个结果都应为 0。
SELECT COUNT(*) AS map_hotels_without_booking_resource
FROM map_place m
LEFT JOIN hotel h ON h.id = m.source_id AND h.status = 1
WHERE m.category = 'hotel' AND h.id IS NULL;

SELECT COUNT(*) AS map_scenics_without_ticket
FROM map_place m
LEFT JOIN ticket t ON t.spot_id = m.source_id AND t.status = 1
WHERE m.category IN ('scenic', 'town', 'cave', 'performance') AND t.id IS NULL;
