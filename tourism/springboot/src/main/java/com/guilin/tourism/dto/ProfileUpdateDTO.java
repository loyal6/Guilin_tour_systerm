package com.guilin.tourism.dto;

import lombok.Data;
import javax.validation.constraints.*;

@Data
public class ProfileUpdateDTO {
    @Size(max = 50, message = "昵称长度不能超过50位")
    private String nickname;
    @Email(message = "邮箱格式不正确") @Size(max = 100)
    private String email;
    @Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式不正确")
    private String phone;
    @Size(max = 500, message = "头像地址过长")
    private String avatar;
    @Min(value = 0, message = "性别参数不正确") @Max(value = 2, message = "性别参数不正确")
    private Integer gender;
}
