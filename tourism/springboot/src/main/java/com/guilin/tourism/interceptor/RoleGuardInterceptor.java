package com.guilin.tourism.interceptor;

import com.alibaba.fastjson2.JSON;
import com.guilin.tourism.common.Result;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 后台通用 CRUD 的统一角色边界。商家只允许走 /api/merchant/**，
 * 普通用户只使用个人、规划和订单接口，不能绕过前端直接修改平台资源。
 */
@Component
public class RoleGuardInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {
        if ("OPTIONS".equals(request.getMethod())) return true;
        String path = request.getRequestURI();
        String role = (String) request.getAttribute("role");
        if (path.startsWith("/api/merchant/")) {
            if ("merchant".equals(role)) return true;
            return forbidden(response);
        }
        if (!isAdminOnly(path, request.getMethod())) return true;
        if ("admin".equals(role)) return true;
        return forbidden(response);
    }

    private boolean forbidden(HttpServletResponse response) throws Exception {
        response.setContentType("application/json;charset=utf-8");
        response.setStatus(403);
        response.getWriter().write(JSON.toJSONString(Result.forbidden()));
        return false;
    }

    private boolean isAdminOnly(String path, String method) {
        if (path.startsWith("/api/user/") &&
                !path.equals("/api/user/me")) return true;
        if (path.equals("/api/comment/admin-list") ||
                path.equals("/api/comment/update") ||
                path.startsWith("/api/comment/delete/")) return true;
        if (!("POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method)))
            return false;
        return path.matches("/api/(scenic|ticket|hotel|banner|category)/(add|update|delete)(/.*)?");
    }
}
