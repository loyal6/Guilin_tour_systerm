package com.guilin.tourism.service;

import com.guilin.tourism.service.impl.EmailCodeServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class EmailCodeServiceImplTest {
    @Test
    void verificationCodeExpiresWhenMissing() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        EmailCodeServiceImpl service = new EmailCodeServiceImpl();
        org.springframework.test.util.ReflectionTestUtils.setField(service, "redis", redis);
        when(redis.opsForValue()).thenReturn(mock(org.springframework.data.redis.core.ValueOperations.class));
        assertThrows(RuntimeException.class, () -> service.verify("test@example.com", "123456"));
    }

    @Test
    void successfulVerificationDeletesCodeForOneTimeUse() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        org.springframework.data.redis.core.ValueOperations<String, String> values = mock(org.springframework.data.redis.core.ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get("tourism:email:code:test@example.com")).thenReturn("123456");
        EmailCodeServiceImpl service = new EmailCodeServiceImpl();
        org.springframework.test.util.ReflectionTestUtils.setField(service, "redis", redis);
        service.verify("test@example.com", "123456");
        verify(redis).delete("tourism:email:code:test@example.com");
    }

    @Test
    void passwordResetCodeUsesIndependentKeyAndIsDeleted() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        org.springframework.data.redis.core.ValueOperations<String, String> values = mock(org.springframework.data.redis.core.ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get("tourism:email:reset:code:test@example.com")).thenReturn("654321");
        EmailCodeServiceImpl service = new EmailCodeServiceImpl();
        org.springframework.test.util.ReflectionTestUtils.setField(service, "redis", redis);

        service.verifyReset("test@example.com", "654321");

        verify(redis).delete("tourism:email:reset:code:test@example.com");
    }
}
