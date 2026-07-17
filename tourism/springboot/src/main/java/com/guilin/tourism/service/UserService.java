package com.guilin.tourism.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.guilin.tourism.dto.LoginDTO;
import com.guilin.tourism.dto.RegisterDTO;
import com.guilin.tourism.dto.PasswordResetDTO;
import com.guilin.tourism.entity.User;
import java.util.Map;

public interface UserService extends IService<User> {
    Map<String,Object> login(LoginDTO dto);
    User register(RegisterDTO dto);
    User getByUsername(String username);
    void sendPasswordResetCode(String email);
    void resetPassword(PasswordResetDTO dto);
}
