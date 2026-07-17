package com.guilin.tourism.util;

import javax.servlet.http.HttpServletRequest;
import java.util.UUID;

public final class AuditRequestUtil {
    private static final int MAX_TEXT = 255;

    private AuditRequestUtil() {}

    public static String clientIp(HttpServletRequest request) {
        String remote = request.getRemoteAddr();
        String forwarded = request.getHeader("X-Forwarded-For");
        String value = remote;
        // 仅在请求来自本机反向代理（如本机 Nginx/cpolar）时信任转发头，避免客户端伪造来源 IP。
        if (isLoopback(remote) && forwarded != null) {
            String candidate = forwarded.split(",")[0].trim();
            if (!candidate.isEmpty() && !"unknown".equalsIgnoreCase(candidate)) value = candidate;
        }
        return safe(value, 64);
    }

    private static boolean isLoopback(String value) {
        return "127.0.0.1".equals(value) || "0:0:0:0:0:0:0:1".equals(value) || "::1".equals(value);
    }

    public static String traceId(HttpServletRequest request) {
        Object existing = request.getAttribute("auditTraceId");
        if (existing != null) return existing.toString();
        String supplied = request.getHeader("X-Request-Id");
        String value = supplied != null && supplied.matches("[A-Za-z0-9._-]{8,64}")
                ? supplied : UUID.randomUUID().toString().replace("-", "");
        request.setAttribute("auditTraceId", value);
        return value;
    }

    public static String safe(String value, int maxLength) {
        if (value == null) return null;
        String clean = value.replaceAll("[\\r\\n\\t]", " ").trim();
        int limit = Math.min(Math.max(maxLength, 1), MAX_TEXT);
        return clean.length() <= limit ? clean : clean.substring(0, limit);
    }
}
