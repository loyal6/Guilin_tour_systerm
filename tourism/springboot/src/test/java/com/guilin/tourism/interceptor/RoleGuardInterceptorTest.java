package com.guilin.tourism.interceptor;

import com.guilin.tourism.service.SecurityAuditService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class RoleGuardInterceptorTest {
    private final RoleGuardInterceptor interceptor = interceptor();

    @Test
    void ordinaryUserCannotAccessAdminCrud() throws Exception {
        MockHttpServletRequest request = request("POST", "/api/scenic/add", "user");
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());
    }

    @Test
    void removedAuditorRoleCannotAccessCommentAuditOrAdminCrud() throws Exception {
        assertFalse(interceptor.preHandle(request("GET", "/api/comment/admin-list", "auditor"),
                new MockHttpServletResponse(), new Object()));
        assertFalse(interceptor.preHandle(request("POST", "/api/scenic/add", "auditor"),
                new MockHttpServletResponse(), new Object()));
    }

    @Test
    void adminCanAccessCommentAuditAndUserManagement() throws Exception {
        assertTrue(interceptor.preHandle(request("GET", "/api/comment/admin-list", "admin"),
                new MockHttpServletResponse(), new Object()));
        assertTrue(interceptor.preHandle(request("PUT", "/api/user/2/status", "admin"),
                new MockHttpServletResponse(), new Object()));
        assertTrue(interceptor.preHandle(request("GET", "/api/security/audit-logs", "admin"),
                new MockHttpServletResponse(), new Object()));
    }

    @Test
    void authenticatedUserCanChangeOwnPassword() throws Exception {
        assertTrue(interceptor.preHandle(request("PUT", "/api/user/me/password", "user"),
                new MockHttpServletResponse(), new Object()));
    }

    @Test
    void merchantIsLimitedToMerchantApi() throws Exception {
        assertTrue(interceptor.preHandle(request("GET", "/api/merchant/hotels", "merchant"),
                new MockHttpServletResponse(), new Object()));
        assertFalse(interceptor.preHandle(request("GET", "/api/merchant/hotels", "user"),
                new MockHttpServletResponse(), new Object()));
    }

    private MockHttpServletRequest request(String method, String uri, String role) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        request.setAttribute("role", role);
        return request;
    }

    private RoleGuardInterceptor interceptor() {
        RoleGuardInterceptor value = new RoleGuardInterceptor();
        ReflectionTestUtils.setField(value, "auditService", mock(SecurityAuditService.class));
        return value;
    }
}
