package com.guilin.tourism.dto;
import lombok.Data;
import javax.validation.constraints.*;

@Data
public class RegisterDTO {
    @NotBlank private String username;
    @NotBlank @Size(min=6,max=20) private String password;
    @NotBlank @Email private String email;
    @NotBlank private String emailCode;
    private String phone;
    private String nickname;
    private String role;
}
