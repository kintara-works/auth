package com.kintara.auth.application.usecase;

public record AuthenticationCommand(String email, String password, DeviceInfo deviceInfo) {}