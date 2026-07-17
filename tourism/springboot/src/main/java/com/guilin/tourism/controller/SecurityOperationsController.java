package com.guilin.tourism.controller;

import com.guilin.tourism.common.Result;
import com.guilin.tourism.exception.BusinessException;
import com.guilin.tourism.service.DatabaseBackupService;
import com.guilin.tourism.service.SecurityAuditService;
import com.guilin.tourism.util.PageRequestUtil;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/security")
public class SecurityOperationsController {
    @Resource private SecurityAuditService auditService;
    @Resource private DatabaseBackupService backupService;

    @GetMapping("/audit-logs")
    public Result<?> auditLogs(@RequestParam(defaultValue = "1") Integer page,
                               @RequestParam(defaultValue = "20") Integer size,
                               @RequestParam(required = false) String eventType,
                               @RequestParam(required = false) String severity,
                               @RequestParam(required = false) Integer success,
                               @RequestParam(required = false) String username,
                               @RequestParam(required = false) String ip,
                               @RequestParam(required = false)
                               @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime from,
                               @RequestParam(required = false)
                               @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime to) {
        PageRequestUtil.validate(page, size);
        if (success != null && success != 0 && success != 1)
            throw new BusinessException(400, "审计结果参数不正确");
        return Result.success(auditService.page(page, size, eventType, severity,
                success, username, ip, from, to));
    }

    @GetMapping("/audit-summary")
    public Result<?> summary(@RequestParam(defaultValue = "24") Integer hours) {
        return Result.success(auditService.summary(validHours(hours)));
    }

    @GetMapping("/risks")
    public Result<?> risks(@RequestParam(defaultValue = "24") Integer hours) {
        return Result.success(auditService.locateRisks(validHours(hours)));
    }

    @GetMapping("/backups/status")
    public Result<?> backupStatus() {
        return Result.success(backupService.status());
    }

    @PostMapping("/backups/run")
    public Result<?> runBackup(HttpServletRequest request) {
        try {
            Object result = backupService.backupNow();
            auditService.record(request, "BACKUP_SUCCESS", "INFO", true, null, "数据库备份完成");
            return Result.success(result);
        } catch (RuntimeException e) {
            auditService.record(request, "BACKUP_FAILED", "CRITICAL", false, null,
                    "数据库备份失败：" + e.getClass().getSimpleName());
            throw e;
        }
    }

    private int validHours(Integer hours) {
        if (hours == null || hours < 1 || hours > 168)
            throw new BusinessException(400, "回溯时间必须在1到168小时之间");
        return hours;
    }
}
