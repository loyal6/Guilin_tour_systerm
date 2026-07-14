package com.guilin.tourism.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.TripSchedule;
import com.guilin.tourism.entity.RoutePlan;
import com.guilin.tourism.mapper.RoutePlanMapper;
import com.guilin.tourism.mapper.TripScheduleMapper;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/schedule")
public class ScheduleController {

    @Resource
    private TripScheduleMapper mapper;

    @Resource
    private RoutePlanMapper routePlanMapper;

    @GetMapping("/my-list")
    public Result<?> list(@RequestParam(required = false) Long planId,
                          HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(mapper.selectList(
                new LambdaQueryWrapper<TripSchedule>()
                        .eq(TripSchedule::getUserId, userId)
                        .eq(planId != null, TripSchedule::getPlanId, planId)
                        .orderByAsc(TripSchedule::getScheduleDate)
                        .orderByAsc(TripSchedule::getStartTime)));
    }

    @PostMapping("/save")
    public Result<?> save(@RequestBody TripSchedule schedule,
                          HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (schedule.getPlanId() != null && !ownsPlan(schedule.getPlanId(), userId)) {
            return Result.forbidden();
        }
        if (schedule.getStartTime() != null && schedule.getEndTime() != null &&
                !schedule.getEndTime().isAfter(schedule.getStartTime())) {
            return Result.error(400, "结束时间必须晚于开始时间，日程不能跨越午夜");
        }
        schedule.setUserId(userId);
        if (schedule.getStatus() == null) schedule.setStatus("planned");
        if (schedule.getId() == null) {
            mapper.insert(schedule);
        } else {
            TripSchedule old = mapper.selectById(schedule.getId());
            if (old == null || !userId.equals(old.getUserId())) return Result.forbidden();
            mapper.updateById(schedule);
        }
        return Result.success(schedule);
    }

    /**
     * 重新生成指定行程前，仅清理系统生成的内容；已支付门票、酒店订单
     * 通过 referenceId 识别并保留，避免网络中断留下半份日程或重复生成。
     */
    @DeleteMapping("/plan/{planId}/generated")
    @Transactional
    public Result<?> clearGenerated(@PathVariable Long planId,
                                    HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (!ownsPlan(planId, userId)) return Result.forbidden();
        int deleted = mapper.delete(
                new LambdaQueryWrapper<TripSchedule>()
                        .eq(TripSchedule::getUserId, userId)
                        .eq(TripSchedule::getPlanId, planId)
                        .isNull(TripSchedule::getReferenceId));
        return Result.success(deleted);
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        TripSchedule schedule = mapper.selectById(id);
        if (schedule == null || !userId.equals(schedule.getUserId())) return Result.forbidden();
        mapper.deleteById(id);
        return Result.success();
    }

    private boolean ownsPlan(Long planId, Long userId) {
        RoutePlan plan = routePlanMapper.selectById(planId);
        return plan != null && userId.equals(plan.getUserId());
    }
}
