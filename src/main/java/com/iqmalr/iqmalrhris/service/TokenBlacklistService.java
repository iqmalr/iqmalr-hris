package com.iqmalr.iqmalrhris.service;

public interface TokenBlacklistService {
    void blackListToken(String token, long expirationTimeMillis);

    boolean isTokenBlacklisted(String token);

    void revokeUser(String username);

    boolean isUserRevoked(String username);
}
