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
    public Result<?> detail(@PathVariable Long id) {
        return Result.success(mapper.selectById(id));
    }

    @ApiOperation("新增")
    @PostMapping("/add")
    public Result<?> add(@RequestBody Favorite obj, HttpServletRequest request) {
        obj.setUserId((Long)request.getAttribute("userId"));
        Long count=mapper.selectCount(new LambdaQueryWrapper<Favorite>().eq(Favorite::getUserId,obj.getUserId()).eq(Favorite::getTargetId,obj.getTargetId()).eq(Favorite::getTargetType,obj.getTargetType()));
        if(count>0)return Result.success("已收藏",obj);
        mapper.insert(obj); return Result.success(obj);
    }

    @ApiOperation("修改")
    @PutMapping("/update")
    public Result<?> update(@RequestBody Favorite obj) {
        mapper.updateById(obj); return Result.success();
    }

    @ApiOperation("删除")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id) {
        mapper.deleteById(id); return Result.success();
    }
}
