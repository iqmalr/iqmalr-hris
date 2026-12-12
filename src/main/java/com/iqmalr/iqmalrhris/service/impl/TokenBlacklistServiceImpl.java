package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.security.TokenHash;
import com.iqmalr.iqmalrhris.service.TokenBlacklistService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class TokenBlacklistServiceImpl implements TokenBlacklistService {
    private final StringRedisTemplate stringRedisTemplate;

    @Value("${iqmalrhris.expiration}")
    private long accessTtlMillis;

    @Override
    public void blackListToken(String token, long expirationTimeMillis) {
        stringRedisTemplate.opsForValue().set(TokenHash.sha256(token), Constant.BLACKLISTED_VALUE, expirationTimeMillis, TimeUnit.MILLISECONDS);
    }

    @Override
    public boolean isTokenBlacklisted(String token) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(TokenHash.sha256(token)));
    }

    @Override
    public void revokeUser(String username) {
        stringRedisTemplate.opsForValue().set(Constant.USER_REVOKED_KEY_PREFIX + username, Constant.BLACKLISTED_VALUE, accessTtlMillis, TimeUnit.MILLISECONDS);
    }

    @Override
    public boolean isUserRevoked(String username) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(Constant.USER_REVOKED_KEY_PREFIX + username));
    }
}
