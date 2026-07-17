package com.guilin.tourism.dto;
import lombok.Data;
import javax.validation.constraints.*;

@Data
public class RegisterDTO {
    @NotBlank(message = "用户名不能为空")
    @Size(min=3,max=30,message = "用户名长度必须在3到30位之间")
    @Pattern(regexp="^[A-Za-z0-9_\\u4e00-\\u9fa5]+$",message="用户名只能包含中文、字母、数字和下划线")
    private String username;
    @NotBlank(message = "密码不能为空") @Size(min=6,max=64,message="密码长度必须在6到64位之间") private String password;
    @NotBlank(message = "邮箱不能为空") @Email(message="邮箱格式不正确") @Size(max=100) private String email;
    @NotBlank(message = "验证码不能为空") @Pattern(regexp="^\\d{6}$",message="验证码必须为6位数字") private String emailCode;
    @Pattern(regexp="^$|^1\\d{10}$",message="手机号格式不正确")
    private String phone;
    @Size(max=50,message="昵称长度不能超过50个字符")
    private String nickname;
    @Pattern(regexp="user|merchant",message="注册角色不正确")
    private String role;
}
