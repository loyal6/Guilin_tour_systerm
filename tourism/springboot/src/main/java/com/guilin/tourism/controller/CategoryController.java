package com.guilin.tourism.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.Category;
import com.guilin.tourism.mapper.CategoryMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import com.guilin.tourism.util.PageRequestUtil;

@Api(tags = "CategoryController")
@RestController
@RequestMapping("/api/category")
public class CategoryController {

    @Resource private CategoryMapper mapper;

    @ApiOperation("列表(分页)")
    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue="1") Integer page,
                          @RequestParam(defaultValue="10") Integer size) {
        PageRequestUtil.validate(page, size);
        return Result.success(mapper.selectPage(new Page<>(page, size), null));
    }

    @ApiOperation("详情")
    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id) {
        return Result.success(mapper.selectById(id));
    }

    @ApiOperation("新增")
    @PostMapping("/add")
    public Result<?> add(@RequestBody Category obj) {
        mapper.insert(obj); return Result.success(obj);
    }

    @ApiOperation("修改")
    @PutMapping("/update")
    public Result<?> update(@RequestBody Category obj) {
        mapper.updateById(obj); return Result.success();
    }

    @ApiOperation("删除")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id) {
        mapper.deleteById(id); return Result.success();
    }
}
