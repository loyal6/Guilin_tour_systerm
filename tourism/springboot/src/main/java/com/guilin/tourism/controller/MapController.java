package com.guilin.tourism.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guilin.tourism.common.Result;
import com.guilin.tourism.entity.MapPlace;
import com.guilin.tourism.mapper.MapPlaceMapper;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/map")
public class MapController {

    @Resource
    private MapPlaceMapper mapper;

    @GetMapping("/places")
    public Result<?> places(@RequestParam(required = false) String keyword,
                            @RequestParam(required = false) String category) {
        LambdaQueryWrapper<MapPlace> query = new LambdaQueryWrapper<MapPlace>()
                .like(keyword != null && !keyword.trim().isEmpty(), MapPlace::getName, keyword)
                .eq(category != null && !category.isEmpty(), MapPlace::getCategory, category)
                .orderByAsc(MapPlace::getId);
        return Result.success(mapper.selectList(query));
    }

    /**
     * 仅代理数据库中已经登记的地点图片，供 Canvas 导出 JPG 使用并避免跨域污染。
     */
    @GetMapping("/place-image/{id}")
    public ResponseEntity<byte[]> placeImage(@PathVariable Long id) {
        MapPlace place = mapper.selectById(id);
        if (place == null || place.getCover() == null ||
                !(place.getCover().startsWith("http://") || place.getCover().startsWith("https://"))) {
            return ResponseEntity.notFound().build();
        }
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(place.getCover()).openConnection();
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(8000);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 GuilinTourism/1.0");
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
            }
            try (InputStream input = connection.getInputStream();
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int read;
                int total = 0;
                while ((read = input.read(buffer)) != -1) {
                    total += read;
                    if (total > 8 * 1024 * 1024) {
                        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).build();
                    }
                    output.write(buffer, 0, read);
                }
                String contentType = connection.getContentType();
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(contentType != null && contentType.startsWith("image/")
                        ? MediaType.parseMediaType(contentType)
                        : MediaType.IMAGE_JPEG);
                headers.setCacheControl(CacheControl.maxAge(7, TimeUnit.DAYS).cachePublic());
                return new ResponseEntity<>(output.toByteArray(), headers, HttpStatus.OK);
            }
        } catch (Exception ignored) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
}
