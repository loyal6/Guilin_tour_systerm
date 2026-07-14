package com.guilin.tourism.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.Hotel;
import com.guilin.tourism.entity.HotelOrder;
import com.guilin.tourism.entity.HotelRoom;
import com.guilin.tourism.entity.RoutePlan;
import com.guilin.tourism.entity.TripSchedule;
import com.guilin.tourism.mapper.HotelMapper;
import com.guilin.tourism.mapper.HotelOrderMapper;
import com.guilin.tourism.mapper.HotelRoomMapper;
import com.guilin.tourism.mapper.RoutePlanMapper;
import com.guilin.tourism.mapper.TripScheduleMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

@Api(tags = "酒店与住宿预订")
@RestController
@RequestMapping("/api/hotel")
public class HotelController {

    @Resource private HotelMapper mapper;
    @Resource private HotelRoomMapper roomMapper;
    @Resource private HotelOrderMapper orderMapper;
    @Resource private TripScheduleMapper scheduleMapper;
    @Resource private RoutePlanMapper routePlanMapper;

    @ApiOperation("酒店列表")
    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue = "1") Integer page,
                          @RequestParam(defaultValue = "10") Integer size) {
        page = Math.max(1, page);
        size = Math.min(100, Math.max(1, size));
        return Result.success(mapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Hotel>().eq(Hotel::getStatus, 1)
                        .orderByDesc(Hotel::getRating).orderByAsc(Hotel::getId)));
    }

    @ApiOperation("酒店详情")
    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id) {
        Hotel hotel = mapper.selectById(id);
        return hotel == null ? Result.error(404, "酒店不存在") : Result.success(hotel);
    }

    @GetMapping("/rooms/{hotelId}")
    public Result<?> rooms(@PathVariable Long hotelId) {
        Hotel hotel = mapper.selectById(hotelId);
        if (hotel == null || !Integer.valueOf(1).equals(hotel.getStatus())) return Result.error(404, "酒店不存在或已下架");
        return Result.success(roomMapper.selectList(new LambdaQueryWrapper<HotelRoom>()
                .eq(HotelRoom::getHotelId, hotelId)
                .eq(HotelRoom::getStatus, 1)
                .gt(HotelRoom::getStock, 0)
                .orderByAsc(HotelRoom::getPrice)));
    }

    @PostMapping("/book")
    @Transactional
    public Result<?> book(@RequestBody HotelOrder input, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null) return Result.unauthorized();
        if (input.getPlanId() != null && !ownsPlan(input.getPlanId(), userId)) return Result.forbidden();
        int quantity = input.getQuantity() == null ? 1 : input.getQuantity();
        if (quantity < 1 || quantity > 10) return Result.error(400, "每次最多预订10间客房");
        if (input.getCheckIn() == null || input.getCheckOut() == null
                || !input.getCheckOut().isAfter(input.getCheckIn())) {
            return Result.error(400, "请选择正确的入住和离店日期");
        }
        if (input.getCheckIn().isBefore(LocalDate.now())) return Result.error(400, "入住日期不能早于今天");
        if (!StringUtils.hasText(input.getGuestName()) || !StringUtils.hasText(input.getGuestPhone())) {
            return Result.error(400, "请填写入住人姓名和联系电话");
        }
        if (!input.getGuestPhone().trim().matches("^[0-9+\\-\\s]{6,20}$")) {
            return Result.error(400, "请填写有效联系电话");
        }

        Hotel hotel = mapper.selectById(input.getHotelId());
        HotelRoom room = roomMapper.selectById(input.getRoomId());
        if (hotel == null || room == null || !Integer.valueOf(1).equals(hotel.getStatus())
                || !Integer.valueOf(1).equals(room.getStatus())) return Result.error(404, "酒店或房型不存在");
        if (!hotel.getId().equals(room.getHotelId())) return Result.error(400, "房型与酒店不匹配");
        if (hotel.getMerchantId() == null || !hotel.getMerchantId().equals(room.getMerchantId())) {
            return Result.error(409, "酒店商家归属异常，请联系平台处理");
        }

        int updated = roomMapper.update(null, new LambdaUpdateWrapper<HotelRoom>()
                .eq(HotelRoom::getId, room.getId())
                .eq(HotelRoom::getHotelId, hotel.getId())
                .eq(HotelRoom::getMerchantId, hotel.getMerchantId())
                .eq(HotelRoom::getStatus, 1)
                .ge(HotelRoom::getStock, quantity)
                .setSql("stock = stock - " + quantity));
        if (updated != 1) return Result.error(409, "房型库存不足，请刷新后重试");

        int nights = (int) ChronoUnit.DAYS.between(input.getCheckIn(), input.getCheckOut());
        HotelOrder order = new HotelOrder();
        order.setUserId(userId);
        order.setPlanId(input.getPlanId());
        order.setMerchantId(hotel.getMerchantId());
        order.setHotelId(hotel.getId());
        order.setRoomId(room.getId());
        order.setOrderNo("HT" + System.currentTimeMillis());
        order.setHotelName(hotel.getName());
        order.setRoomName(room.getRoomName());
        order.setGuestName(input.getGuestName().trim());
        order.setGuestPhone(input.getGuestPhone().trim());
        order.setCheckIn(input.getCheckIn());
        order.setCheckOut(input.getCheckOut());
        order.setNights(nights);
        order.setQuantity(quantity);
        order.setStatus("pending");
        order.setTotalAmount(room.getPrice().multiply(BigDecimal.valueOf((long) nights * quantity)));
        order.setCreateTime(LocalDateTime.now());
        orderMapper.insert(order);
        return Result.success(order);
    }

    @GetMapping("/my-orders")
    public Result<?> myOrders(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(orderMapper.selectList(new LambdaQueryWrapper<HotelOrder>()
                .eq(HotelOrder::getUserId, userId)
                .orderByDesc(HotelOrder::getCreateTime)));
    }

    @PostMapping("/pay/{id}")
    @Transactional
    public Result<?> pay(@PathVariable Long id,
                         @RequestParam(required = false) Long planId,
                         HttpServletRequest request) {
        HotelOrder order = orderMapper.selectById(id);
        Long userId = (Long) request.getAttribute("userId");
        if (order == null) return Result.error(404, "酒店订单不存在");
        if (!userId.equals(order.getUserId())) return Result.forbidden();
        Long effectivePlanId = planId != null ? planId : order.getPlanId();
        if (effectivePlanId != null && !ownsPlan(effectivePlanId, userId)) return Result.forbidden();
        if (!"pending".equals(order.getStatus())) return Result.error(409, "订单当前状态不能支付");
        if (order.getCreateTime() != null && order.getCreateTime().plusMinutes(15).isBefore(LocalDateTime.now())) {
            int cancelled = orderMapper.update(null, new LambdaUpdateWrapper<HotelOrder>()
                    .eq(HotelOrder::getId, id)
                    .eq(HotelOrder::getUserId, userId)
                    .eq(HotelOrder::getStatus, "pending")
                    .set(HotelOrder::getStatus, "cancelled")
                    .set(HotelOrder::getUpdateTime, LocalDateTime.now()));
            if (cancelled != 1) return Result.error(409, "订单状态已变化，请刷新后重试");
            return Result.error(409, "订单已超过15分钟，系统已自动取消并返还库存");
        }
        LambdaUpdateWrapper<HotelOrder> payment = new LambdaUpdateWrapper<HotelOrder>()
                .eq(HotelOrder::getId, id)
                .eq(HotelOrder::getUserId, userId)
                .eq(HotelOrder::getStatus, "pending")
                .set(HotelOrder::getStatus, "paid")
                .set(HotelOrder::getUpdateTime, LocalDateTime.now());
        if (effectivePlanId != null) payment.set(HotelOrder::getPlanId, effectivePlanId);
        if (orderMapper.update(null, payment) != 1) {
            return Result.error(409, "订单状态已变化，请刷新后重试");
        }
        order = orderMapper.selectById(id);
        addHotelSchedule(order, userId, effectivePlanId);
        return Result.success(order);
    }

    @PutMapping("/cancel/{id}")
    @Transactional
    public Result<?> cancel(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        int cancelled = orderMapper.update(null, new LambdaUpdateWrapper<HotelOrder>()
                .eq(HotelOrder::getId, id)
                .eq(HotelOrder::getUserId, userId)
                .eq(HotelOrder::getStatus, "pending")
                .set(HotelOrder::getStatus, "cancelled")
                .set(HotelOrder::getUpdateTime, LocalDateTime.now()));
        if (cancelled != 1) return Result.error(409, "仅本人待支付的酒店订单可以取消");
        return Result.success();
    }

    private void addHotelSchedule(HotelOrder order, Long userId, Long planId) {
        LocalDate night = order.getCheckIn();
        int nightIndex = 1;
        while (night != null && order.getCheckOut() != null && night.isBefore(order.getCheckOut())) {
            Long count = scheduleMapper.selectCount(new LambdaQueryWrapper<TripSchedule>()
                    .eq(TripSchedule::getUserId, userId)
                    .eq(TripSchedule::getScheduleType, "hotel")
                    .eq(TripSchedule::getReferenceId, order.getId())
                    .eq(TripSchedule::getScheduleDate, night));
            if (count == 0) {
                TripSchedule schedule = new TripSchedule();
                schedule.setUserId(userId);
                schedule.setPlanId(planId);
                schedule.setScheduleDate(night);
                schedule.setStartTime(LocalTime.of(19, 30));
                schedule.setEndTime(LocalTime.of(23, 0));
                schedule.setTitle(order.getHotelName() + " · " + order.getRoomName());
                schedule.setScheduleType("hotel");
                schedule.setReferenceId(order.getId());
                schedule.setLocation(order.getHotelName());
                schedule.setStatus("planned");
                schedule.setNotes("已支付住宿 · 第" + nightIndex + "晚 · 入住 " + order.getCheckIn()
                        + "，离店 " + order.getCheckOut() + "，共 " + order.getNights() + " 晚");
                schedule.setTravelAdvice(nightIndex == 1
                        ? "建议出发前确认酒店地址与入住人信息，14:00后办理入住，并保留模拟支付订单凭证。"
                        : "当晚住宿已包含在订单中，可按当天路线安排返店时间；如晚到请提前联系酒店。");
                scheduleMapper.insert(schedule);
            }
            night = night.plusDays(1);
            nightIndex++;
        }
    }

    private boolean ownsPlan(Long planId, Long userId) {
        RoutePlan plan = routePlanMapper.selectById(planId);
        return plan != null && userId.equals(plan.getUserId());
    }

    private boolean isAdmin(HttpServletRequest request) {
        return "admin".equals(request.getAttribute("role"));
    }

    @ApiOperation("管理员新增酒店")
    @PostMapping("/add")
    public Result<?> add(@RequestBody Hotel hotel, HttpServletRequest request) {
        if (!isAdmin(request)) return Result.forbidden();
        mapper.insert(hotel);
        return Result.success(hotel);
    }

    @ApiOperation("管理员修改酒店")
    @PutMapping("/update")
    public Result<?> update(@RequestBody Hotel hotel, HttpServletRequest request) {
        if (!isAdmin(request)) return Result.forbidden();
        mapper.updateById(hotel);
        return Result.success();
    }

    @ApiOperation("管理员删除酒店")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id, HttpServletRequest request) {
        if (!isAdmin(request)) return Result.forbidden();
        mapper.deleteById(id);
        return Result.success();
    }
}
