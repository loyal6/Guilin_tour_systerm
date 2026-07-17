package com.guilin.tourism.interceptor;

import com.alibaba.fastjson2.JSON;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.util.JwtUtil;
import com.guilin.tourism.service.SecurityAuditService;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.PrintWriter;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Resource
    private JwtUtil jwtUtil;

    @Resource
    private SecurityAuditService auditService;

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {
        if ("OPTIONS".equals(request.getMethod())) return true;
        String token = request.getHeader("Authorization");
        if (StringUtils.hasText(token) && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        if (!StringUtils.hasText(token) || !jwtUtil.validateToken(token)) {
            auditService.record(request, "TOKEN_REJECTED", "HIGH", false, null,
                    "受保护接口的令牌缺失或无效");
            response.setContentType("application/json;charset=utf-8");
            response.setStatus(401);
            PrintWriter pw = response.getWriter();
            pw.write(JSON.toJSONString(Result.unauthorized()));
            pw.flush();
            return false;
        }
        request.setAttribute("userId",   jwtUtil.getUserId(token));
        request.setAttribute("username", jwtUtil.getUsername(token));
        request.setAttribute("role",     jwtUtil.getRole(token));
        return true;
    }
}
