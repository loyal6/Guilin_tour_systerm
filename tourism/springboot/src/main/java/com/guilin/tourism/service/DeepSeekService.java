package com.guilin.tourism.service;

public interface DeepSeekService {
    String chat(String sessionId, Long userId, String userMessage);
    String planRoute(String requirement);
    String adjustRoute(String requirement);
}
