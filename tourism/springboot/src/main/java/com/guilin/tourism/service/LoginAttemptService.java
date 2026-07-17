package com.guilin.tourism.service;

import com.guilin.tourism.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@Service
public class LoginAttemptService {
    private static final String FAILURE_PREFIX = "tourism:login:failure:";
    private static final String LOCK_PREFIX = "tourism:login:lock:";

    @Resource private StringRedisTemplate redis;
    @Value("${security.login.max-attempts:5}") private int maxAttempts;
    @Value("${security.login.lock-minutes:5}") private int lockMinutes;

    public void assertAllowed(String account) {
        if (Boolean.TRUE.equals(redis.hasKey(lockKey(account))))
            throw new BusinessException(429, "登录失败次数过多，请稍后重试");
    }

    public void recordFailure(String account) {
        String failureKey = failureKey(account);
        Long failures = redis.opsForValue().increment(failureKey);
        redis.expire(failureKey, lockMinutes, TimeUnit.MINUTES);
        if (failures != null && failures >= maxAttempts) {
            redis.opsForValue().set(lockKey(account), "1", lockMinutes, TimeUnit.MINUTES);
            redis.delete(failureKey);
        }
    }

    public void clear(String account) {
        redis.delete(failureKey(account));
        redis.delete(lockKey(account));
    }

    private String failureKey(String account) { return FAILURE_PREFIX + accountKey(account); }
    private String lockKey(String account) { return LOCK_PREFIX + accountKey(account); }
    private String accountKey(String account) {
        String normalized = account == null ? "" : account.trim().toLowerCase(Locale.ROOT);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(normalized.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(64);
            for (byte value : digest) result.append(String.format("%02x", value & 0xff));
            return result.toString();
        } catch (Exception e) {
            throw new IllegalStateException("登录账号摘要计算失败", e);
        }
    }
}
