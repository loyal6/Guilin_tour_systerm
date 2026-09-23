-- 安全审计日志表（MySQL 8.0，可重复执行）
SET NAMES utf8mb4;
USE guilin_tour;

CREATE TABLE IF NOT EXISTS security_audit_log (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '审计记录主键',
    event_type VARCHAR(50) NOT NULL COMMENT 'LOGIN_FAILED、ACCESS_DENIED等事件类型',
    severity VARCHAR(10) NOT NULL DEFAULT 'INFO' COMMENT 'INFO/WARN/HIGH/CRITICAL',
    success TINYINT NOT NULL DEFAULT 1 COMMENT '1成功，0失败',
    user_id BIGINT NULL COMMENT '已认证用户ID',
    username VARCHAR(80) NULL COMMENT '账号标识',
    role VARCHAR(20) NULL COMMENT '请求角色',
    ip_address VARCHAR(64) NULL COMMENT '来源IP',
    request_method VARCHAR(10) NULL COMMENT 'HTTP方法',
    request_path VARCHAR(255) NULL COMMENT '请求路径，不记录查询串和请求体',
    detail VARCHAR(255) NULL COMMENT '不含密码、Token和验证码的摘要',
    trace_id VARCHAR(64) NOT NULL COMMENT '关联服务器日志的请求标识',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_audit_created_at (created_at),
    INDEX idx_audit_event_created (event_type, created_at),
    INDEX idx_audit_ip_created (ip_address, created_at),
    INDEX idx_audit_user_created (user_id, created_at),
    INDEX idx_audit_trace_id (trace_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='安全审计日志';

SELECT TABLE_NAME, TABLE_COLLATION
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'security_audit_log';
