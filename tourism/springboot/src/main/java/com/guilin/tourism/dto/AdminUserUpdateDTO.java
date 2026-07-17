package com.guilin.tourism.dto;

import lombok.Data;
import javax.validation.constraints.*;

@Data
public class AdminUserUpdateDTO {
    @NotNull(message = "用户ID不能为空")
    private Long id;
    @Email(message = "邮箱格式不正确") @Size(max = 100)
    private String email;
    @Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式不正确")
    private String phone;
    @Size(max = 50, message = "昵称长度不能超过50位")
    private String nickname;
    @Min(value = 0, message = "性别参数不正确") @Max(value = 2, message = "性别参数不正确")
    private Integer gender;
    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "user|merchant|admin", message = "用户角色不正确")
    private String role;
    @Size(min = 8, max = 64, message = "新密码长度必须在8到64位之间")
    private String password;
}
