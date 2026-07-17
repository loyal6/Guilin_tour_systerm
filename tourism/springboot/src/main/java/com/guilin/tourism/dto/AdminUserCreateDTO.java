package com.guilin.tourism.dto;

import lombok.Data;
import javax.validation.constraints.*;

@Data
public class AdminUserCreateDTO {
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 30, message = "用户名长度必须在3到30位之间")
    @Pattern(regexp = "^[A-Za-z0-9_\\u4e00-\\u9fa5]+$", message = "用户名格式不正确")
    private String username;

    @NotBlank(message = "初始密码不能为空")
    @Size(min = 8, max = 64, message = "初始密码长度必须在8到64位之间")
    private String password;

    @Email(message = "邮箱格式不正确") @Size(max = 100)
    private String email;
    @Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式不正确")
    private String phone;
    @Size(max = 50, message = "昵称长度不能超过50位")
    private String nickname;
    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "user|merchant|admin", message = "用户角色不正确")
    private String role;
}
