package com.guilin.tourism.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.TypeReference;
import com.guilin.tourism.service.WeatherService;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class WeatherServiceImpl implements WeatherService {

    @Value("${api.weather.key}")
    private String apiKey;

    @Value("${api.weather.base-url}")
    private String baseUrl;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    private static final int CACHE_MINUTES = 30;

    @Override
    public Map<String, Object> getCurrentWeather(String city) {
        String cacheKey = "weather:current:" + city;
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) return cachedMap(cached);

        try {
            String encodedCity = URLEncoder.encode(city, StandardCharsets.UTF_8.toString());
            String url = baseUrl + "/weather?q=" + encodedCity
                    + "&appid=" + apiKey + "&units=metric&lang=zh_cn";
            Map<String, Object> result = doGet(url);
            redisTemplate.opsForValue().set(cacheKey, result, CACHE_MINUTES, TimeUnit.MINUTES);
            return result;
        } catch (Exception e) {
            return buildMockWeather(city);
        }
    }

    @Override
    public Map<String, Object> getForecast(String city) {
        String cacheKey = "weather:forecast:" + city;
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) return cachedMap(cached);

        try {
            String encodedCity = URLEncoder.encode(city, StandardCharsets.UTF_8.toString());
            String url = baseUrl + "/forecast?q=" + encodedCity
                    + "&appid=" + apiKey + "&units=metric&lang=zh_cn&cnt=40";
            Map<String, Object> result = doGet(url);
            redisTemplate.opsForValue().set(cacheKey, result, CACHE_MINUTES, TimeUnit.MINUTES);
            return result;
        } catch (Exception e) {
            return buildMockForecast(city);
        }
    }

    @Override
    public Map<String, Object> getWeatherByCoords(double lat, double lon) {
        String cacheKey = String.format("weather:coords:%.4f:%.4f", lat, lon);
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) return cachedMap(cached);

        try {
            String url = baseUrl + "/weather?lat=" + lat + "&lon=" + lon
                    + "&appid=" + apiKey + "&units=metric&lang=zh_cn";
            Map<String, Object> result = doGet(url);
            redisTemplate.opsForValue().set(cacheKey, result, CACHE_MINUTES, TimeUnit.MINUTES);
            return result;
        } catch (Exception e) {
            return buildMockWeather("当前位置");
        }
    }

    private Map<String, Object> doGet(String url) throws Exception {
        try (CloseableHttpClient client = HttpClients.createDefault()) {
            CloseableHttpResponse resp = client.execute(new HttpGet(url));
            String body = EntityUtils.toString(resp.getEntity(), StandardCharsets.UTF_8);
            JSONObject json = JSON.parseObject(body);
            return buildWeatherVO(json);
        }
    }

    private Map<String, Object> cachedMap(Object value) {
        return JSON.parseObject(JSON.toJSONString(value), new TypeReference<Map<String, Object>>() {});
    }

    /** 将 OpenWeatherMap 返回结构整理为前端友好格式 */
    private Map<String, Object> buildWeatherVO(JSONObject json) {
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("city",        json.getString("name"));
        vo.put("country",     json.getJSONObject("sys") != null ? json.getJSONObject("sys").getString("country") : "CN");
        JSONObject main = json.getJSONObject("main");
        if (main != null) {
            vo.put("temp",       main.getDoubleValue("temp"));
            vo.put("feelsLike",  main.getDoubleValue("feels_like"));
            vo.put("tempMin",    main.getDoubleValue("temp_min"));
            vo.put("tempMax",    main.getDoubleValue("temp_max"));
            vo.put("humidity",   main.getIntValue("humidity"));
        }
        JSONObject wind = json.getJSONObject("wind");
        if (wind != null) vo.put("windSpeed", wind.getDoubleValue("speed"));
        vo.put("visibility",  json.getIntValue("visibility"));
        if (json.getJSONArray("weather") != null && !json.getJSONArray("weather").isEmpty()) {
            JSONObject w = json.getJSONArray("weather").getJSONObject(0);
            vo.put("description", w.getString("description"));
            vo.put("icon",        "https://openweathermap.org/img/wn/" + w.getString("icon") + "@2x.png");
            vo.put("weatherMain", w.getString("main"));
        }
        vo.put("updateTime", System.currentTimeMillis());
        return vo;
    }

    private Map<String, Object> buildMockWeather(String city) {
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("city", city); vo.put("temp", 22.0); vo.put("feelsLike", 21.0);
        vo.put("tempMin", 18.0); vo.put("tempMax", 26.0); vo.put("humidity", 70);
        vo.put("windSpeed", 3.5); vo.put("description", "晴"); vo.put("weatherMain", "Clear");
        vo.put("icon", "https://openweathermap.org/img/wn/01d@2x.png");
        vo.put("mock", true); vo.put("updateTime", System.currentTimeMillis());
        return vo;
    }

    private Map<String, Object> buildMockForecast(String city) {
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("city", city); vo.put("list", Collections.emptyList()); vo.put("mock", true);
        return vo;
    }
}
