package com.example.rural_education_platform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.rural_education_platform.config.RefreshTokenProperties;
import com.example.rural_education_platform.entity.AuthRefreshToken;
import com.example.rural_education_platform.mapper.AuthRefreshTokenMapper;
import com.example.rural_education_platform.service.AuthRefreshTokenCleanupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthRefreshTokenCleanupServiceImpl implements AuthRefreshTokenCleanupService {

    private final AuthRefreshTokenMapper authRefreshTokenMapper;
    private final RefreshTokenProperties refreshTokenProperties;

    @Override
    @Transactional
    @Scheduled(cron = "${app.refresh-token.cleanup-cron:0 0 3 * * ?}")
    public void cleanupExpiredAndRevokedTokens() {
        Date now = new Date();
        Date retentionThreshold = toDate(LocalDateTime.now()
                .minusDays(Math.max(0, refreshTokenProperties.getCleanupRetentionDays())));

        List<Long> candidateIds = authRefreshTokenMapper.selectList(new LambdaQueryWrapper<AuthRefreshToken>()
                        .select(AuthRefreshToken::getId)
                        .lt(AuthRefreshToken::getExpiresAt, now)
                        .isNotNull(AuthRefreshToken::getRevokedAt)
                        .le(AuthRefreshToken::getRevokedAt, retentionThreshold))
                .stream()
                .map(AuthRefreshToken::getId)
                .toList();

        if (candidateIds.isEmpty()) {
            return;
        }

        authRefreshTokenMapper.update(
                null,
                new LambdaUpdateWrapper<AuthRefreshToken>()
                        .in(AuthRefreshToken::getParentTokenId, candidateIds)
                        .set(AuthRefreshToken::getParentTokenId, null)
        );
        authRefreshTokenMapper.update(
                null,
                new LambdaUpdateWrapper<AuthRefreshToken>()
                        .in(AuthRefreshToken::getReplacedById, candidateIds)
                        .set(AuthRefreshToken::getReplacedById, null)
        );

        int deletedCount = authRefreshTokenMapper.delete(new LambdaQueryWrapper<AuthRefreshToken>()
                .in(AuthRefreshToken::getId, candidateIds));
        log.info("Cleaned up {} expired revoked refresh token records", deletedCount);
    }

    private Date toDate(LocalDateTime localDateTime) {
        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }
}

