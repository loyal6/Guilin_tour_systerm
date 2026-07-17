package com.guilin.tourism.service;

import com.guilin.tourism.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class LoginAttemptServiceTest {
    @Test
    void fifthFailureCreatesFiveMinuteLock() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.increment(anyString())).thenReturn(5L);
        LoginAttemptService service = service(redis);
        service.recordFailure("demo-user");
        verify(values).set(startsWith("tourism:login:lock:"), eq("1"), eq(5L), eq(TimeUnit.MINUTES));
    }

    @Test
    void lockedAccountIsRejected() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        when(redis.hasKey(startsWith("tourism:login:lock:"))).thenReturn(true);
        assertThrows(BusinessException.class, () -> service(redis).assertAllowed("demo-user"));
    }

    private LoginAttemptService service(StringRedisTemplate redis) {
        LoginAttemptService service = new LoginAttemptService();
        ReflectionTestUtils.setField(service, "redis", redis);
        ReflectionTestUtils.setField(service, "maxAttempts", 5);
        ReflectionTestUtils.setField(service, "lockMinutes", 5);
        return service;
    }
}
