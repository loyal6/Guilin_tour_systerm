package com.guilin.tourism.dto;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.validation.Validation;
import javax.validation.Validator;
import javax.validation.ValidatorFactory;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertFalse;

class RequestValidationTest {
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll static void setup() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll static void close() { factory.close(); }

    @Test
    void rejectsInvalidLoginAndEmailCode() {
        LoginDTO login = new LoginDTO();
        login.setUsername(""); login.setPassword("123"); login.setRole("root");
        assertFalse(validator.validate(login).isEmpty());

        EmailCodeRequestDTO email = new EmailCodeRequestDTO();
        email.setEmail("not-an-email");
        assertFalse(validator.validate(email).isEmpty());
    }

    @Test
    void rejectsInvalidRouteCoordinates() {
        RoutePlanDTO route = new RoutePlanDTO();
        route.setTitle("测试行程"); route.setTotalDays(1);
        RoutePlanDTO.WaypointDTO point = new RoutePlanDTO.WaypointDTO();
        point.setName("测试地点"); point.setLongitude(181D); point.setLatitude(91D);
        route.setWaypoints(Collections.singletonList(point));
        assertFalse(validator.validate(route).isEmpty());
    }

    @Test
    void rejectsInvalidPasswordResetRequests() {
        PasswordResetCodeRequestDTO codeRequest = new PasswordResetCodeRequestDTO();
        codeRequest.setEmail("invalid");
        codeRequest.setCaptchaId("");
        codeRequest.setCaptchaCode("12");
        assertFalse(validator.validate(codeRequest).isEmpty());

        PasswordResetDTO reset = new PasswordResetDTO();
        reset.setEmail("user@example.com");
        reset.setEmailCode("123");
        reset.setNewPassword("short");
        assertFalse(validator.validate(reset).isEmpty());
    }
}
