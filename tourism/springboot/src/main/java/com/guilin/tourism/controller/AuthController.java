package com.guilin.tourism.controller;

import com.guilin.tourism.common.Result;
import com.guilin.tourism.dto.LoginDTO;
import com.guilin.tourism.dto.RegisterDTO;
import com.guilin.tourism.dto.EmailCodeRequestDTO;
import com.guilin.tourism.dto.PasswordResetCodeRequestDTO;
import com.guilin.tourism.dto.PasswordResetDTO;
import com.guilin.tourism.service.UserService;
import com.guilin.tourism.service.CaptchaService;
import com.guilin.tourism.service.SecurityAuditService;
import com.guilin.tourism.entity.User;
import com.guilin.tourism.exception.BusinessException;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import javax.validation.Valid;
import com.guilin.tourism.service.EmailCodeService;
import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@Api(tags = "认证接口")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Resource private UserService userService;
    @Resource private EmailCodeService emailCodeService;
    @Resource private CaptchaService captchaService;
    @Resource private SecurityAuditService auditService;

    @PostMapping("/email-code")
    public Result<?> sendEmailCode(@Valid @RequestBody EmailCodeRequestDTO body) {
        emailCodeService.send(body.getEmail());
        return Result.success("验证码已发送，有效期3分钟");
    }

    @ApiOperation("用户登录")
    @PostMapping("/login")
    public Result<?> login(@Valid @RequestBody LoginDTO dto, HttpServletRequest request) {
        String account = dto.getUsername() == null ? null : dto.getUsername().trim();
        try {
            Map<String, Object> data = userService.login(dto);
            Object value = data.get("user");
            if (value instanceof User) {
                User user = (User) value;
                request.setAttribute("userId", user.getId());
                request.setAttribute("username", user.getUsername());
                request.setAttribute("role", user.getRole());
            }
            auditService.record(request, "LOGIN_SUCCESS", "INFO", true, account, "账号登录成功");
            return Result.success(data);
        } catch (BusinessException e) {
            auditService.record(request, "LOGIN_FAILED", "HIGH", false, account, "账号登录失败");
            throw e;
        }
    }

    @ApiOperation("用户注册")
    @PostMapping("/register")
    public Result<?> register(@Valid @RequestBody RegisterDTO dto) {
        emailCodeService.verify(dto.getEmail(), dto.getEmailCode());
        return Result.success(userService.register(dto));
    }

    @GetMapping("/password-reset/captcha")
    public Result<?> passwordResetCaptcha() {
        return Result.success(captchaService.generatePasswordResetCaptcha());
    }

    @PostMapping("/password-reset/email-code")
    public Result<?> sendPasswordResetCode(@Valid @RequestBody PasswordResetCodeRequestDTO dto) {
        captchaService.verifyPasswordResetCaptcha(dto.getCaptchaId(), dto.getCaptchaCode());
        userService.sendPasswordResetCode(dto.getEmail());
        return Result.success("密码重置验证码已发送，有效期3分钟");
    }

    @PostMapping("/password-reset")
    public Result<?> resetPassword(@Valid @RequestBody PasswordResetDTO dto) {
        userService.resetPassword(dto);
        return Result.success("密码重置成功");
    }
}
