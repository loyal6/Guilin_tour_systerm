package com.guilin.tourism.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilin.tourism.dto.LoginDTO;
import com.guilin.tourism.dto.RegisterDTO;
import com.guilin.tourism.dto.PasswordResetDTO;
import com.guilin.tourism.entity.User;
import com.guilin.tourism.mapper.UserMapper;
import com.guilin.tourism.service.UserService;
import com.guilin.tourism.service.LoginAttemptService;
import com.guilin.tourism.service.EmailCodeService;
import com.guilin.tourism.util.JwtUtil;
import com.guilin.tourism.util.PasswordUtil;
import com.guilin.tourism.util.InputSanitizer;
import com.guilin.tourism.exception.BusinessException;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Resource private JwtUtil jwtUtil;
    @Resource private LoginAttemptService loginAttemptService;
    @Resource private EmailCodeService emailCodeService;

    @Override
    public Map<String, Object> login(LoginDTO dto) {
        String account = dto.getUsername().trim();
        loginAttemptService.assertAllowed(account);
        User user = "email".equals(dto.getLoginType())
                ? getOne(new LambdaQueryWrapper<User>().eq(User::getEmail, account))
                : getByUsername(account);
        String expectedRole = dto.getRole() == null ? "user" : dto.getRole();
        if (user == null || !PasswordUtil.matches(dto.getPassword(), user.getPassword()) ||
                !expectedRole.equals(user.getRole()) || user.getStatus() == null || user.getStatus() == 0) {
            loginAttemptService.recordFailure(account);
            throw new BusinessException(401, "账号或密码错误");
        }
        loginAttemptService.clear(account);
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        user.setPassword(null);
        Map<String, Object> map = new HashMap<>();
        map.put("token", token);
        map.put("user", user);
        return map;
    }

    @Override
    public User register(RegisterDTO dto) {
        if (getByUsername(dto.getUsername()) != null) throw new BusinessException(409, "用户名已存在，请更换用户名");
        if (getOne(new LambdaQueryWrapper<User>().eq(User::getEmail, dto.getEmail())) != null)
            throw new BusinessException(409, "该邮箱已注册，请直接登录或找回密码");
        User user = new User();
        user.setUsername(InputSanitizer.plainText(dto.getUsername(), "用户名", 30));
        user.setPassword(PasswordUtil.encode(dto.getPassword()));
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setNickname(InputSanitizer.plainText(
                dto.getNickname() != null ? dto.getNickname() : dto.getUsername(), "昵称", 50));
        user.setRole("merchant".equals(dto.getRole()) ? "merchant" : "user");
        user.setStatus(1);
        user.setAvatar("https://api.dicebear.com/7.x/avataaars/svg?seed=" + dto.getUsername());
        // Reject duplicate accounts before consuming the one-time email code.
        emailCodeService.verify(dto.getEmail(), dto.getEmailCode());
        save(user);
        user.setPassword(null);
        return user;
    }

    @Override
    public User getByUsername(String username) {
        return getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
    }

    @Override
    public void sendPasswordResetCode(String email) {
        User user = getOne(new LambdaQueryWrapper<User>()
                .eq(User::getEmail, email)
                .eq(User::getStatus, 1));
        if (user == null) {
            throw new BusinessException(400, "该邮箱未关联可用账号");
        }
        emailCodeService.sendReset(email);
    }

    @Override
    public void resetPassword(PasswordResetDTO dto) {
        emailCodeService.verifyReset(dto.getEmail(), dto.getEmailCode());
        User user = getOne(new LambdaQueryWrapper<User>()
                .eq(User::getEmail, dto.getEmail())
                .eq(User::getStatus, 1));
        if (user == null) {
            throw new BusinessException(400, "该邮箱未关联可用账号");
        }
        if (PasswordUtil.matches(dto.getNewPassword(), user.getPassword())) {
            throw new BusinessException(400, "新密码不能与原密码相同");
        }
        user.setPassword(PasswordUtil.encode(dto.getNewPassword()));
        updateById(user);
        loginAttemptService.clear(dto.getEmail());
        loginAttemptService.clear(user.getUsername());
    }
}
