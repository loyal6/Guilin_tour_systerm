package com.guilin.tourism.controller;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.dto.AiChatDTO;
import com.guilin.tourism.dto.RoutePlanDTO;
import com.guilin.tourism.entity.RoutePlan;
import com.guilin.tourism.mapper.RoutePlanMapper;
import com.guilin.tourism.service.DeepSeekService;
import com.guilin.tourism.service.WeatherService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.*;
import javax.validation.Valid;
import com.guilin.tourism.util.InputSanitizer;

@Api(tags = "路线规划接口")
@RestController
@RequestMapping("/api/route")
public class RoutePlanController {

    @Resource private RoutePlanMapper routePlanMapper;
    @Resource private DeepSeekService deepSeekService;
    @Resource private WeatherService weatherService;

    @ApiOperation("AI智能规划路线（允许未登录访问）")
    @PostMapping("/ai-plan")
    public Result<?> aiPlan(@Valid @RequestBody AiChatDTO dto, HttpServletRequest req) {
        dto.setMessage(InputSanitizer.plainText(dto.getMessage(), "旅行需求", 2000));
        String sessionId = dto.getSessionId() != null ? dto.getSessionId() : UUID.randomUUID().toString();
        // userId 未登录时为 null，chat 接口允许 null
        Long userId = req.getAttribute("userId") != null ? (Long) req.getAttribute("userId") : null;
        dto.setUserId(userId);
        if (dto.getSessionId() == null) dto.setSessionId(sessionId);
        String reply = deepSeekService.chat(sessionId, userId, dto.getMessage());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sessionId", sessionId);
        List<Map<String, Object>> waypoints=Collections.emptyList();
        String planTitle=null;
        java.util.regex.Matcher block=java.util.regex.Pattern.compile("```(?:json)?\\s*([\\s\\S]*?)```",java.util.regex.Pattern.CASE_INSENSITIVE).matcher(reply==null?"":reply);
        if(block.find()){
            try {
                Object parsed = JSON.parse(block.group(1));
                if (parsed instanceof List<?>) {
                    waypoints = toMapList(parsed);
                } else if (parsed instanceof Map<?, ?>) {
                    Map<String, Object> data = toStringMap(parsed);
                    waypoints = toMapList(data.get("waypoints"));
                    if (data.get("title") != null) planTitle = String.valueOf(data.get("title"));
                }
            } catch (Exception ignored) {}
        }
        String safeReply=(reply==null?"":reply).replaceAll("(?is)```(?:json)?\\s*[\\s\\S]*?```","").replaceAll("(?s)\\[\\s*\\{.*?\\}\\s*\\]","").trim();
        result.put("reply", safeReply.isEmpty()?"路线已经生成并自动导入右侧行程面板，你可以继续调整顺序或添加地点。":safeReply);
        result.put("waypoints",waypoints);
        result.put("title",planTitle);
        return Result.success(result);
    }

    @ApiOperation("保存路线规划")
    @PostMapping("/save")
    public Result<?> save(@Valid @RequestBody RoutePlanDTO dto, HttpServletRequest req) {
        sanitizeRoute(dto);
        Long userId = (Long) req.getAttribute("userId");
        RoutePlan plan = new RoutePlan();
        plan.setUserId(userId);
        plan.setTitle(dto.getTitle());
        plan.setDescription(dto.getDescription());
        plan.setWaypoints(JSON.toJSONString(dto.getWaypoints()));
        plan.setTotalDays(dto.getTotalDays());
        plan.setAiGenerated(0);
        routePlanMapper.insert(plan);
        return Result.success(plan);
    }

    @ApiOperation("获取我的路线列表")
    @GetMapping("/my-list")
    public Result<?> myList(HttpServletRequest req) {
        Long userId = (Long) req.getAttribute("userId");
        List<RoutePlan> list = routePlanMapper.selectList(
                new LambdaQueryWrapper<RoutePlan>()
                        .eq(RoutePlan::getUserId, userId)
                        .orderByDesc(RoutePlan::getCreateTime)
        );
        return Result.success(list);
    }

    @PutMapping("/update")
    public Result<?> update(@Valid @RequestBody RoutePlanDTO dto, @RequestParam Long id, HttpServletRequest req) {
        sanitizeRoute(dto);
        Long userId=(Long)req.getAttribute("userId"); RoutePlan plan=routePlanMapper.selectById(id);
        if(plan==null||!userId.equals(plan.getUserId()))return Result.forbidden();
        plan.setTitle(dto.getTitle()); plan.setDescription(dto.getDescription());
        plan.setWaypoints(JSON.toJSONString(dto.getWaypoints())); plan.setTotalDays(dto.getTotalDays());
        routePlanMapper.updateById(plan); return Result.success(plan);
    }

    @ApiOperation("获取路线详情(含沿途天气)")
    @GetMapping("/detail/{id}")
    public Result<?> detail(@PathVariable Long id, HttpServletRequest request) {
        RoutePlan plan = routePlanMapper.selectById(id);
        if (plan == null) return Result.error("路线不存在");
        Long userId = (Long) request.getAttribute("userId");
        String role = (String) request.getAttribute("role");
        if (!"admin".equals(role) && !userId.equals(plan.getUserId())) return Result.forbidden();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("plan", plan);
        // 提取途经城市, 批量获取天气
        try {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> waypoints = (List<Map<String, Object>>) (List<?>) JSON.parseArray(plan.getWaypoints(), Map.class);
            Set<String> cities = new LinkedHashSet<>();
            if (waypoints != null) {
                for (Map<String, Object> wp : waypoints) {
                    String name = (String) wp.get("name");
                    if (name != null) cities.add(extractCity(name));
                }
            }
            Map<String, Object> weatherMap = new LinkedHashMap<>();
            for (String city : cities) {
                weatherMap.put(city, weatherService.getCurrentWeather(city));
            }
            result.put("weather", weatherMap);
        } catch (Exception e) {
            result.put("weather", Collections.emptyMap());
        }
        return Result.success(result);
    }

    @ApiOperation("删除路线")
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id, HttpServletRequest req) {
        Long userId = (Long) req.getAttribute("userId");
        RoutePlan plan = routePlanMapper.selectById(id);
        if (plan == null || !plan.getUserId().equals(userId)) return Result.error("无权操作");
        routePlanMapper.deleteById(id);
        return Result.success();
    }

    private String extractCity(String spotName) {
        // 从景点名提取城市(简化逻辑, 桂林景点默认桂林)
        if (spotName.contains("阳朔")) return "Yangshuo,CN";
        if (spotName.contains("龙脊") || spotName.contains("龙胜")) return "Longsheng,CN";
        return "Guilin,CN";
    }

    private void sanitizeRoute(RoutePlanDTO dto) {
        dto.setTitle(InputSanitizer.plainText(dto.getTitle(), "行程名称", 100));
        dto.setDescription(InputSanitizer.richText(dto.getDescription(), "行程描述", 2000));
        if (dto.getWaypoints() == null) return;
        for (RoutePlanDTO.WaypointDTO point : dto.getWaypoints()) {
            point.setName(InputSanitizer.plainText(point.getName(), "地点名称", 100));
            point.setNote(InputSanitizer.plainText(point.getNote(), "地点备注", 500));
            point.setTravelAdvice(InputSanitizer.plainText(point.getTravelAdvice(), "交通建议", 500));
        }
    }

    private List<Map<String, Object>> toMapList(Object value) {
        if (!(value instanceof List<?>)) return Collections.emptyList();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object item : (List<?>) value) {
            if (item instanceof Map<?, ?>) result.add(toStringMap(item));
        }
        return result;
    }

    private Map<String, Object> toStringMap(Object value) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (!(value instanceof Map<?, ?>)) return result;
        for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
            result.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return result;
    }
}
