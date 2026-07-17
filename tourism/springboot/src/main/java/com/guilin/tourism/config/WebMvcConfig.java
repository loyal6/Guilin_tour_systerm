package com.guilin.tourism.config;

import com.guilin.tourism.interceptor.AuthInterceptor;
import com.guilin.tourism.interceptor.RoleGuardInterceptor;
import com.guilin.tourism.interceptor.SecurityAuditInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;
import javax.annotation.Resource;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Resource
    private AuthInterceptor authInterceptor;

    @Resource
    private RoleGuardInterceptor roleGuardInterceptor;

    @Resource
    private SecurityAuditInterceptor securityAuditInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                    "/api/auth/**",
                    "/api/scenic/list", "/api/scenic/detail/**",
                    "/api/category/list",
                    "/api/guide/list", "/api/guide/detail/**",
                    "/api/hotel/list", "/api/hotel/detail/**", "/api/hotel/rooms/**",
                    "/api/ticket/list", "/api/ticket/detail/**",
                    "/api/banner/list",
                    "/api/comment/list",
                    "/api/map/**",
                    "/api/weather/**",
                    "/api/route/ai-plan",   // AI 规划允许未登录体验（userId 可为 null）
                    "/doc.html", "/webjars/**", "/v2/api-docs/**"
                );
        registry.addInterceptor(roleGuardInterceptor)
                .addPathPatterns("/api/**");
        registry.addInterceptor(securityAuditInterceptor)
                .addPathPatterns("/api/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET","POST","PUT","DELETE","OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/files/**")
                .addResourceLocations("file:./files/");
    }
}
