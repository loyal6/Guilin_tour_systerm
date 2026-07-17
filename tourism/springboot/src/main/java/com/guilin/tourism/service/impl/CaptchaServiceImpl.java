package com.guilin.tourism.service.impl;

import com.guilin.tourism.exception.BusinessException;
import com.guilin.tourism.service.CaptchaService;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class CaptchaServiceImpl implements CaptchaService {
    private static final String KEY_PREFIX = "tourism:captcha:password-reset:";
    private static final String CHARACTERS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int WIDTH = 120;
    private static final int HEIGHT = 42;

    @Resource private StringRedisTemplate redis;
    private final SecureRandom random = new SecureRandom();

    @Override
    public Map<String, String> generatePasswordResetCaptcha() {
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        String code = randomCode();
        try {
            redis.opsForValue().set(KEY_PREFIX + captchaId, code, 5, TimeUnit.MINUTES);
        } catch (DataAccessException e) {
            throw new BusinessException(503, "图形验证码服务暂不可用，请稍后重试");
        }
        Map<String, String> result = new HashMap<>();
        result.put("captchaId", captchaId);
        result.put("image", renderDataUri(code));
        return result;
    }

    @Override
    public void verifyPasswordResetCaptcha(String captchaId, String captchaCode) {
        String key = KEY_PREFIX + captchaId;
        String saved;
        try {
            saved = redis.opsForValue().get(key);
            redis.delete(key);
        } catch (DataAccessException e) {
            throw new BusinessException(503, "图形验证码服务暂不可用，请稍后重试");
        }
        if (!StringUtils.hasText(saved) || !saved.equalsIgnoreCase(captchaCode)) {
            throw new BusinessException(400, "图形验证码错误或已过期");
        }
    }

    private String randomCode() {
        StringBuilder code = new StringBuilder(4);
        for (int i = 0; i < 4; i++) {
            code.append(CHARACTERS.charAt(random.nextInt(CHARACTERS.length())));
        }
        return code.toString();
    }

    private String renderDataUri(String code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(new Color(246, 249, 255));
            graphics.fillRect(0, 0, WIDTH, HEIGHT);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (int i = 0; i < 6; i++) {
                graphics.setColor(new Color(120 + random.nextInt(100), 120 + random.nextInt(100), 120 + random.nextInt(100)));
                graphics.drawLine(random.nextInt(WIDTH), random.nextInt(HEIGHT), random.nextInt(WIDTH), random.nextInt(HEIGHT));
            }
            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 27));
            for (int i = 0; i < code.length(); i++) {
                graphics.setColor(new Color(random.nextInt(90), random.nextInt(90), random.nextInt(140)));
                graphics.drawString(String.valueOf(code.charAt(i)), 14 + i * 25, 31 + random.nextInt(4));
            }
        } finally {
            graphics.dispose();
        }
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (IOException e) {
            throw new BusinessException(500, "图形验证码生成失败");
        }
    }
}
