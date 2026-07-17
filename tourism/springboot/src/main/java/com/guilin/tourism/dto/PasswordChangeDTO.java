package com.guilin.tourism.dto;

import lombok.Data;
import javax.validation.constraints.*;

@Data
public class PasswordChangeDTO {
    @NotBlank(message = "当前密码不能为空")
    @Size(max = 64, message = "当前密码长度不正确")
    private String currentPassword;
    @NotBlank(message = "新密码不能为空")
    @Size(min = 8, max = 64, message = "新密码长度必须在8到64位之间")
    private String newPassword;
}
