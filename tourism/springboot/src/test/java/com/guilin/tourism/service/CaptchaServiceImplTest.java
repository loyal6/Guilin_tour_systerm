package com.guilin.tourism.service;

import com.guilin.tourism.exception.BusinessException;
import com.guilin.tourism.service.impl.CaptchaServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CaptchaServiceImplTest {
    @Test
    void generatedCaptchaIsStoredAndReturnedAsPngDataUri() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        CaptchaServiceImpl service = new CaptchaServiceImpl();
        ReflectionTestUtils.setField(service, "redis", redis);

        Map<String, String> result = service.generatePasswordResetCaptcha();

        assertTrue(result.get("captchaId").matches("[a-f0-9]{32}"));
        assertTrue(result.get("image").startsWith("data:image/png;base64,"));
        verify(values).set(anyString(), anyString(), org.mockito.ArgumentMatchers.eq(5L),
                org.mockito.ArgumentMatchers.eq(TimeUnit.MINUTES));
    }

    @Test
    void captchaIsDeletedAfterSuccessfulVerification() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get("tourism:captcha:password-reset:abc")).thenReturn("A2BC");
        CaptchaServiceImpl service = new CaptchaServiceImpl();
        ReflectionTestUtils.setField(service, "redis", redis);

        service.verifyPasswordResetCaptcha("abc", "a2bc");

        verify(redis).delete("tourism:captcha:password-reset:abc");
    }

    @Test
    void incorrectCaptchaIsAlsoDeletedToPreventReuse() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get("tourism:captcha:password-reset:abc")).thenReturn("A2BC");
        CaptchaServiceImpl service = new CaptchaServiceImpl();
        ReflectionTestUtils.setField(service, "redis", redis);

        assertThrows(BusinessException.class,
                () -> service.verifyPasswordResetCaptcha("abc", "ZZZZ"));
        verify(redis).delete("tourism:captcha:password-reset:abc");
    }
}
