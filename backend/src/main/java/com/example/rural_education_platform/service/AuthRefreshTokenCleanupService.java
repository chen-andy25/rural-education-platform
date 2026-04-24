package com.example.rural_education_platform.service;

public interface AuthRefreshTokenCleanupService {
    void cleanupExpiredAndRevokedTokens();
}

