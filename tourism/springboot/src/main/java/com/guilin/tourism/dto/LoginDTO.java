package com.guilin.tourism.dto;
import lombok.Data;
import javax.validation.constraints.NotBlank;

@Data
public class LoginDTO {
    @NotBlank(message = "用户名不能为空")
    private String username;
    @NotBlank(message = "密码不能为空")
    private String password;
    private String loginType; // account / email
    private String role; // user / merchant / admin
}
