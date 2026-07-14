CREATE TABLE IF NOT EXISTS guilin_tour.trip_schedule (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL, plan_id BIGINT,
 schedule_date DATE NOT NULL, start_time TIME, end_time TIME, title VARCHAR(150) NOT NULL,
 schedule_type VARCHAR(30) DEFAULT 'activity' COMMENT 'activity/ticket/hotel/transport/meal',
 reference_id BIGINT, location VARCHAR(255), notes TEXT, travel_advice TEXT, status VARCHAR(20) DEFAULT 'planned',
 create_time DATETIME DEFAULT CURRENT_TIMESTAMP, update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 KEY idx_schedule_user(user_id), KEY idx_schedule_plan(plan_id), KEY idx_schedule_date(schedule_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
