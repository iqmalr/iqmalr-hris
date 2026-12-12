package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.model.request.AuthRequest;
import com.iqmalr.iqmalrhris.model.response.AuthResponse;
import com.iqmalr.iqmalrhris.model.response.LogoutResponse;
import com.iqmalr.iqmalrhris.repository.UserAccountRepository;
import com.iqmalr.iqmalrhris.security.JwtTokenProvider;
import com.iqmalr.iqmalrhris.service.AuthService;
import com.iqmalr.iqmalrhris.service.RefreshTokenService;
import com.iqmalr.iqmalrhris.service.TokenBlacklistService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistService tokenBlacklistService;
    private final RefreshTokenService refreshTokenService;
    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository userAccountRepository;

    @Override
    public AuthResponse login(AuthRequest authRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(authRequest.getUsername(), authRequest.getPassword())
        );
        return tokens((UserAccount) authentication.getPrincipal());
    }

    @Override
    public AuthResponse refresh(String refreshToken) {
        String username = refreshTokenService.consume(refreshToken);

        UserAccount user = userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, Constant.REFRESH_TOKEN_INVALID));
        return tokens(user);
    }

    @Override
    public LogoutResponse logout(String authorizationHeader, String refreshToken) {
        String token = jwtTokenProvider.resolveToken(authorizationHeader);
        if (token == null || !jwtTokenProvider.validateToken(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, Constant.TOKEN_INVALID);
        }
        long expirationTime = jwtTokenProvider.getExpirationTime(token);
        tokenBlacklistService.blackListToken(token, expirationTime);
        refreshTokenService.revoke(refreshToken);
        return LogoutResponse.builder()
                .message(Constant.LOGOUT_SUCCESS_MESSAGE)
                .expiredIn(expirationTime)
                .build();
    }

    private AuthResponse tokens(UserAccount user) {
        String role = user.getRole().name();
        return AuthResponse.builder()
                .accessToken(jwtTokenProvider.generateToken(user.getUsername(), role))
                .refreshToken(refreshTokenService.issue(user.getUsername()))
                .role(role)
                .build();
    }
}
