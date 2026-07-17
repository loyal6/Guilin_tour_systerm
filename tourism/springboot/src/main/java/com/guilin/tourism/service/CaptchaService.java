package com.guilin.tourism.service;

import java.util.Map;

public interface CaptchaService {
    Map<String, String> generatePasswordResetCaptcha();
    void verifyPasswordResetCaptcha(String captchaId, String captchaCode);
}
