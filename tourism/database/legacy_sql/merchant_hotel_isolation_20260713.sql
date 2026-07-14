USE guilin_tour;

-- 酒店订单保留来源行程，支付后生成的住宿日程才能回到同一份规划。
SET @has_hotel_order_plan = (
  SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema=DATABASE() AND table_name='hotel_order' AND column_name='plan_id'
);
SET @add_hotel_order_plan = IF(
  @has_hotel_order_plan=0,
  'ALTER TABLE hotel_order ADD COLUMN plan_id BIGINT NULL AFTER user_id',
  'SELECT 1'
);
PREPARE stmt FROM @add_hotel_order_plan;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_hotel_order_plan_index = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema=DATABASE() AND table_name='hotel_order' AND index_name='idx_hotel_order_plan'
);
SET @add_hotel_order_plan_index = IF(
  @has_hotel_order_plan_index=0,
  'ALTER TABLE hotel_order ADD KEY idx_hotel_order_plan (plan_id)',
  'SELECT 1'
);
PREPARE stmt FROM @add_hotel_order_plan_index;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 一店一商家账号：新账号复用 testshop 已有的 BCrypt 演示密码哈希，数据库不存明文密码。
-- 指定账号：testshop -> 桂林漓江大瀑布饭店；hotel_glbg -> 桂林宾馆。
INSERT INTO user (username, password, nickname, avatar, gender, status, role, create_time, update_time)
SELECT CONCAT('hotel_shop_', h.id), seed.password, CONCAT(h.name, '运营账号'),
       CONCAT('https://api.dicebear.com/7.x/initials/svg?seed=hotel-', h.id),
       0, 1, 'merchant', NOW(), NOW()
FROM hotel h
JOIN user seed ON seed.username = 'testshop'
WHERE h.name NOT IN ('桂林漓江大瀑布饭店', '桂林宾馆')
  AND NOT EXISTS (
    SELECT 1 FROM user u WHERE u.username = CONCAT('hotel_shop_', h.id)
  );

UPDATE user SET nickname='桂林漓江大瀑布饭店运营部', role='merchant', status=1
WHERE username='testshop';
UPDATE user SET nickname='桂林宾馆运营部', role='merchant', status=1
WHERE username='hotel_glbg';

UPDATE hotel h
JOIN user u ON u.username = CASE
  WHEN h.name='桂林漓江大瀑布饭店' THEN 'testshop'
  WHEN h.name='桂林宾馆' THEN 'hotel_glbg'
  ELSE CONCAT('hotel_shop_', h.id)
END
SET h.merchant_id=u.id;

-- 房型和历史订单均以酒店表为权威来源同步商家归属，修复旧数据交叉归属。
UPDATE hotel_room r JOIN hotel h ON h.id=r.hotel_id SET r.merchant_id=h.merchant_id;
UPDATE hotel_order o JOIN hotel h ON h.id=o.hotel_id SET o.merchant_id=h.merchant_id;

-- 每个商家账号只允许绑定一家酒店；重复执行脚本时不会重复创建索引。
SET @has_unique_hotel_merchant = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema=DATABASE() AND table_name='hotel' AND index_name='uk_hotel_merchant'
);
SET @create_unique_hotel_merchant = IF(
  @has_unique_hotel_merchant=0,
  'ALTER TABLE hotel ADD UNIQUE KEY uk_hotel_merchant (merchant_id)',
  'SELECT 1'
);
PREPARE stmt FROM @create_unique_hotel_merchant;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 任意未结束订单取消时都返还库存，覆盖待支付、已支付和已确认三种路径。
DROP TRIGGER IF EXISTS trg_hotel_order_cancel_restore;
DELIMITER $$
CREATE TRIGGER trg_hotel_order_cancel_restore
AFTER UPDATE ON hotel_order
FOR EACH ROW
BEGIN
  IF OLD.status <> 'cancelled' AND NEW.status = 'cancelled' THEN
    UPDATE hotel_room SET stock=stock+OLD.quantity WHERE id=OLD.room_id;
  END IF;
END$$
DELIMITER ;
