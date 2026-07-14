package com.guilin.tourism.service;

import java.util.Map;

public interface WeatherService {
    /** 根据城市名称获取当前天气 */
    Map<String, Object> getCurrentWeather(String city);
    /** 根据城市名称获取5日天气预报 */
    Map<String, Object> getForecast(String city);
    /** 根据经纬度获取天气 */
    Map<String, Object> getWeatherByCoords(double lat, double lon);
}
