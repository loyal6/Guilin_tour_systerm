package com.guilin.tourism.service;

import com.guilin.tourism.dto.PasswordResetDTO;
import com.guilin.tourism.entity.User;
import com.guilin.tourism.service.impl.UserServiceImpl;
import com.guilin.tourism.util.PasswordUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

class UserServiceImplTest {
    @Test
    void resetPasswordWritesBcryptAndClearsLoginLocks() {
        User user = new User();
        user.setId(1L);
        user.setUsername("demo-user");
        user.setEmail("demo@example.com");
        user.setStatus(1);
        user.setPassword("15b29ffdce66e10527a65bc6d71ad94d");

        EmailCodeService emailCodeService = mock(EmailCodeService.class);
        LoginAttemptService loginAttemptService = mock(LoginAttemptService.class);
        UserServiceImpl service = spy(new UserServiceImpl());
        ReflectionTestUtils.setField(service, "emailCodeService", emailCodeService);
        ReflectionTestUtils.setField(service, "loginAttemptService", loginAttemptService);
        doReturn(user).when(service).getOne(any());
        doReturn(true).when(service).updateById(any(User.class));

        PasswordResetDTO dto = new PasswordResetDTO();
        dto.setEmail("demo@example.com");
        dto.setEmailCode("123456");
        dto.setNewPassword("NewPass123");
        service.resetPassword(dto);

        assertTrue(PasswordUtil.isSupportedHash(user.getPassword()));
        assertTrue(PasswordUtil.matches("NewPass123", user.getPassword()));
        verify(emailCodeService).verifyReset("demo@example.com", "123456");
        verify(loginAttemptService).clear("demo@example.com");
        verify(loginAttemptService).clear("demo-user");
    }
}
