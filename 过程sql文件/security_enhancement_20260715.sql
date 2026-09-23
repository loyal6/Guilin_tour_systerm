-- 桂林旅游规划系统基础安全增强迁移（MySQL 8.0）
-- 不创建远程 root、不写入账号密码；应用专用账号和网络访问范围由部署人员单独配置。
USE guilin_tour;

ALTER DATABASE guilin_tour CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `user` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `user`
  MODIFY COLUMN `password` VARCHAR(255) NOT NULL COMMENT '密码哈希：仅BCrypt',
  MODIFY COLUMN `role` VARCHAR(20) NOT NULL DEFAULT 'user' COMMENT '角色:user/merchant/admin';

DROP PROCEDURE IF EXISTS ensure_security_index;
DELIMITER //
CREATE PROCEDURE ensure_security_index(
  IN p_table VARCHAR(64), IN p_index VARCHAR(64), IN p_ddl TEXT
)
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = p_table AND index_name = p_index
  ) THEN
    SET @security_ddl = p_ddl;
    PREPARE security_stmt FROM @security_ddl;
    EXECUTE security_stmt;
    DEALLOCATE PREPARE security_stmt;
  END IF;
END//
DELIMITER ;

CALL ensure_security_index('user', 'uk_user_email',
  'ALTER TABLE `user` ADD UNIQUE KEY `uk_user_email` (`email`)');
CALL ensure_security_index('user', 'idx_user_role_status',
  'ALTER TABLE `user` ADD KEY `idx_user_role_status` (`role`,`status`)');
CALL ensure_security_index('comment', 'idx_comment_target_status',
  'ALTER TABLE `comment` ADD KEY `idx_comment_target_status` (`target_type`,`target_id`,`status`)');
CALL ensure_security_index('comment', 'idx_comment_user',
  'ALTER TABLE `comment` ADD KEY `idx_comment_user` (`user_id`)');
CALL ensure_security_index('route_plan', 'idx_route_plan_user',
  'ALTER TABLE `route_plan` ADD KEY `idx_route_plan_user` (`user_id`)');
CALL ensure_security_index('ticket_order', 'idx_ticket_order_user',
  'ALTER TABLE `ticket_order` ADD KEY `idx_ticket_order_user` (`user_id`)');
CALL ensure_security_index('scenic_spot', 'idx_scenic_category_status',
  'ALTER TABLE `scenic_spot` ADD KEY `idx_scenic_category_status` (`category_id`,`status`)');
DROP PROCEDURE ensure_security_index;

DROP PROCEDURE IF EXISTS ensure_security_check;
DELIMITER //
CREATE PROCEDURE ensure_security_check(
  IN p_table VARCHAR(64), IN p_constraint VARCHAR(64), IN p_ddl TEXT
)
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.table_constraints
    WHERE constraint_schema = DATABASE() AND table_name = p_table
      AND constraint_name = p_constraint AND constraint_type = 'CHECK'
  ) THEN
    SET @security_ddl = p_ddl;
    PREPARE security_stmt FROM @security_ddl;
    EXECUTE security_stmt;
    DEALLOCATE PREPARE security_stmt;
  END IF;
END//
DELIMITER ;

CALL ensure_security_check('user', 'chk_user_role',
  'ALTER TABLE `user` ADD CONSTRAINT `chk_user_role` CHECK (`role` IN (''user'',''merchant'',''admin''))');
CALL ensure_security_check('user', 'chk_user_password_hash',
  'ALTER TABLE `user` ADD CONSTRAINT `chk_user_password_hash` CHECK (CHAR_LENGTH(`password`) = 60 AND `password` LIKE ''$2%'')');
CALL ensure_security_check('comment', 'chk_comment_rating',
  'ALTER TABLE `comment` ADD CONSTRAINT `chk_comment_rating` CHECK (`rating` BETWEEN 1 AND 5)');
CALL ensure_security_check('comment', 'chk_comment_status',
  'ALTER TABLE `comment` ADD CONSTRAINT `chk_comment_status` CHECK (`status` IN (0,1,2))');
DROP PROCEDURE ensure_security_check;

-- 已有 trip_schedule.uk_schedule_order_night 保证同一订单住宿日程不重复。
-- 外键暂不在本迁移中强加：历史数据需先完成孤儿记录审计，避免破坏当前可运行系统。
