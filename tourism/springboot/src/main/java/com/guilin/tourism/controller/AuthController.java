package com.guilin.tourism.controller;

import com.guilin.tourism.common.Result;
import com.guilin.tourism.dto.LoginDTO;
import com.guilin.tourism.dto.RegisterDTO;
import com.guilin.tourism.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.Map;
import com.guilin.tourism.service.EmailCodeService;

@Api(tags = "认证接口")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Resource private UserService userService;
    @Resource private EmailCodeService emailCodeService;

    @PostMapping("/email-code")
    public Result<?> sendEmailCode(@RequestBody Map<String, String> body) {
        emailCodeService.send(body.get("email"));
        return Result.success("验证码已发送，有效期3分钟");
    }

    @ApiOperation("用户登录")
    @PostMapping("/login")
    public Result<?> login(@Valid @RequestBody LoginDTO dto) {
        return Result.success(userService.login(dto));
    }

    @ApiOperation("用户注册")
    @PostMapping("/register")
    public Result<?> register(@Valid @RequestBody RegisterDTO dto) {
        emailCodeService.verify(dto.getEmail(), dto.getEmailCode());
        return Result.success(userService.register(dto));
    }
}
