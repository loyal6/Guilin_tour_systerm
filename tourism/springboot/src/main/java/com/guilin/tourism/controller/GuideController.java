package com.guilin.tourism.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.TravelGuide;
import com.guilin.tourism.mapper.TravelGuideMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.concurrent.ThreadLocalRandom;

@Api(tags = "GuideController")
@RestController
@RequestMapping("/api/guide")
public class GuideController {

    @Resource private TravelGuideMapper mapper;
    @Resource private JdbcTemplate jdbc;

    @ApiOperation("列表(分页)")
    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue="1") Integer page,
                          @RequestParam(defaultValue="10") Integer size) {
        return Result.success(mapper.selectPage(new Page<>(page, size), null));
    }

    @ApiOperation("详情")
    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id) {
        jdbc.update("update travel_guide set view_count=coalesce(view_count,?)+1 where id=?",ThreadLocalRandom.current().nextInt(1000,2501),id);
        return Result.success(mapper.selectById(id));
    }

    @GetMapping("/my-list")
    public Result<?> myList(@RequestParam(defaultValue="1") Integer page,@RequestParam(defaultValue="10") Integer size,HttpServletRequest request){
        return Result.success(mapper.selectPage(new Page<>(page,size),new LambdaQueryWrapper<TravelGuide>().eq(TravelGuide::getUserId,(Long)request.getAttribute("userId")).orderByDesc(TravelGuide::getCreateTime)));
    }

    @ApiOperation("新增")
    @PostMapping("/add")
    public Result<?> add(@RequestBody TravelGuide obj, HttpServletRequest request) {
        obj.setUserId((Long)request.getAttribute("userId")); if(obj.getStatus()==null)obj.setStatus(1); if(obj.getViewCount()==null)obj.setViewCount(ThreadLocalRandom.current().nextInt(1000,2501));
        mapper.insert(obj); return Result.success(obj);
    }

    @ApiOperation("修改")
    @PutMapping("/update")
    public Result<?> update(@RequestBody TravelGuide obj, HttpServletRequest request) {
        TravelGuide old=mapper.selectById(obj.getId()); Long uid=(Long)request.getAttribute("userId"); String role=(String)request.getAttribute("role");
        if(old==null||(!"admin".equals(role)&&!uid.equals(old.getUserId())))return Result.forbidden();
        mapper.updateById(obj); return Result.success();
    }

    @ApiOperation("删除")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id, HttpServletRequest request) {
        TravelGuide old=mapper.selectById(id); Long uid=(Long)request.getAttribute("userId"); String role=(String)request.getAttribute("role");
        if(old==null||(!"admin".equals(role)&&!uid.equals(old.getUserId())))return Result.forbidden();
        mapper.deleteById(id); return Result.success();
    }
}
