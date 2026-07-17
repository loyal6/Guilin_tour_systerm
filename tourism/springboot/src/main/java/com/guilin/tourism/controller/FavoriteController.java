package com.guilin.tourism.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.Favorite;
import com.guilin.tourism.mapper.FavoriteMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guilin.tourism.exception.BusinessException;
import java.util.HashMap;
import java.util.Map;

@Api(tags = "FavoriteController")
@RestController
@RequestMapping("/api/favorite")
public class FavoriteController {

    @Resource private FavoriteMapper mapper;

    @ApiOperation("列表(分页)")
    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue="1") Integer page,
                          @RequestParam(defaultValue="10") Integer size, HttpServletRequest request) {
        String role=(String)request.getAttribute("role"); Long uid=(Long)request.getAttribute("userId");
        LambdaQueryWrapper<Favorite> qw=new LambdaQueryWrapper<Favorite>().eq(!"admin".equals(role),Favorite::getUserId,uid).orderByDesc(Favorite::getCreateTime);
        return Result.success(mapper.selectPage(new Page<>(page, size), qw));
    }

    @ApiOperation("详情")
    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id, HttpServletRequest request) {
        Favorite favorite = mapper.selectById(id);
        Long userId = (Long) request.getAttribute("userId");
        String role = (String) request.getAttribute("role");
        if (favorite == null || (!"admin".equals(role) && !userId.equals(favorite.getUserId()))) {
            return Result.forbidden();
        }
        return Result.success(favorite);
    }

    @ApiOperation("新增")
    @PostMapping("/add")
    public Result<?> add(@RequestBody Favorite obj, HttpServletRequest request) {
        validateTarget(obj.getTargetId(), obj.getTargetType());
        obj.setUserId((Long)request.getAttribute("userId"));
        Long count=mapper.selectCount(new LambdaQueryWrapper<Favorite>().eq(Favorite::getUserId,obj.getUserId()).eq(Favorite::getTargetId,obj.getTargetId()).eq(Favorite::getTargetType,obj.getTargetType()));
        if(count>0)return Result.success("已收藏",obj);
        mapper.insert(obj); return Result.success(obj);
    }

    @ApiOperation("修改")
    @PutMapping("/update")
    public Result<?> update(@RequestBody Favorite obj, HttpServletRequest request) {
        Favorite existing = obj.getId() == null ? null : mapper.selectById(obj.getId());
        Long userId = (Long) request.getAttribute("userId");
        String role = (String) request.getAttribute("role");
        if (existing == null || (!"admin".equals(role) && !userId.equals(existing.getUserId()))) {
            return Result.forbidden();
        }
        validateTarget(obj.getTargetId(), obj.getTargetType());
        existing.setTargetId(obj.getTargetId());
        existing.setTargetType(obj.getTargetType());
        mapper.updateById(existing); return Result.success();
    }

    @ApiOperation("删除")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id, HttpServletRequest request) {
        Favorite favorite = mapper.selectById(id);
        Long userId = (Long) request.getAttribute("userId");
        String role = (String) request.getAttribute("role");
        if (favorite == null || (!"admin".equals(role) && !userId.equals(favorite.getUserId()))) {
            return Result.forbidden();
        }
        mapper.deleteById(id); return Result.success();
    }

    @GetMapping("/status")
    public Result<?> status(@RequestParam Long targetId,
                            @RequestParam String targetType,
                            HttpServletRequest request) {
        validateTarget(targetId, targetType);
        Long userId = (Long) request.getAttribute("userId");
        Favorite favorite = mapper.selectOne(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getTargetId, targetId)
                .eq(Favorite::getTargetType, targetType)
                .last("limit 1"));
        return Result.success(favoriteState(targetId, targetType, favorite));
    }

    @DeleteMapping("/target")
    public Result<?> deleteTarget(@RequestParam Long targetId,
                                  @RequestParam String targetType,
                                  HttpServletRequest request) {
        validateTarget(targetId, targetType);
        mapper.delete(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, (Long) request.getAttribute("userId"))
                .eq(Favorite::getTargetId, targetId)
                .eq(Favorite::getTargetType, targetType));
        return Result.success(favoriteState(targetId, targetType, null));
    }

    private Map<String, Object> favoriteState(Long targetId, String targetType, Favorite favorite) {
        Map<String, Object> state = new HashMap<>();
        state.put("favorited", favorite != null);
        state.put("favoriteId", favorite == null ? null : favorite.getId());
        state.put("count", mapper.selectCount(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getTargetId, targetId)
                .eq(Favorite::getTargetType, targetType)));
        return state;
    }

    private void validateTarget(Long targetId, String targetType) {
        if (targetId == null || targetId <= 0 ||
                !("spot".equals(targetType) || "hotel".equals(targetType) || "guide".equals(targetType))) {
            throw new BusinessException(400, "收藏对象不正确");
        }
    }
}
