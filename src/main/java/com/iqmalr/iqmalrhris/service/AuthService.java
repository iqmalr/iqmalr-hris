package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.model.request.AuthRequest;
import com.iqmalr.iqmalrhris.model.response.AuthResponse;
import com.iqmalr.iqmalrhris.model.response.LogoutResponse;

public interface AuthService {
    AuthResponse login(AuthRequest authRequest);

    AuthResponse refresh(String refreshToken);

    LogoutResponse logout(String authorizationHeader, String refreshToken);
}
