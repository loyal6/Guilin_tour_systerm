package com.guilin.tourism.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.Ticket;
import com.guilin.tourism.mapper.TicketMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import com.guilin.tourism.util.PageRequestUtil;

@Api(tags = "TicketController")
@RestController
@RequestMapping("/api/ticket")
public class TicketController {

    @Resource private TicketMapper mapper;

    @ApiOperation("列表(分页)")
    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue="1") Integer page,
                          @RequestParam(defaultValue="10") Integer size) {
        PageRequestUtil.validate(page, size);
        page = Math.max(1, page);
        size = Math.min(100, Math.max(1, size));
        return Result.success(mapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Ticket>().eq(Ticket::getStatus, 1)
                        .orderByAsc(Ticket::getSpotId).orderByAsc(Ticket::getId)));
    }

    @ApiOperation("详情")
    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id) {
        return Result.success(mapper.selectById(id));
    }

    @ApiOperation("新增")
    @PostMapping("/add")
    public Result<?> add(@RequestBody Ticket obj) {
        mapper.insert(obj); return Result.success(obj);
    }

    @ApiOperation("修改")
    @PutMapping("/update")
    public Result<?> update(@RequestBody Ticket obj) {
        mapper.updateById(obj); return Result.success();
    }

    @ApiOperation("删除")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id) {
        mapper.deleteById(id); return Result.success();
    }
}
