package com.guilin.tourism.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.Comment;
import com.guilin.tourism.mapper.CommentMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.time.LocalDateTime;

@Api(tags = "CommentController")
@RestController
@RequestMapping("/api/comment")
public class CommentController {

    @Resource private CommentMapper mapper;

    @ApiOperation("列表(分页)")
    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue="1") Integer page,
                          @RequestParam(defaultValue="10") Integer size,
                          @RequestParam(required=false) Long targetId,
                          @RequestParam(required=false) String targetType,
                          HttpServletRequest request) {
        String role=(String)request.getAttribute("role");
        LambdaQueryWrapper<Comment> q=new LambdaQueryWrapper<Comment>().eq(targetId!=null,Comment::getTargetId,targetId).eq(targetType!=null,Comment::getTargetType,targetType).eq(!"admin".equals(role),Comment::getStatus,1).orderByDesc(Comment::getCreateTime);
        return Result.success(mapper.selectPage(new Page<>(page, size), q));
    }

    @ApiOperation("详情")
    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id, HttpServletRequest request) {
        Comment comment = mapper.selectById(id);
        if (comment == null) return Result.error(404, "评价不存在");
        Long userId = (Long) request.getAttribute("userId");
        String role = (String) request.getAttribute("role");
        if (!Integer.valueOf(1).equals(comment.getStatus()) &&
                !"admin".equals(role) && (userId == null || !userId.equals(comment.getUserId())))
            return Result.forbidden();
        return Result.success(comment);
    }

    @GetMapping("/admin-list")
    public Result<?> adminList(@RequestParam(defaultValue="1")Integer page,@RequestParam(defaultValue="10")Integer size,HttpServletRequest request){
        if(!"admin".equals(request.getAttribute("role")))return Result.forbidden();
        return Result.success(mapper.selectPage(new Page<>(page,size),new LambdaQueryWrapper<Comment>().orderByAsc(Comment::getStatus).orderByDesc(Comment::getCreateTime)));
    }

    @ApiOperation("新增")
    @PostMapping("/add")
    public Result<?> add(@RequestBody Comment obj,HttpServletRequest request) {
        obj.setUserId((Long)request.getAttribute("userId"));obj.setStatus(0);obj.setCreateTime(LocalDateTime.now());
        mapper.insert(obj); return Result.success(obj);
    }

    @ApiOperation("修改")
    @PutMapping("/update")
    public Result<?> update(@RequestBody Comment obj) {
        mapper.updateById(obj); return Result.success();
    }

    @ApiOperation("删除")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id) {
        mapper.deleteById(id); return Result.success();
    }
}
