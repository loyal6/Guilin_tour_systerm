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
import com.guilin.tourism.util.InputSanitizer;
import com.guilin.tourism.util.PageRequestUtil;
import com.guilin.tourism.exception.BusinessException;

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
        PageRequestUtil.validate(page, size);
        targetType = InputSanitizer.plainText(targetType, "评价类型", 30);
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
        PageRequestUtil.validate(page, size);
        String role = (String) request.getAttribute("role");
        if(!"admin".equals(role))return Result.forbidden();
        return Result.success(mapper.selectPage(new Page<>(page,size),new LambdaQueryWrapper<Comment>().orderByAsc(Comment::getStatus).orderByDesc(Comment::getCreateTime)));
    }

    @GetMapping("/my-list")
    public Result<?> myList(@RequestParam(defaultValue="1") Integer page,
                            @RequestParam(defaultValue="20") Integer size,
                            HttpServletRequest request) {
        PageRequestUtil.validate(page, size);
        return Result.success(mapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getUserId, (Long) request.getAttribute("userId"))
                        .orderByDesc(Comment::getCreateTime)));
    }

    @ApiOperation("新增")
    @PostMapping("/add")
    public Result<?> add(@RequestBody Comment obj,HttpServletRequest request) {
        obj.setContent(InputSanitizer.plainText(obj.getContent(), "评价内容", 1000));
        if (obj.getContent() == null || obj.getContent().isEmpty())
            throw new BusinessException(400, "评价内容不能为空");
        if (obj.getRating() == null || obj.getRating() < 1 || obj.getRating() > 5)
            throw new BusinessException(400, "评分必须在1到5之间");
        obj.setTargetType(InputSanitizer.plainText(obj.getTargetType(), "评价类型", 30));
        if (obj.getTargetId() == null || obj.getTargetType() == null || obj.getTargetType().isEmpty())
            throw new BusinessException(400, "评价对象不能为空");
        obj.setUserId((Long)request.getAttribute("userId"));obj.setStatus(0);obj.setCreateTime(LocalDateTime.now());
        mapper.insert(obj); return Result.success(obj);
    }

    @ApiOperation("修改")
    @PutMapping("/update")
    public Result<?> update(@RequestBody Comment obj) {
        if (obj.getId() == null || obj.getStatus() == null || obj.getStatus() < 0 || obj.getStatus() > 2)
            throw new BusinessException(400, "审核参数不正确");
        Comment existing = mapper.selectById(obj.getId());
        if (existing == null) throw new BusinessException(404, "评价不存在");
        existing.setStatus(obj.getStatus());
        mapper.updateById(existing); return Result.success();
    }

    @PutMapping("/my-update")
    public Result<?> updateRejected(@RequestBody Comment obj, HttpServletRequest request) {
        if (obj.getId() == null) throw new BusinessException(400, "评价编号不能为空");
        Comment existing = mapper.selectById(obj.getId());
        Long userId = (Long) request.getAttribute("userId");
        if (existing == null || !userId.equals(existing.getUserId())) return Result.forbidden();
        if (!Integer.valueOf(2).equals(existing.getStatus()))
            throw new BusinessException(400, "只有已驳回的评价可以修改");
        String content = InputSanitizer.plainText(obj.getContent(), "评价内容", 1000);
        if (content == null || content.isEmpty())
            throw new BusinessException(400, "评价内容不能为空");
        if (obj.getRating() == null || obj.getRating() < 1 || obj.getRating() > 5)
            throw new BusinessException(400, "评分必须在1到5之间");
        existing.setContent(content);
        existing.setRating(obj.getRating());
        existing.setStatus(0);
        mapper.updateById(existing);
        return Result.success(existing);
    }

    @ApiOperation("删除")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id) {
        mapper.deleteById(id); return Result.success();
    }
}
