package com.guilin.tourism.controller;

import com.guilin.tourism.dto.PasswordChangeDTO;
import com.guilin.tourism.dto.UserStatusDTO;
import com.guilin.tourism.entity.User;
import com.guilin.tourism.exception.BusinessException;
import com.guilin.tourism.mapper.UserMapper;
import com.guilin.tourism.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserControllerTest {
    private UserController controller;
    private UserMapper mapper;

    @BeforeEach
    void setUp() {
        controller = new UserController();
        mapper = mock(UserMapper.class);
        ReflectionTestUtils.setField(controller, "mapper", mapper);
    }

    @Test
    void administratorCannotDisableCurrentAccount() {
        UserStatusDTO input = new UserStatusDTO();
        input.setStatus(0);
        MockHttpServletRequest request = request(1L);
        when(mapper.selectById(1L)).thenReturn(user(1L, "admin", 1, PasswordUtil.encode("OldPass123")));

        BusinessException error = assertThrows(BusinessException.class,
                () -> controller.updateStatus(1L, input, request));

        assertEquals(400, error.getCode());
        verify(mapper, never()).updateById(any(User.class));
    }

    @Test
    void administratorCanDisableAnotherAccount() {
        UserStatusDTO input = new UserStatusDTO();
        input.setStatus(0);
        when(mapper.selectById(2L)).thenReturn(user(2L, "user", 1, PasswordUtil.encode("OldPass123")));

        assertEquals(200, controller.updateStatus(2L, input, request(1L)).getCode());
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(mapper).updateById(captor.capture());
        assertEquals(0, captor.getValue().getStatus());
    }

    @Test
    void changingPasswordRequiresCurrentPassword() {
        User user = user(1L, "admin", 1, PasswordUtil.encode("OldPass123"));
        when(mapper.selectById(1L)).thenReturn(user);
        PasswordChangeDTO input = new PasswordChangeDTO();
        input.setCurrentPassword("wrong-password");
        input.setNewPassword("NewPass123");

        assertThrows(BusinessException.class, () -> controller.changePassword(input, request(1L)));
        verify(mapper, never()).updateById(any(User.class));
    }

    private MockHttpServletRequest request(Long userId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("userId", userId);
        return request;
    }

    private User user(Long id, String role, int status, String password) {
        User user = new User();
        user.setId(id);
        user.setRole(role);
        user.setStatus(status);
        user.setPassword(password);
        return user;
    }
}
