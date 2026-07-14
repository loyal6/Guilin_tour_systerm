package com.guilin.tourism.service.impl;

import com.guilin.tourism.service.EmailCodeService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import javax.annotation.Resource;
import java.security.SecureRandom;
import java.util.concurrent.TimeUnit;

@Service
public class EmailCodeServiceImpl implements EmailCodeService {
    private static final String CODE_KEY = "tourism:email:code:";
    private static final String RATE_KEY = "tourism:email:rate:";
    @Resource private StringRedisTemplate redis;
    @Resource private JavaMailSender mailSender;
    @Value("${spring.mail.username:}") private String from;
    private final SecureRandom random = new SecureRandom();

    public void send(String email) {
        if (!StringUtils.hasText(email) || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw new RuntimeException("请输入有效邮箱");
        if (Boolean.TRUE.equals(redis.hasKey(RATE_KEY + email))) throw new RuntimeException("请60秒后再发送");
        if (!StringUtils.hasText(from)) throw new RuntimeException("邮件服务尚未配置，请设置MAIL_USERNAME和MAIL_PASSWORD");
        String code = String.format("%06d", random.nextInt(1000000));
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from); message.setTo(email);
        message.setSubject("【桂林智游】注册验证码");
        message.setText("您的验证码是 " + code + "，3分钟内有效。请勿向任何人泄露。");
        mailSender.send(message);
        redis.opsForValue().set(CODE_KEY + email, code, 3, TimeUnit.MINUTES);
        redis.opsForValue().set(RATE_KEY + email, "1", 60, TimeUnit.SECONDS);
    }

    public void verify(String email, String code) {
        String saved = redis.opsForValue().get(CODE_KEY + email);
        if (!StringUtils.hasText(saved) || !saved.equals(code)) throw new RuntimeException("验证码错误或已过期");
        redis.delete(CODE_KEY + email);
    }
}
