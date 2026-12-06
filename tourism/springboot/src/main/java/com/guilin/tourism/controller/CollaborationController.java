package com.guilin.tourism.controller;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.dto.CollaborationDTO;
import com.guilin.tourism.service.CollaborationService;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/collaboration")
public class CollaborationController {
 @Resource private CollaborationService service;
 @Resource private com.guilin.tourism.service.CollaborationEvents events;
 @GetMapping(value="/rooms/{id}/events",produces="text/event-stream") public org.springframework.web.servlet.mvc.method.annotation.SseEmitter events(@PathVariable String id,HttpServletRequest req,javax.servlet.http.HttpServletResponse response){service.read(id,(Long)req.getAttribute("userId"));response.setHeader("Cache-Control","no-cache, no-transform");response.setHeader("X-Accel-Buffering","no");return events.subscribe(id);}
 @GetMapping("/rooms") public Result<?> mine(HttpServletRequest req) { return Result.success(service.mine((Long)req.getAttribute("userId"))); }
 @PostMapping("/rooms") public Result<?> create(@Valid @RequestBody CollaborationDTO dto,HttpServletRequest req) { return Result.success(service.create(dto,(Long)req.getAttribute("userId"),(String)req.getAttribute("username"))); }
 @GetMapping("/rooms/{id}") public Result<?> read(@PathVariable String id,HttpServletRequest req) { return Result.success(service.read(id,(Long)req.getAttribute("userId"))); }
 @PostMapping("/rooms/{id}/actions") public Result<?> action(@PathVariable String id,@Valid @RequestBody CollaborationDTO dto,HttpServletRequest req) { return Result.success(service.action(id,dto,(Long)req.getAttribute("userId"),(String)req.getAttribute("username"))); }
}
