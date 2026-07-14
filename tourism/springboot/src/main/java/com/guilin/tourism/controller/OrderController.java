package com.guilin.tourism.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.TicketOrder;
import com.guilin.tourism.mapper.TicketOrderMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import com.guilin.tourism.entity.TripSchedule;
import com.guilin.tourism.mapper.TripScheduleMapper;
import com.guilin.tourism.mapper.TicketMapper;
import com.guilin.tourism.entity.Ticket;
import com.guilin.tourism.entity.RoutePlan;
import com.guilin.tourism.mapper.RoutePlanMapper;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;

import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Api(tags = "OrderController")
@RestController
@RequestMapping("/api/order")
public class OrderController {

    @Resource private TicketOrderMapper mapper;
    @Resource private TripScheduleMapper scheduleMapper;
    @Resource private TicketMapper ticketMapper;
    @Resource private RoutePlanMapper routePlanMapper;
    @Resource private JdbcTemplate jdbc;

    @PostMapping("/pay/{id}")
    @Transactional
    public Result<?> pay(@PathVariable Long id, HttpServletRequest request) {
        TicketOrder order = mapper.selectById(id);
        Long uid = (Long) request.getAttribute("userId");
        if (order == null) return Result.error(404, "订单不存在");
        if (uid == null || !uid.equals(order.getUserId())) return Result.forbidden();
        if (!"pending".equals(order.getStatus())) return Result.error(409, "订单当前状态不能支付");
        if (order.getCreateTime() != null && order.getCreateTime().plusMinutes(15).isBefore(LocalDateTime.now())) {
            // 库存由数据库触发器在 pending -> cancelled 时回补，此处不能再手工增加库存。
            int cancelled = mapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                    .eq(TicketOrder::getId, id)
                    .eq(TicketOrder::getUserId, uid)
                    .eq(TicketOrder::getStatus, "pending")
                    .set(TicketOrder::getStatus, "cancelled")
                    .set(TicketOrder::getUpdateTime, LocalDateTime.now()));
            if (cancelled != 1) return Result.error(409, "订单状态已变化，请刷新后重试");
            return Result.error(409, "订单已超过15分钟，系统已自动取消并返还库存");
        }

        Long planId = order.getPlanId();
        String rawPlanId = request.getParameter("planId");
        if (rawPlanId != null && !rawPlanId.trim().isEmpty()) {
            try {
                Long requestedPlanId = Long.valueOf(rawPlanId);
                if (!ownsPlan(requestedPlanId, uid)) return Result.forbidden();
                planId = requestedPlanId;
            } catch (NumberFormatException ignored) {
                return Result.error(400, "行程参数无效");
            }
        } else if (planId != null && !ownsPlan(planId, uid)) {
            // 防止历史异常数据把订单挂到其他用户的行程。
            return Result.forbidden();
        }

        LocalDateTime paidAt = LocalDateTime.now();
        LambdaUpdateWrapper<TicketOrder> paymentUpdate = new LambdaUpdateWrapper<TicketOrder>()
                .eq(TicketOrder::getId, id)
                .eq(TicketOrder::getUserId, uid)
                .eq(TicketOrder::getStatus, "pending")
                .set(TicketOrder::getStatus, "paid")
                .set(TicketOrder::getPaymentMethod, normalizePaymentMethod(request.getParameter("method")))
                .set(TicketOrder::getPayTime, paidAt)
                .set(TicketOrder::getUpdateTime, paidAt);
        if (planId != null) paymentUpdate.set(TicketOrder::getPlanId, planId);
        if (mapper.update(null, paymentUpdate) != 1) {
            return Result.error(409, "订单状态已变化，请刷新后重试");
        }
        order = mapper.selectById(id);
        Long count=scheduleMapper.selectCount(new LambdaQueryWrapper<TripSchedule>().eq(TripSchedule::getUserId,uid).eq(TripSchedule::getScheduleType,"ticket").eq(TripSchedule::getReferenceId,id));
        if(count==0){TripSchedule s=new TripSchedule();s.setUserId(uid);s.setPlanId(planId);s.setScheduleDate(order.getVisitDate());s.setStartTime(LocalTime.of(8,30));s.setEndTime(LocalTime.of(12,0));s.setTitle(order.getTicketName());s.setScheduleType("ticket");s.setReferenceId(id);s.setLocation(order.getTicketName());s.setStatus("planned");s.setTravelAdvice("建议提前30分钟到达景区入口，携带有效证件并预留交通时间。");scheduleMapper.insert(s);}
        return Result.success(order);
    }

    @ApiOperation("列表(分页)")
    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue="1") Integer page,
                          @RequestParam(defaultValue="10") Integer size,
                          HttpServletRequest request) {
        String role=(String)request.getAttribute("role"); Long userId=(Long)request.getAttribute("userId");
        LambdaQueryWrapper<TicketOrder> qw=new LambdaQueryWrapper<TicketOrder>().eq(!"admin".equals(role),TicketOrder::getUserId,userId).orderByDesc(TicketOrder::getCreateTime);
        return Result.success(mapper.selectPage(new Page<>(page, size), qw));
    }

    @ApiOperation("详情")
    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id, HttpServletRequest request) {
        TicketOrder order = mapper.selectById(id);
        if (order == null) return Result.error(404, "订单不存在");
        Long userId = (Long) request.getAttribute("userId");
        String role = (String) request.getAttribute("role");
        if (!"admin".equals(role) && (userId == null || !userId.equals(order.getUserId()))) {
            return Result.forbidden();
        }
        return Result.success(order);
    }

    @ApiOperation("新增")
    @PostMapping("/add")
    @Transactional
    public Result<?> add(@RequestBody TicketOrder obj, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null) return Result.unauthorized();
        if (obj == null || obj.getTicketId() == null || obj.getQuantity() == null
                || obj.getQuantity() < 1 || obj.getQuantity() > 20) {
            return Result.error(400, "门票或数量无效，每单最多预订20张");
        }
        if (obj.getVisitDate() == null || obj.getVisitDate().isBefore(LocalDate.now())) {
            return Result.error(400, "游览日期不能早于今天");
        }
        if (obj.getContactName() == null || obj.getContactName().trim().isEmpty()) {
            return Result.error(400, "请填写联系人姓名");
        }
        if (obj.getContactPhone() == null ||
                !obj.getContactPhone().trim().matches("^[0-9+\\-\\s]{6,20}$")) {
            return Result.error(400, "请填写有效联系电话");
        }

        Ticket ticket = ticketMapper.selectById(obj.getTicketId());
        if (ticket == null || !Integer.valueOf(1).equals(ticket.getStatus()) || ticket.getPrice() == null) {
            return Result.error(404, "门票不存在或已下架");
        }
        // 必须先验证行程归属，再执行原子扣库存，禁止借订单关联他人的行程。
        if (obj.getPlanId() != null && !ownsPlan(obj.getPlanId(), userId)) return Result.forbidden();
        if (jdbc.update("update ticket set stock=stock-? where id=? and status=1 and stock>=?",
                obj.getQuantity(), obj.getTicketId(), obj.getQuantity()) == 0) {
            return Result.error(409, "余票不足，请刷新后重试");
        }

        // 所有关键订单字段均以服务端和门票表为准，忽略客户端伪造值。
        obj.setId(null);
        obj.setOrderNo(generateOrderNo());
        obj.setUserId(userId);
        obj.setSpotId(ticket.getSpotId());
        obj.setTicketName(ticket.getName());
        obj.setUnitPrice(ticket.getPrice());
        obj.setTotalAmount(ticket.getPrice().multiply(java.math.BigDecimal.valueOf(obj.getQuantity())));
        obj.setStatus("pending");
        obj.setPaymentMethod(null);
        obj.setPayTime(null);
        obj.setContactName(obj.getContactName().trim());
        obj.setContactPhone(obj.getContactPhone().trim());
        obj.setCreateTime(LocalDateTime.now());
        obj.setUpdateTime(null);
        mapper.insert(obj);
        return Result.success(obj);
    }

    @ApiOperation("修改")
    @PutMapping("/update")
    @Transactional
    public Result<?> update(@RequestBody TicketOrder obj, HttpServletRequest request) {
        if (obj == null || obj.getId() == null) return Result.error(400, "订单ID不能为空");
        TicketOrder saved = mapper.selectById(obj.getId());
        if (saved == null) return Result.error(404, "订单不存在");
        String role = (String) request.getAttribute("role");
        Long uid = (Long) request.getAttribute("userId");

        if (!"admin".equals(role)) {
            if (uid == null || !uid.equals(saved.getUserId())) return Result.forbidden();
            if (!"pending".equals(saved.getStatus())) {
                return Result.error(409, "仅待支付订单可以取消");
            }
            if (!"cancelled".equals(obj.getStatus())) {
                return Result.error(403, "普通用户只能取消本人待支付订单");
            }
            // 只修改服务端读取出的状态，客户端提交的用户、金额、支付字段全部忽略。
            int updated = mapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                    .eq(TicketOrder::getId, saved.getId())
                    .eq(TicketOrder::getUserId, uid)
                    .eq(TicketOrder::getStatus, "pending")
                    .set(TicketOrder::getStatus, "cancelled")
                    .set(TicketOrder::getUpdateTime, LocalDateTime.now()));
            if (updated != 1) return Result.error(409, "订单状态已变化，请刷新后重试");
            return Result.success();
        }

        String requestedStatus = obj.getStatus();
        if (requestedStatus != null && !isAllowedAdminTransition(saved.getStatus(), requestedStatus)) {
            return Result.error(409, "不允许的订单状态流转");
        }
        LambdaUpdateWrapper<TicketOrder> adminUpdate = new LambdaUpdateWrapper<TicketOrder>()
                .eq(TicketOrder::getId, saved.getId())
                .eq(TicketOrder::getStatus, saved.getStatus())
                .set(TicketOrder::getUpdateTime, LocalDateTime.now());
        if (requestedStatus != null) adminUpdate.set(TicketOrder::getStatus, requestedStatus);
        if (obj.getContactName() != null) adminUpdate.set(TicketOrder::getContactName, obj.getContactName());
        if (obj.getContactPhone() != null) adminUpdate.set(TicketOrder::getContactPhone, obj.getContactPhone());
        if (obj.getVisitDate() != null) adminUpdate.set(TicketOrder::getVisitDate, obj.getVisitDate());
        if (mapper.update(null, adminUpdate) != 1) {
            return Result.error(409, "订单状态已变化，请刷新后重试");
        }
        return Result.success();
    }

    @ApiOperation("删除")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id, HttpServletRequest request) {
        TicketOrder saved = mapper.selectById(id);
        if (saved == null) return Result.error(404, "订单不存在");
        if (!"admin".equals(request.getAttribute("role"))) return Result.forbidden();
        if (!"cancelled".equals(saved.getStatus()) && !"refunded".equals(saved.getStatus())) {
            return Result.error(409, "仅已取消或已退款订单可以删除");
        }
        mapper.deleteById(id);
        return Result.success();
    }

    private boolean ownsPlan(Long planId, Long userId) {
        RoutePlan plan = routePlanMapper.selectById(planId);
        return plan != null && userId.equals(plan.getUserId());
    }

    private String generateOrderNo() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
        String random = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "GL" + timestamp + random;
    }

    private String normalizePaymentMethod(String method) {
        if ("alipay".equals(method) || "wechat".equals(method) || "card".equals(method)
                || "later".equals(method)) return method;
        return "mock";
    }

    private boolean isAllowedAdminTransition(String current, String requested) {
        if (current == null || requested == null) return false;
        if (current.equals(requested)) return true;
        if ("pending".equals(current)) return "cancelled".equals(requested);
        if ("paid".equals(current)) return "refunded".equals(requested);
        return false;
    }
}
