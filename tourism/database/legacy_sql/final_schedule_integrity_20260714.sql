USE guilin_tour;

-- 历史版本在重复点击支付/导入时可能写入同一订单、同一天的重复卡片。
DELETE newer
FROM trip_schedule newer
JOIN trip_schedule older
  ON older.user_id = newer.user_id
 AND older.schedule_type = newer.schedule_type
 AND older.reference_id = newer.reference_id
 AND older.schedule_date = newer.schedule_date
 AND older.id < newer.id
WHERE newer.reference_id IS NOT NULL
  AND newer.schedule_type IN ('ticket', 'hotel');

SET @has_order_schedule_unique = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'trip_schedule'
    AND index_name = 'uk_schedule_order_night'
);
SET @add_order_schedule_unique = IF(
  @has_order_schedule_unique = 0,
  'ALTER TABLE trip_schedule ADD UNIQUE KEY uk_schedule_order_night (user_id, schedule_type, reference_id, schedule_date)',
  'SELECT 1'
);
PREPARE stmt FROM @add_order_schedule_unique;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 一笔多晚住宿订单要在每个住宿夜晚都有一张日程卡；reference_id 仍绑定同一订单。
INSERT IGNORE INTO trip_schedule
  (user_id, plan_id, schedule_date, start_time, end_time, title,
   schedule_type, reference_id, location, notes, travel_advice, status)
SELECT
  o.user_id,
  o.plan_id,
  DATE_ADD(o.check_in, INTERVAL n.number DAY),
  '19:30:00',
  '23:00:00',
  CONCAT(o.hotel_name, ' · ', o.room_name),
  'hotel',
  o.id,
  o.hotel_name,
  CONCAT('已支付住宿 · 第', n.number + 1, '晚 · 入住 ', o.check_in,
         '，离店 ', o.check_out, '，共 ', o.nights, ' 晚'),
  IF(n.number = 0,
     '建议出发前确认酒店地址与入住人信息，14:00后办理入住，并保留模拟支付订单凭证。',
     '当晚住宿已包含在订单中，可按当天路线安排返店时间；如晚到请提前联系酒店。'),
  'planned'
FROM hotel_order o
JOIN (
  SELECT 0 number UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3
  UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7
  UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10 UNION ALL SELECT 11
  UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15
  UNION ALL SELECT 16 UNION ALL SELECT 17 UNION ALL SELECT 18 UNION ALL SELECT 19
  UNION ALL SELECT 20 UNION ALL SELECT 21 UNION ALL SELECT 22 UNION ALL SELECT 23
  UNION ALL SELECT 24 UNION ALL SELECT 25 UNION ALL SELECT 26 UNION ALL SELECT 27
  UNION ALL SELECT 28 UNION ALL SELECT 29
) n ON n.number < o.nights
WHERE o.status IN ('paid', 'confirmed', 'completed')
  AND DATE_ADD(o.check_in, INTERVAL n.number DAY) < o.check_out;
