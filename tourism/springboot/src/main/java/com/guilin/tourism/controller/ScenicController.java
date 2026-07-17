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
import com.guilin.tourism.util.InputSanitizer;
import com.guilin.tourism.util.PageRequestUtil;
import com.guilin.tourism.exception.BusinessException;
import java.math.BigDecimal;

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
        PageRequestUtil.validate(page, size);
        final String safeKeyword = InputSanitizer.plainText(keyword, "搜索关键字", 100);
        final String safeCity = InputSanitizer.plainText(city, "城市", 50);
        LambdaQueryWrapper<ScenicSpot> qw = new LambdaQueryWrapper<ScenicSpot>()
                .eq(ScenicSpot::getStatus, 1)
                .eq(categoryId != null, ScenicSpot::getCategoryId, categoryId)
                .eq(StringUtils.hasText(safeCity), ScenicSpot::getCity, safeCity)
                .and(StringUtils.hasText(safeKeyword), w -> w
                    .like(ScenicSpot::getName, safeKeyword)
                    .or().like(ScenicSpot::getAddress, safeKeyword)
                    .or().like(ScenicSpot::getDescription, safeKeyword))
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
        validateSpot(spot);
        scenicSpotMapper.insert(spot); return Result.success();
    }

    @ApiOperation("编辑景点(管理员)")
    @PutMapping("/update")
    public Result<?> update(@RequestBody ScenicSpot spot) {
        if (spot.getId() == null) throw new BusinessException(400, "景点ID不能为空");
        validateSpot(spot);
        scenicSpotMapper.updateById(spot); return Result.success();
    }

    @ApiOperation("删除景点(管理员)")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id) {
        scenicSpotMapper.deleteById(id); return Result.success();
    }

    private void validateSpot(ScenicSpot spot) {
        spot.setName(InputSanitizer.plainText(spot.getName(), "景点名称", 100));
        if (!StringUtils.hasText(spot.getName())) throw new BusinessException(400, "景点名称不能为空");
        spot.setDescription(InputSanitizer.richText(spot.getDescription(), "景点描述", 5000));
        spot.setAddress(InputSanitizer.plainText(spot.getAddress(), "景点地址", 255));
        if (spot.getLongitude() != null && (spot.getLongitude().compareTo(new BigDecimal("-180")) < 0 ||
                spot.getLongitude().compareTo(new BigDecimal("180")) > 0))
            throw new BusinessException(400, "经度必须在-180到180之间");
        if (spot.getLatitude() != null && (spot.getLatitude().compareTo(new BigDecimal("-90")) < 0 ||
                spot.getLatitude().compareTo(new BigDecimal("90")) > 0))
            throw new BusinessException(400, "纬度必须在-90到90之间");
    }
}
