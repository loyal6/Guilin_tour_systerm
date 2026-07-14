package com.guilin.tourism.service;

public interface EmailCodeService {
    void send(String email);
    void verify(String email, String code);
}
