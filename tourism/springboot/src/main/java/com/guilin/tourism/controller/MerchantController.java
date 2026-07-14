package com.guilin.tourism.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.Hotel;
import com.guilin.tourism.entity.HotelOrder;
import com.guilin.tourism.entity.HotelRoom;
import com.guilin.tourism.entity.MapPlace;
import com.guilin.tourism.mapper.HotelMapper;
import com.guilin.tourism.mapper.HotelOrderMapper;
import com.guilin.tourism.mapper.HotelRoomMapper;
import com.guilin.tourism.mapper.MapPlaceMapper;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 商家工作台。
 *
 * 所有查询和写操作都从 JWT 中读取 merchantId，并再次校验酒店归属。
 * 前端传入的 merchantId 永远不会被信任，避免商家通过篡改请求访问其他酒店。
 */
@RestController
@RequestMapping("/api/merchant")
public class MerchantController {

    @Resource private HotelMapper hotelMapper;
    @Resource private HotelRoomMapper roomMapper;
    @Resource private HotelOrderMapper orderMapper;
    @Resource private MapPlaceMapper mapPlaceMapper;

    private Long merchant(HttpServletRequest request) {
        if (!"merchant".equals(request.getAttribute("role")) || request.getAttribute("userId") == null) {
            throw new IllegalStateException("仅商家账号可以访问商家工作台");
        }
        return (Long) request.getAttribute("userId");
    }

    private Hotel ownedHotel(Long hotelId, Long merchantId) {
        if (hotelId == null) return null;
        Hotel hotel = hotelMapper.selectById(hotelId);
        return hotel != null && merchantId.equals(hotel.getMerchantId()) ? hotel : null;
    }

    private List<Hotel> ownedHotels(Long merchantId) {
        return hotelMapper.selectList(new LambdaQueryWrapper<Hotel>()
                .eq(Hotel::getMerchantId, merchantId)
                .orderByAsc(Hotel::getId));
    }

    @GetMapping("/overview")
    public Result<?> overview(HttpServletRequest request) {
        Long merchantId = merchant(request);
        List<Hotel> hotels = ownedHotels(merchantId);
        List<Long> hotelIds = hotels.stream().map(Hotel::getId).collect(Collectors.toList());
        List<HotelRoom> rooms = hotelIds.isEmpty() ? Collections.emptyList()
                : roomMapper.selectList(new LambdaQueryWrapper<HotelRoom>()
                    .eq(HotelRoom::getMerchantId, merchantId)
                    .in(HotelRoom::getHotelId, hotelIds));
        List<HotelOrder> orders = hotelIds.isEmpty() ? Collections.emptyList()
                : orderMapper.selectList(new LambdaQueryWrapper<HotelOrder>()
                    .eq(HotelOrder::getMerchantId, merchantId)
                    .in(HotelOrder::getHotelId, hotelIds));

        int availableStock = rooms.stream()
                .filter(room -> Integer.valueOf(1).equals(room.getStatus()))
                .mapToInt(room -> Optional.ofNullable(room.getStock()).orElse(0)).sum();
        long pendingOrders = orders.stream()
                .filter(order -> Arrays.asList("pending", "paid").contains(order.getStatus())).count();
        BigDecimal revenue = orders.stream()
                .filter(order -> Arrays.asList("paid", "confirmed", "completed").contains(order.getStatus()))
                .map(HotelOrder::getTotalAmount).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (String status : Arrays.asList("pending", "paid", "confirmed", "completed", "cancelled")) {
            statusCounts.put(status, orders.stream().filter(order -> status.equals(order.getStatus())).count());
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("hotelCount", hotels.size());
        data.put("roomTypeCount", rooms.size());
        data.put("availableStock", availableStock);
        data.put("pendingOrders", pendingOrders);
        data.put("totalOrders", orders.size());
        data.put("revenue", revenue);
        data.put("statusCounts", statusCounts);
        data.put("hotel", hotels.isEmpty() ? null : hotels.get(0));
        return Result.success(data);
    }

    @GetMapping("/hotels")
    public Result<?> hotels(HttpServletRequest request) {
        return Result.success(ownedHotels(merchant(request)));
    }

    /** 商家只能维护管理员已分配给自己的酒店，不能自行创建或改变归属。 */
    @PostMapping("/hotel")
    @Transactional
    public Result<?> saveHotel(@RequestBody Hotel input, HttpServletRequest request) {
        Long merchantId = merchant(request);
        if (input.getId() == null) return Result.error(400, "请联系管理员分配酒店，商家不能自行新增酒店");
        Hotel hotel = ownedHotel(input.getId(), merchantId);
        if (hotel == null) return Result.forbidden();
        if (!StringUtils.hasText(input.getName())) return Result.error(400, "酒店名称不能为空");
        Long duplicateName = hotelMapper.selectCount(new LambdaQueryWrapper<Hotel>()
                .eq(Hotel::getName, input.getName().trim())
                .ne(Hotel::getId, hotel.getId()));
        if (duplicateName > 0) return Result.error(409, "该酒店名称已被其他酒店使用");
        if (input.getPriceMin() != null && input.getPriceMin().signum() < 0) return Result.error(400, "最低价不能小于0");
        if (input.getPriceMax() != null && input.getPriceMax().signum() < 0) return Result.error(400, "最高价不能小于0");
        if (input.getPriceMin() != null && input.getPriceMax() != null
                && input.getPriceMin().compareTo(input.getPriceMax()) > 0) {
            return Result.error(400, "最低价不能高于最高价");
        }

        hotel.setName(input.getName().trim());
        hotel.setType(input.getType());
        hotel.setProvince(input.getProvince());
        hotel.setCity(input.getCity());
        hotel.setAddress(input.getAddress());
        hotel.setLongitude(input.getLongitude());
        hotel.setLatitude(input.getLatitude());
        hotel.setCover(input.getCover());
        hotel.setPriceMin(input.getPriceMin());
        hotel.setPriceMax(input.getPriceMax());
        hotel.setDescription(input.getDescription());
        hotel.setFacilities(input.getFacilities());
        if (Integer.valueOf(0).equals(input.getStatus()) || Integer.valueOf(1).equals(input.getStatus())) {
            hotel.setStatus(input.getStatus());
        }
        hotel.setUpdateTime(LocalDateTime.now());
        hotelMapper.updateById(hotel);
        // 路线规划以 map_place 为地图坐标真源；商家可同步展示内容，
        // 但不能绕过真实性校验直接改写地图点位坐标。
        mapPlaceMapper.update(null, new LambdaUpdateWrapper<MapPlace>()
                .eq(MapPlace::getCategory, "hotel")
                .eq(MapPlace::getSourceId, hotel.getId())
                .set(MapPlace::getName, hotel.getName())
                .set(MapPlace::getAddress, hotel.getAddress())
                .set(MapPlace::getDescription, hotel.getDescription())
                .set(MapPlace::getCover, hotel.getCover()));
        return Result.success(hotel);
    }

    @GetMapping("/rooms")
    public Result<?> rooms(@RequestParam Long hotelId, HttpServletRequest request) {
        Long merchantId = merchant(request);
        if (ownedHotel(hotelId, merchantId) == null) return Result.forbidden();
        return Result.success(roomMapper.selectList(new LambdaQueryWrapper<HotelRoom>()
                .eq(HotelRoom::getMerchantId, merchantId)
                .eq(HotelRoom::getHotelId, hotelId)
                .orderByAsc(HotelRoom::getId)));
    }

    @PostMapping("/room")
    @Transactional
    public Result<?> saveRoom(@RequestBody HotelRoom input, HttpServletRequest request) {
        Long merchantId = merchant(request);
        if (!StringUtils.hasText(input.getRoomName())) return Result.error(400, "房型名称不能为空");
        if (input.getPrice() == null || input.getPrice().signum() < 0) return Result.error(400, "请输入正确的房价");
        if (input.getStock() == null || input.getStock() < 0) return Result.error(400, "库存不能小于0");

        HotelRoom room;
        if (input.getId() == null) {
            if (ownedHotel(input.getHotelId(), merchantId) == null) return Result.forbidden();
            room = new HotelRoom();
            room.setHotelId(input.getHotelId());
            room.setMerchantId(merchantId);
            room.setCreateTime(LocalDateTime.now());
        } else {
            room = roomMapper.selectById(input.getId());
            if (room == null || !merchantId.equals(room.getMerchantId())
                    || ownedHotel(room.getHotelId(), merchantId) == null) return Result.forbidden();
        }
        room.setRoomName(input.getRoomName().trim());
        room.setBedType(input.getBedType());
        room.setPrice(input.getPrice());
        room.setStock(input.getStock());
        room.setBreakfast(Integer.valueOf(1).equals(input.getBreakfast()) ? 1 : 0);
        room.setStatus(Integer.valueOf(0).equals(input.getStatus()) ? 0 : 1);
        room.setCover(input.getCover());
        room.setUpdateTime(LocalDateTime.now());
        if (room.getId() == null) roomMapper.insert(room); else roomMapper.updateById(room);
        syncHotelInventory(room.getHotelId());
        return Result.success(room);
    }

    @DeleteMapping("/room/{id}")
    @Transactional
    public Result<?> deleteRoom(@PathVariable Long id, HttpServletRequest request) {
        Long merchantId = merchant(request);
        HotelRoom room = roomMapper.selectById(id);
        if (room == null || !merchantId.equals(room.getMerchantId())
                || ownedHotel(room.getHotelId(), merchantId) == null) return Result.forbidden();
        Long activeOrders = orderMapper.selectCount(new LambdaQueryWrapper<HotelOrder>()
                .eq(HotelOrder::getRoomId, id)
                .in(HotelOrder::getStatus, Arrays.asList("pending", "paid", "confirmed")));
        if (activeOrders > 0) return Result.error(409, "该房型存在进行中的订单，请先处理订单后再删除");
        roomMapper.deleteById(id);
        syncHotelInventory(room.getHotelId());
        return Result.success();
    }

    @GetMapping("/orders")
    public Result<?> orders(@RequestParam(defaultValue = "1") Integer page,
                            @RequestParam(defaultValue = "20") Integer size,
                            @RequestParam(required = false) String status,
                            HttpServletRequest request) {
        Long merchantId = merchant(request);
        page = Math.max(1, page);
        size = Math.min(100, Math.max(1, size));
        List<Long> hotelIds = ownedHotels(merchantId).stream().map(Hotel::getId).collect(Collectors.toList());
        if (hotelIds.isEmpty()) return Result.success(new Page<HotelOrder>(page, size));
        LambdaQueryWrapper<HotelOrder> query = new LambdaQueryWrapper<HotelOrder>()
                .eq(HotelOrder::getMerchantId, merchantId)
                .in(HotelOrder::getHotelId, hotelIds)
                .eq(StringUtils.hasText(status), HotelOrder::getStatus, status)
                .orderByDesc(HotelOrder::getCreateTime);
        return Result.success(orderMapper.selectPage(new Page<>(page, size), query));
    }

    /** 订单只允许修改状态，客户端提交的金额、酒店、房型和 merchantId 均会被忽略。 */
    @PutMapping("/order")
    public Result<?> updateOrder(@RequestBody HotelOrder input, HttpServletRequest request) {
        Long merchantId = merchant(request);
        HotelOrder order = input.getId() == null ? null : orderMapper.selectById(input.getId());
        if (order == null || !merchantId.equals(order.getMerchantId())
                || ownedHotel(order.getHotelId(), merchantId) == null) return Result.forbidden();
        if (!StringUtils.hasText(input.getStatus())) return Result.error(400, "请选择订单状态");
        String next = input.getStatus();
        if (next.equals(order.getStatus())) return Result.success(order);
        if (!canTransit(order.getStatus(), next)) return Result.error(409, "订单状态不能从“" + order.getStatus() + "”变更为“" + next + "”");
        order.setStatus(next);
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
        return Result.success(order);
    }

    @DeleteMapping("/order/{id}")
    public Result<?> deleteOrder(@PathVariable Long id, HttpServletRequest request) {
        Long merchantId = merchant(request);
        HotelOrder order = orderMapper.selectById(id);
        if (order == null || !merchantId.equals(order.getMerchantId())
                || ownedHotel(order.getHotelId(), merchantId) == null) return Result.forbidden();
        if (!Arrays.asList("completed", "cancelled").contains(order.getStatus())) {
            return Result.error(409, "仅已完成或已取消的订单可以删除");
        }
        orderMapper.deleteById(id);
        return Result.success();
    }

    private boolean canTransit(String current, String next) {
        if ("pending".equals(current)) return "cancelled".equals(next);
        if ("paid".equals(current)) return Arrays.asList("confirmed", "cancelled").contains(next);
        if ("confirmed".equals(current)) return Arrays.asList("completed", "cancelled").contains(next);
        return false;
    }

    private void syncHotelInventory(Long hotelId) {
        List<HotelRoom> activeRooms = roomMapper.selectList(new LambdaQueryWrapper<HotelRoom>()
                .eq(HotelRoom::getHotelId, hotelId).eq(HotelRoom::getStatus, 1));
        Hotel hotel = hotelMapper.selectById(hotelId);
        if (hotel == null) return;
        hotel.setRoomCount(activeRooms.stream().mapToInt(room -> Optional.ofNullable(room.getStock()).orElse(0)).sum());
        hotel.setPriceMin(activeRooms.stream().map(HotelRoom::getPrice).filter(Objects::nonNull).min(BigDecimal::compareTo).orElse(BigDecimal.ZERO));
        hotel.setPriceMax(activeRooms.stream().map(HotelRoom::getPrice).filter(Objects::nonNull).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO));
        hotel.setUpdateTime(LocalDateTime.now());
        hotelMapper.updateById(hotel);
    }
}
