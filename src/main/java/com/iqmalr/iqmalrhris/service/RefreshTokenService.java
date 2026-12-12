package com.iqmalr.iqmalrhris.service;

public interface RefreshTokenService {
    String issue(String username);

    String consume(String token);

    void revoke(String token);
}
