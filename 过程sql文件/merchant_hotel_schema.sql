ALTER TABLE guilin_tour.hotel ADD COLUMN merchant_id BIGINT NULL COMMENT '所属商家用户ID' AFTER id;
CREATE TABLE IF NOT EXISTS guilin_tour.hotel_room (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, hotel_id BIGINT NOT NULL, merchant_id BIGINT NOT NULL,
 room_name VARCHAR(100) NOT NULL, bed_type VARCHAR(50), price DECIMAL(10,2) NOT NULL,
 stock INT NOT NULL DEFAULT 0, breakfast TINYINT DEFAULT 0, status TINYINT DEFAULT 1,
 cover VARCHAR(500), create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 KEY idx_room_hotel(hotel_id), KEY idx_room_merchant(merchant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS guilin_tour.hotel_order (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, order_no VARCHAR(50) NOT NULL UNIQUE,
 user_id BIGINT NOT NULL, plan_id BIGINT NULL, merchant_id BIGINT NOT NULL, hotel_id BIGINT NOT NULL, room_id BIGINT NOT NULL,
 hotel_name VARCHAR(100), room_name VARCHAR(100), guest_name VARCHAR(50), guest_phone VARCHAR(20),
 check_in DATE, check_out DATE, nights INT DEFAULT 1, quantity INT DEFAULT 1,
 total_amount DECIMAL(10,2) NOT NULL, status VARCHAR(20) DEFAULT 'pending',
 create_time DATETIME DEFAULT CURRENT_TIMESTAMP, update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 KEY idx_hotel_order_user(user_id), KEY idx_hotel_order_plan(plan_id), KEY idx_hotel_order_merchant(merchant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- 演示商家仅绑定指定酒店，禁止把所有酒店批量归到同一账号。
UPDATE guilin_tour.hotel
SET merchant_id=(SELECT id FROM guilin_tour.user WHERE username='testshop')
WHERE name='桂林漓江大瀑布饭店';
