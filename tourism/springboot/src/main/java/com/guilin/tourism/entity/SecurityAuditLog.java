package com.guilin.tourism.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("security_audit_log")
public class SecurityAuditLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String eventType;
    private String severity;
    private Integer success;
    private Long userId;
    private String username;
    private String role;
    private String ipAddress;
    private String requestMethod;
    private String requestPath;
    private String detail;
    private String traceId;
    private LocalDateTime createdAt;
}
