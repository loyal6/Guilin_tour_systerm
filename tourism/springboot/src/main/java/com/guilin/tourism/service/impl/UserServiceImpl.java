package com.guilin.tourism.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guilin.tourism.dto.LoginDTO;
import com.guilin.tourism.dto.RegisterDTO;
import com.guilin.tourism.entity.User;
import com.guilin.tourism.mapper.UserMapper;
import com.guilin.tourism.service.UserService;
import com.guilin.tourism.util.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Resource private JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public Map<String, Object> login(LoginDTO dto) {
        User user = "email".equals(dto.getLoginType())
                ? getOne(new LambdaQueryWrapper<User>().eq(User::getEmail, dto.getUsername()))
                : getByUsername(dto.getUsername());
        if (user == null || !encoder.matches(dto.getPassword(), user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }
        String expectedRole = dto.getRole() == null ? "user" : dto.getRole();
        if (!expectedRole.equals(user.getRole())) throw new RuntimeException("当前账号无权从该入口登录");
        if (user.getStatus() == 0) throw new RuntimeException("账号已被禁用");
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        user.setPassword(null);
        Map<String, Object> map = new HashMap<>();
        map.put("token", token);
        map.put("user", user);
        return map;
    }

    @Override
    public User register(RegisterDTO dto) {
        if (getByUsername(dto.getUsername()) != null) throw new RuntimeException("用户名已存在");
        if (getOne(new LambdaQueryWrapper<User>().eq(User::getEmail, dto.getEmail())) != null)
            throw new RuntimeException("该邮箱已注册");
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(encoder.encode(dto.getPassword()));
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setNickname(dto.getNickname() != null ? dto.getNickname() : dto.getUsername());
        user.setRole("merchant".equals(dto.getRole()) ? "merchant" : "user");
        user.setStatus(1);
        user.setAvatar("https://api.dicebear.com/7.x/avataaars/svg?seed=" + dto.getUsername());
        save(user);
        user.setPassword(null);
        return user;
    }

    @Override
    public User getByUsername(String username) {
        return getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
    }
}
