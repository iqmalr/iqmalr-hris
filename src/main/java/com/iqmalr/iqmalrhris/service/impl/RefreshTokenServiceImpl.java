package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.security.TokenHash;
import com.iqmalr.iqmalrhris.service.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final StringRedisTemplate redis;
    @Value("${iqmalrhris.refresh-expiration}")
    private long ttlMillis;

    @Override
    public String issue(String username) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        redis.opsForValue().set(key(token), username, ttlMillis, TimeUnit.MILLISECONDS);
        return token;
    }

    @Override
    public String consume(String token) {

        String username = token == null ? null : redis.opsForValue().getAndDelete(key(token));
        if (username == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, Constant.REFRESH_TOKEN_INVALID);
        }
        return username;
    }

    @Override
    public void revoke(String token) {
        if (token != null) {
            redis.delete(key(token));
        }
    }

    private static String key(String token) {
        return Constant.REFRESH_KEY_PREFIX + TokenHash.sha256(token);
    }
}
