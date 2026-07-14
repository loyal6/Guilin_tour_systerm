package com.guilin.tourism.controller;
import com.guilin.tourism.common.Result;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.*;
@RestController @RequestMapping("/api/analytics")
public class AnalyticsController{
 @Resource JdbcTemplate jdbc;
 @GetMapping("/overview") public Result<?> overview(HttpServletRequest req){if(!"admin".equals(req.getAttribute("role")))return Result.forbidden();Map<String,Object> x=new LinkedHashMap<>();
  x.put("users",jdbc.queryForList("select role name,count(*) value from user group by role"));
  x.put("tickets",jdbc.queryForList("select status name,count(*) value from ticket_order group by status"));
  x.put("hotels",jdbc.queryForList("select status name,count(*) value from hotel_order group by status"));
  x.put("resources",Arrays.asList(metric("JVM已用内存(MB)",(Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory())/1048576),metric("JVM最大内存(MB)",Runtime.getRuntime().maxMemory()/1048576),metric("可用处理器",Runtime.getRuntime().availableProcessors()),metric("地图地点",jdbc.queryForObject("select count(*) from map_place",Long.class))));
  x.put("summary",new LinkedHashMap<String,Object>(){{put("userCount",jdbc.queryForObject("select count(*) from user",Long.class));put("ticketOrders",jdbc.queryForObject("select count(*) from ticket_order",Long.class));put("hotelOrders",jdbc.queryForObject("select count(*) from hotel_order",Long.class));put("pendingReviews",jdbc.queryForObject("select count(*) from comment where status=0",Long.class));}});return Result.success(x);}
 private Map<String,Object> metric(String n,Object v){Map<String,Object> m=new LinkedHashMap<>();m.put("name",n);m.put("value",v);return m;}
}
