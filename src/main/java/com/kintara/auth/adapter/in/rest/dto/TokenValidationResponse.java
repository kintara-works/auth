package com.kintara.auth.adapter.in.rest.dto;

public record TokenValidationResponse(boolean valid, String userId, String email, String error) {}