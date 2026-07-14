package com.guilin.tourism.controller;

import com.guilin.tourism.common.Result;
import com.guilin.tourism.service.WeatherService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;

@Api(tags = "天气接口")
@RestController
@RequestMapping("/api/weather")
public class WeatherController {

    @Resource private WeatherService weatherService;

    @ApiOperation("根据城市名获取当前天气")
    @GetMapping("/current")
    public Result<?> current(@RequestParam String city) {
        return Result.success(weatherService.getCurrentWeather(city));
    }

    @ApiOperation("根据城市名获取天气预报(5日)")
    @GetMapping("/forecast")
    public Result<?> forecast(@RequestParam String city) {
        return Result.success(weatherService.getForecast(city));
    }

    @ApiOperation("根据经纬度获取天气")
    @GetMapping("/coords")
    public Result<?> coords(@RequestParam double lat, @RequestParam double lon) {
        return Result.success(weatherService.getWeatherByCoords(lat, lon));
    }

    @ApiOperation("批量获取多个城市天气(路线规划用)")
    @PostMapping("/batch")
    public Result<?> batch(@RequestBody java.util.List<String> cities) {
        java.util.Map<String, Object> result = new java.util.LinkedHashMap<>();
        for (String city : cities) {
            try { result.put(city, weatherService.getCurrentWeather(city)); }
            catch (Exception e) { result.put(city, null); }
        }
        return Result.success(result);
    }
}
