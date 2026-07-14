package com.guilin.tourism.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.User;
import com.guilin.tourism.mapper.UserMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Api(tags = "UserController")
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Resource private UserMapper mapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @GetMapping("/me")
    public Result<?> me(HttpServletRequest request) {
        User user = mapper.selectById((Long) request.getAttribute("userId"));
        if (user != null) user.setPassword(null);
        return Result.success(user);
    }

    @PutMapping("/me")
    public Result<?> updateMe(@RequestBody User input, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        User user = mapper.selectById(userId);
        if (user == null) return Result.error(404, "用户不存在");
        user.setNickname(input.getNickname()); user.setEmail(input.getEmail());
        user.setPhone(input.getPhone()); user.setGender(input.getGender());
        if (input.getAvatar() != null) user.setAvatar(input.getAvatar());
        mapper.updateById(user); user.setPassword(null);
        return Result.success(user);
    }

    @ApiOperation("列表(分页)")
    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue="1") Integer page,
                          @RequestParam(defaultValue="10") Integer size) {
        Page<User> result = mapper.selectPage(new Page<>(page, size), null);
        result.getRecords().forEach(user -> user.setPassword(null));
        return Result.success(result);
    }

    @ApiOperation("详情")
    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id) {
        User user = mapper.selectById(id);
        if (user != null) user.setPassword(null);
        return Result.success(user);
    }

    @ApiOperation("新增")
    @PostMapping("/add")
    public Result<?> add(@RequestBody User obj) {
        if (obj.getPassword() == null || obj.getPassword().length() < 8)
            return Result.error("密码至少8位");
        obj.setPassword(passwordEncoder.encode(obj.getPassword()));
        mapper.insert(obj); obj.setPassword(null); return Result.success(obj);
    }

    @ApiOperation("修改")
    @PutMapping("/update")
    public Result<?> update(@RequestBody User obj) {
        User old = mapper.selectById(obj.getId());
        if (old == null) return Result.error(404, "用户不存在");
        if (obj.getPassword() == null || obj.getPassword().trim().isEmpty())
            obj.setPassword(old.getPassword());
        else if (!obj.getPassword().startsWith("$2"))
            obj.setPassword(passwordEncoder.encode(obj.getPassword()));
        mapper.updateById(obj); return Result.success();
    }

    @ApiOperation("删除")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id) {
        mapper.deleteById(id); return Result.success();
    }
}
