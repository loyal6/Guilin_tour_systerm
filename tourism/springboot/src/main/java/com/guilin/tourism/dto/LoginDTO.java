package com.guilin.tourism.dto;
import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class LoginDTO {
    @NotBlank(message = "用户名不能为空")
    @Size(max = 100, message = "登录账号长度不能超过100个字符")
    private String username;
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 64, message = "密码长度必须在6到64位之间")
    private String password;
    @Pattern(regexp = "account|email", message = "登录类型不正确")
    private String loginType; // account / email
    @Pattern(regexp = "user|merchant|admin", message = "登录角色不正确")
    private String role; // user / merchant / admin
}
