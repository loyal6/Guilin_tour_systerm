package com.guilin.tourism.service.impl;

import com.guilin.tourism.exception.BusinessException;
import com.guilin.tourism.service.EmailCodeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.security.SecureRandom;
import java.util.concurrent.TimeUnit;

@Service
public class EmailCodeServiceImpl implements EmailCodeService {
    private static final Logger log = LoggerFactory.getLogger(EmailCodeServiceImpl.class);
    private static final String REGISTER_CODE_KEY = "tourism:email:code:";
    private static final String RESET_CODE_KEY = "tourism:email:reset:code:";
    private static final String RATE_KEY = "tourism:email:rate:";

    @Resource private StringRedisTemplate redis;
    @Resource private JavaMailSender mailSender;
    @Value("${spring.mail.username:}") private String from;
    private final SecureRandom random = new SecureRandom();

    @Override
    public void send(String email) {
        sendCode(email, REGISTER_CODE_KEY, "【桂林智游】注册验证码", "您正在注册桂林智游账号");
    }

    @Override
    public void sendReset(String email) {
        sendCode(email, RESET_CODE_KEY, "【桂林智游】密码重置验证码", "您正在重置桂林智游账号密码");
    }

    @Override
    public void verify(String email, String code) {
        verifyCode(email, code, REGISTER_CODE_KEY);
    }

    @Override
    public void verifyReset(String email, String code) {
        verifyCode(email, code, RESET_CODE_KEY);
    }

    private void sendCode(String email, String codePrefix, String subject, String purpose) {
        if (!StringUtils.hasText(email) || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new BusinessException(400, "请输入有效邮箱");
        }
        try {
            if (Boolean.TRUE.equals(redis.hasKey(RATE_KEY + email))) {
                throw new BusinessException(429, "请60秒后再发送");
            }
        } catch (DataAccessException e) {
            log.error("Email verification Redis unavailable: {}", e.getClass().getSimpleName());
            throw new BusinessException(503, "验证码服务暂不可用，请稍后重试");
        }
        if (!StringUtils.hasText(from)) {
            throw new BusinessException(503, "邮件服务尚未配置，请设置邮箱账号和授权码");
        }

        String code = String.format("%06d", random.nextInt(1000000));
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject(subject);
        message.setText(purpose + "，验证码是 " + code + "，3分钟内有效。请勿向任何人泄露。");
        try {
            mailSender.send(message);
            redis.opsForValue().set(codePrefix + email, code, 3, TimeUnit.MINUTES);
            redis.opsForValue().set(RATE_KEY + email, "1", 60, TimeUnit.SECONDS);
        } catch (MailAuthenticationException e) {
            log.error("SMTP authentication failed: {}", e.getClass().getSimpleName());
            throw new BusinessException(503, "邮箱服务认证失败，请检查邮箱授权码或SMTP开关");
        } catch (MailException e) {
            log.error("SMTP send failed: {}", e.getClass().getSimpleName());
            throw new BusinessException(503, "邮件发送失败，请检查SMTP端口和网络连接");
        } catch (DataAccessException e) {
            log.error("Verification code persistence failed: {}", e.getClass().getSimpleName());
            throw new BusinessException(503, "验证码保存失败，请检查Redis连接");
        }
    }

    private void verifyCode(String email, String code, String codePrefix) {
        final String saved;
        try {
            saved = redis.opsForValue().get(codePrefix + email);
        } catch (DataAccessException e) {
            throw new BusinessException(503, "验证码服务暂不可用，请稍后重试");
        }
        if (!StringUtils.hasText(saved) || !saved.equals(code)) {
            throw new BusinessException(400, "验证码错误或已过期");
        }
        redis.delete(codePrefix + email);
    }
}
