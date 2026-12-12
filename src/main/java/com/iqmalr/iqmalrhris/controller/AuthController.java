package com.iqmalr.iqmalrhris.controller;

import com.iqmalr.iqmalrhris.constant.ApiBash;
import com.iqmalr.iqmalrhris.model.request.AuthRequest;
import com.iqmalr.iqmalrhris.model.request.LogoutRequest;
import com.iqmalr.iqmalrhris.model.request.RefreshRequest;
import com.iqmalr.iqmalrhris.model.response.AuthResponse;
import com.iqmalr.iqmalrhris.model.response.CommonResponse;
import com.iqmalr.iqmalrhris.model.response.LogoutResponse;
import com.iqmalr.iqmalrhris.service.AuthService;
import com.iqmalr.iqmalrhris.service.LoginRateLimiter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Auth")
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiBash.AUTH)
public class AuthController {
    private final AuthService authService;
    private final LoginRateLimiter loginRateLimiter;

    @PostMapping(ApiBash.LOGIN)
    public ResponseEntity<CommonResponse<AuthResponse>> login(@Valid @RequestBody AuthRequest authRequest, HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        loginRateLimiter.checkAllowed(ip);
        try {
            return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_LOGIN, authService.login(authRequest));
        } catch (BadCredentialsException e) {
            loginRateLimiter.recordFailure(ip);
            throw e;
        }
    }

    @PostMapping(ApiBash.REFRESH)
    public ResponseEntity<CommonResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshRequest request) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_REFRESH, authService.refresh(request.refreshToken()));
    }

    @PostMapping(ApiBash.LOGOUT)
    public ResponseEntity<CommonResponse<LogoutResponse>> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader,
            @RequestBody(required = false) LogoutRequest request) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_LOGOUT,
                authService.logout(authorizationHeader, request == null ? null : request.refreshToken()));
    }
}
