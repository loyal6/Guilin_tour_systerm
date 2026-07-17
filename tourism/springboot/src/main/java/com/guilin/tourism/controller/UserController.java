package com.guilin.tourism.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.dto.*;
import com.guilin.tourism.entity.User;
import com.guilin.tourism.exception.BusinessException;
import com.guilin.tourism.mapper.UserMapper;
import com.guilin.tourism.util.InputSanitizer;
import com.guilin.tourism.util.PageRequestUtil;
import com.guilin.tourism.util.PasswordUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

@Api(tags = "用户管理")
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Resource private UserMapper mapper;

    @GetMapping("/me")
    public Result<?> me(HttpServletRequest request) {
        return Result.success(safeUser(mapper.selectById(currentUserId(request))));
    }

    @PutMapping("/me")
    public Result<?> updateMe(@Valid @RequestBody ProfileUpdateDTO input,
                              HttpServletRequest request) {
        User user = requireUser(currentUserId(request));
        ensureEmailAvailable(input.getEmail(), user.getId());
        user.setNickname(InputSanitizer.plainText(input.getNickname(), "昵称", 50));
        user.setEmail(normalize(input.getEmail()));
        user.setPhone(normalize(input.getPhone()));
        user.setGender(input.getGender());
        user.setAvatar(InputSanitizer.plainText(input.getAvatar(), "头像地址", 500));
        mapper.updateById(user);
        return Result.success(safeUser(user));
    }

    @PutMapping("/me/password")
    public Result<?> changePassword(@Valid @RequestBody PasswordChangeDTO input,
                                    HttpServletRequest request) {
        User user = requireUser(currentUserId(request));
        if (!PasswordUtil.matches(input.getCurrentPassword(), user.getPassword())) {
            throw new BusinessException(400, "当前密码不正确");
        }
        if (PasswordUtil.matches(input.getNewPassword(), user.getPassword())) {
            throw new BusinessException(400, "新密码不能与当前密码相同");
        }
        user.setPassword(PasswordUtil.encode(input.getNewPassword()));
        mapper.updateById(user);
        return Result.success();
    }

    @ApiOperation("管理员分页查询用户")
    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue = "1") Integer page,
                          @RequestParam(defaultValue = "10") Integer size,
                          @RequestParam(required = false) String keyword,
                          @RequestParam(required = false) String role,
                          @RequestParam(required = false) Integer status) {
        PageRequestUtil.validate(page, size);
        String safeKeyword = InputSanitizer.plainText(keyword, "搜索关键字", 50);
        if (role != null && !role.isEmpty()) validateRole(role);
        if (status != null && status != 0 && status != 1)
            throw new BusinessException(400, "用户状态不正确");

        LambdaQueryWrapper<User> query = new LambdaQueryWrapper<User>()
                .eq(role != null && !role.isEmpty(), User::getRole, role)
                .eq(status != null, User::getStatus, status)
                .orderByDesc(User::getCreateTime);
        if (safeKeyword != null && !safeKeyword.isEmpty()) {
            query.and(q -> q.like(User::getUsername, safeKeyword)
                    .or().like(User::getNickname, safeKeyword)
                    .or().like(User::getEmail, safeKeyword));
        }
        Page<User> result = mapper.selectPage(new Page<>(page, size), query);
        result.getRecords().forEach(this::safeUser);
        return Result.success(result);
    }

    @ApiOperation("管理员创建用户")
    @PostMapping("/add")
    public Result<?> add(@Valid @RequestBody AdminUserCreateDTO input) {
        String username = InputSanitizer.plainText(input.getUsername(), "用户名", 30);
        if (mapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, username)) > 0)
            throw new BusinessException(400, "用户名已存在");
        ensureEmailAvailable(input.getEmail(), null);
        validateRole(input.getRole());

        User user = new User();
        user.setUsername(username);
        user.setPassword(PasswordUtil.encode(input.getPassword()));
        user.setNickname(InputSanitizer.plainText(input.getNickname(), "昵称", 50));
        user.setEmail(normalize(input.getEmail()));
        user.setPhone(normalize(input.getPhone()));
        user.setRole(input.getRole());
        user.setStatus(1);
        user.setGender(0);
        mapper.insert(user);
        return Result.success(safeUser(user));
    }

    @ApiOperation("管理员编辑用户")
    @PutMapping("/update")
    public Result<?> update(@Valid @RequestBody AdminUserUpdateDTO input,
                            HttpServletRequest request) {
        User user = requireUser(input.getId());
        validateRole(input.getRole());
        if (user.getId().equals(currentUserId(request)) && !user.getRole().equals(input.getRole()))
            throw new BusinessException(400, "不能修改当前登录管理员的角色");
        ensureEmailAvailable(input.getEmail(), user.getId());
        user.setNickname(InputSanitizer.plainText(input.getNickname(), "昵称", 50));
        user.setEmail(normalize(input.getEmail()));
        user.setPhone(normalize(input.getPhone()));
        user.setGender(input.getGender());
        user.setRole(input.getRole());
        if (input.getPassword() != null && !input.getPassword().trim().isEmpty())
            user.setPassword(PasswordUtil.encode(input.getPassword()));
        mapper.updateById(user);
        return Result.success(safeUser(user));
    }

    @ApiOperation("管理员启用或禁用用户")
    @PutMapping("/{id}/status")
    public Result<?> updateStatus(@PathVariable Long id,
                                  @Valid @RequestBody UserStatusDTO input,
                                  HttpServletRequest request) {
        User user = requireUser(id);
        if (id.equals(currentUserId(request)))
            throw new BusinessException(400, "不能禁用或启用当前登录账号");
        user.setStatus(input.getStatus());
        mapper.updateById(user);
        return Result.success(safeUser(user));
    }

    @ApiOperation("删除已禁用用户")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id, HttpServletRequest request) {
        User user = requireUser(id);
        if (id.equals(currentUserId(request)))
            throw new BusinessException(400, "不能删除当前登录账号");
        if (user.getStatus() == null || user.getStatus() != 0)
            throw new BusinessException(400, "请先禁用账号再删除");
        mapper.deleteById(id);
        return Result.success();
    }

    private Long currentUserId(HttpServletRequest request) {
        Long id = (Long) request.getAttribute("userId");
        if (id == null) throw new BusinessException(401, "登录状态无效");
        return id;
    }

    private User requireUser(Long id) {
        User user = mapper.selectById(id);
        if (user == null) throw new BusinessException(404, "用户不存在");
        return user;
    }

    private User safeUser(User user) {
        if (user != null) user.setPassword(null);
        return user;
    }

    private void ensureEmailAvailable(String email, Long excludedId) {
        String value = normalize(email);
        if (value == null) return;
        LambdaQueryWrapper<User> query = new LambdaQueryWrapper<User>().eq(User::getEmail, value);
        if (excludedId != null) query.ne(User::getId, excludedId);
        if (mapper.selectCount(query) > 0) throw new BusinessException(400, "邮箱已被其他账号使用");
    }

    private String normalize(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private void validateRole(String role) {
        if (!("user".equals(role) || "merchant".equals(role) || "admin".equals(role)))
            throw new BusinessException(400, "用户角色不正确");
    }
}
