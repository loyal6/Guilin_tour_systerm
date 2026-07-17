package com.guilin.tourism.dto;

import lombok.Data;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class PasswordResetCodeRequestDTO {
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱长度不能超过100个字符")
    private String email;

    @NotBlank(message = "图形验证码标识不能为空")
    @Size(max = 64, message = "图形验证码标识不正确")
    private String captchaId;

    @NotBlank(message = "图形验证码不能为空")
    @Pattern(regexp = "^[A-Za-z0-9]{4}$", message = "图形验证码必须为4位字符")
    private String captchaCode;
}
