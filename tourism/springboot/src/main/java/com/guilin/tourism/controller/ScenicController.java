package com.guilin.tourism.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.ScenicSpot;
import com.guilin.tourism.service.UserService;
import com.baomidou.mybatisplus.extension.service.IService;
import com.guilin.tourism.mapper.ScenicSpotMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;

@Api(tags = "景点接口")
@RestController
@RequestMapping("/api/scenic")
public class ScenicController {

    @Resource private ScenicSpotMapper scenicSpotMapper;

    @ApiOperation("景点列表(分页)")
    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue="1") Integer page,
                          @RequestParam(defaultValue="10") Integer size,
                          @RequestParam(required=false) Long categoryId,
                          @RequestParam(required=false) String keyword,
                          @RequestParam(required=false) String city) {
        LambdaQueryWrapper<ScenicSpot> qw = new LambdaQueryWrapper<ScenicSpot>()
                .eq(ScenicSpot::getStatus, 1)
                .eq(categoryId != null, ScenicSpot::getCategoryId, categoryId)
                .eq(StringUtils.hasText(city), ScenicSpot::getCity, city)
                .and(StringUtils.hasText(keyword), w -> w
                    .like(ScenicSpot::getName, keyword)
                    .or().like(ScenicSpot::getAddress, keyword)
                    .or().like(ScenicSpot::getDescription, keyword))
                .orderByDesc(ScenicSpot::getViewCount);
        Page<ScenicSpot> p = scenicSpotMapper.selectPage(new Page<>(page, size), qw);
        return Result.success(p);
    }

    @ApiOperation("景点详情")
    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id) {
        ScenicSpot spot = scenicSpotMapper.selectById(id);
        if (spot == null) return Result.error("景点不存在");
        spot.setViewCount(spot.getViewCount() + 1);
        scenicSpotMapper.updateById(spot);
        return Result.success(spot);
    }

    @ApiOperation("新增景点(管理员)")
    @PostMapping("/add")
    public Result<?> add(@RequestBody ScenicSpot spot) {
        scenicSpotMapper.insert(spot); return Result.success();
    }

    @ApiOperation("编辑景点(管理员)")
    @PutMapping("/update")
    public Result<?> update(@RequestBody ScenicSpot spot) {
        scenicSpotMapper.updateById(spot); return Result.success();
    }

    @ApiOperation("删除景点(管理员)")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id) {
        scenicSpotMapper.deleteById(id); return Result.success();
    }
}
