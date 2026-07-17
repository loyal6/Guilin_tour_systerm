package com.guilin.tourism.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilin.tourism.entity.SecurityAuditLog;
import com.guilin.tourism.mapper.SecurityAuditLogMapper;
import com.guilin.tourism.util.AuditRequestUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SecurityAuditService {
    private static final Logger log = LoggerFactory.getLogger(SecurityAuditService.class);

    @Resource private SecurityAuditLogMapper mapper;
    @Value("${security.audit.retention-days:90}") private int retentionDays;

    @Scheduled(cron = "${security.audit.cleanup-cron:0 30 3 * * ?}")
    public void cleanupExpired() {
        try {
            mapper.delete(new LambdaQueryWrapper<SecurityAuditLog>()
                    .lt(SecurityAuditLog::getCreatedAt,
                            LocalDateTime.now().minusDays(Math.max(1, retentionDays))));
        } catch (RuntimeException e) {
            log.error("Security audit cleanup failed: {}", e.getClass().getSimpleName());
        }
    }

    public void record(HttpServletRequest request, String eventType, String severity,
                       boolean success, String username, String detail) {
        try {
            SecurityAuditLog item = new SecurityAuditLog();
            item.setEventType(AuditRequestUtil.safe(eventType, 50));
            item.setSeverity(normalizeSeverity(severity));
            item.setSuccess(success ? 1 : 0);
            item.setUserId(attributeLong(request, "userId"));
            item.setUsername(AuditRequestUtil.safe(
                    username != null ? username : attributeString(request, "username"), 80));
            item.setRole(AuditRequestUtil.safe(attributeString(request, "role"), 20));
            item.setIpAddress(AuditRequestUtil.clientIp(request));
            item.setRequestMethod(AuditRequestUtil.safe(request.getMethod(), 10));
            item.setRequestPath(AuditRequestUtil.safe(request.getRequestURI(), 255));
            item.setDetail(AuditRequestUtil.safe(detail, 255));
            item.setTraceId(AuditRequestUtil.traceId(request));
            item.setCreatedAt(LocalDateTime.now());
            mapper.insert(item);
        } catch (RuntimeException e) {
            // 审计写入失败不能中断核心业务，也不能输出请求内容或数据库异常详情。
            log.error("Security audit persistence failed: {}", e.getClass().getSimpleName());
        }
    }

    public void recordSystem(String eventType, String severity, boolean success, String detail) {
        try {
            SecurityAuditLog item = new SecurityAuditLog();
            item.setEventType(AuditRequestUtil.safe(eventType, 50));
            item.setSeverity(normalizeSeverity(severity));
            item.setSuccess(success ? 1 : 0);
            item.setDetail(AuditRequestUtil.safe(detail, 255));
            item.setTraceId(UUID.randomUUID().toString().replace("-", ""));
            item.setCreatedAt(LocalDateTime.now());
            mapper.insert(item);
        } catch (RuntimeException e) {
            log.error("System audit persistence failed: {}", e.getClass().getSimpleName());
        }
    }

    public Page<SecurityAuditLog> page(int page, int size, String eventType, String severity,
                                       Integer success, String username, String ip,
                                       LocalDateTime from, LocalDateTime to) {
        LambdaQueryWrapper<SecurityAuditLog> query = new LambdaQueryWrapper<SecurityAuditLog>()
                .eq(hasText(eventType), SecurityAuditLog::getEventType, clean(eventType, 50))
                .eq(hasText(severity), SecurityAuditLog::getSeverity, normalizeSeverity(severity))
                .eq(success != null, SecurityAuditLog::getSuccess, success)
                .like(hasText(username), SecurityAuditLog::getUsername, clean(username, 80))
                .eq(hasText(ip), SecurityAuditLog::getIpAddress, clean(ip, 64))
                .ge(from != null, SecurityAuditLog::getCreatedAt, from)
                .le(to != null, SecurityAuditLog::getCreatedAt, to)
                .orderByDesc(SecurityAuditLog::getCreatedAt);
        return mapper.selectPage(new Page<>(page, size), query);
    }

    public Map<String, Object> summary(int hours) {
        List<SecurityAuditLog> rows = recent(hours);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("hours", hours);
        result.put("total", rows.size());
        result.put("failed", rows.stream().filter(x -> Integer.valueOf(0).equals(x.getSuccess())).count());
        result.put("highRisk", rows.stream().filter(x ->
                "HIGH".equals(x.getSeverity()) || "CRITICAL".equals(x.getSeverity())).count());
        Map<String, Long> byType = rows.stream().collect(Collectors.groupingBy(
                SecurityAuditLog::getEventType, TreeMap::new, Collectors.counting()));
        result.put("byEventType", byType);
        return result;
    }

    public List<Map<String, Object>> locateRisks(int hours) {
        Map<String, List<SecurityAuditLog>> groups = recent(hours).stream()
                .filter(x -> Integer.valueOf(0).equals(x.getSuccess()) ||
                        "HIGH".equals(x.getSeverity()) || "CRITICAL".equals(x.getSeverity()))
                .collect(Collectors.groupingBy(x -> safeValue(x.getEventType()) + "|" +
                        safeValue(x.getIpAddress()) + "|" + safeValue(x.getUsername())));
        List<Map<String, Object>> risks = new ArrayList<>();
        for (List<SecurityAuditLog> group : groups.values()) {
            SecurityAuditLog latest = group.stream().max(Comparator.comparing(
                    SecurityAuditLog::getCreatedAt)).orElse(group.get(0));
            int threshold = "LOGIN_FAILED".equals(latest.getEventType()) ? 3 : 1;
            if (group.size() < threshold) continue;
            Map<String, Object> risk = new LinkedHashMap<>();
            risk.put("eventType", latest.getEventType());
            risk.put("severity", latest.getSeverity());
            risk.put("ipAddress", latest.getIpAddress());
            risk.put("username", latest.getUsername());
            risk.put("count", group.size());
            risk.put("lastSeen", latest.getCreatedAt());
            risk.put("traceId", latest.getTraceId());
            risk.put("suggestion", suggestion(latest.getEventType()));
            risks.add(risk);
        }
        risks.sort((a, b) -> Integer.compare((Integer) b.get("count"), (Integer) a.get("count")));
        return risks;
    }

    private List<SecurityAuditLog> recent(int hours) {
        return mapper.selectList(new LambdaQueryWrapper<SecurityAuditLog>()
                .ge(SecurityAuditLog::getCreatedAt, LocalDateTime.now().minusHours(hours))
                .orderByDesc(SecurityAuditLog::getCreatedAt));
    }

    private String suggestion(String type) {
        if ("LOGIN_FAILED".equals(type)) return "核查账号与来源IP，必要时延长锁定时间";
        if ("TOKEN_REJECTED".equals(type)) return "核查令牌是否过期、伪造或被重复使用";
        if ("ACCESS_DENIED".equals(type)) return "核查角色权限与被访问的管理接口";
        if ("SYSTEM_ERROR".equals(type)) return "按traceId关联服务器日志定位异常";
        if ("BACKUP_FAILED".equals(type)) return "检查mysqldump、目录权限与数据库连通性";
        return "结合traceId、用户、IP和请求路径回溯";
    }

    private String normalizeSeverity(String value) {
        String upper = value == null ? "INFO" : value.trim().toUpperCase(Locale.ROOT);
        return Arrays.asList("INFO", "WARN", "HIGH", "CRITICAL").contains(upper) ? upper : "INFO";
    }

    private String clean(String value, int max) { return AuditRequestUtil.safe(value, max); }
    private boolean hasText(String value) { return value != null && !value.trim().isEmpty(); }
    private String safeValue(String value) { return value == null ? "-" : value; }
    private String attributeString(HttpServletRequest request, String name) {
        Object value = request.getAttribute(name);
        return value == null ? null : value.toString();
    }
    private Long attributeLong(HttpServletRequest request, String name) {
        Object value = request.getAttribute(name);
        return value instanceof Number ? ((Number) value).longValue() : null;
    }
}
