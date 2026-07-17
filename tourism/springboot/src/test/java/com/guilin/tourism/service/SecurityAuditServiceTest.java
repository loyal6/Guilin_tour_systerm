package com.guilin.tourism.service;

import com.guilin.tourism.entity.SecurityAuditLog;
import com.guilin.tourism.mapper.SecurityAuditLogMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecurityAuditServiceTest {
    @Test
    void storesMetadataButNotRequestBodyOrAuthorizationToken() {
        SecurityAuditLogMapper mapper = mock(SecurityAuditLogMapper.class);
        SecurityAuditService service = new SecurityAuditService();
        ReflectionTestUtils.setField(service, "mapper", mapper);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/user/update");
        request.addHeader("Authorization", "Bearer secret-token");
        request.setContent("{\"password\":\"secret-password\"}".getBytes());
        request.setAttribute("userId", 7L);
        request.setAttribute("username", "admin");
        request.setAttribute("role", "admin");

        service.record(request, "DATA_WRITE", "INFO", true, null, "更新用户");

        ArgumentCaptor<SecurityAuditLog> captor = ArgumentCaptor.forClass(SecurityAuditLog.class);
        verify(mapper).insert(captor.capture());
        SecurityAuditLog value = captor.getValue();
        assertEquals(7L, value.getUserId());
        assertEquals("/api/user/update", value.getRequestPath());
        assertFalse(value.toString().contains("secret-token"));
        assertFalse(value.toString().contains("secret-password"));
    }
}
