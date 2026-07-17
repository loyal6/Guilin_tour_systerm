package com.guilin.tourism.interceptor;

import com.guilin.tourism.service.SecurityAuditService;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class SecurityAuditInterceptor implements HandlerInterceptor {
    @Resource private SecurityAuditService auditService;

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        String method = request.getMethod();
        String path = request.getRequestURI();
        if (!("POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method))) return;
        if ("/api/auth/login".equals(path)) return;
        boolean success = ex == null && response.getStatus() < 400 &&
                !Boolean.FALSE.equals(request.getAttribute("auditOutcomeSuccess"));
        String severity = success ? "INFO" : "WARN";
        auditService.record(request, "DATA_WRITE", severity, success, null,
                method + " " + path);
    }
}
