-- 移除已取消的审核员角色。执行前应备份数据库。
USE guilin_tour;

SET @has_role_check = (
  SELECT COUNT(*) FROM information_schema.table_constraints
  WHERE constraint_schema = DATABASE() AND table_name = 'user'
    AND constraint_name = 'chk_user_role' AND constraint_type = 'CHECK'
);
SET @drop_role_check = IF(@has_role_check > 0,
  'ALTER TABLE `user` DROP CHECK `chk_user_role`', 'SELECT 1');
PREPARE remove_auditor_stmt FROM @drop_role_check;
EXECUTE remove_auditor_stmt;
DEALLOCATE PREPARE remove_auditor_stmt;

DELETE FROM `user` WHERE `role` = 'auditor';

ALTER TABLE `user`
  MODIFY COLUMN `role` VARCHAR(20) NOT NULL DEFAULT 'user' COMMENT '角色:user/merchant/admin',
  ADD CONSTRAINT `chk_user_role` CHECK (`role` IN ('user','merchant','admin'));
