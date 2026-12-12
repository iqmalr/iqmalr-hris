package com.iqmalr.iqmalrhris.controller;

import com.iqmalr.iqmalrhris.constant.ApiBash;
import com.iqmalr.iqmalrhris.constant.Roles;
import com.iqmalr.iqmalrhris.model.request.ChangePasswordRequest;
import com.iqmalr.iqmalrhris.model.request.CreateUserRequest;
import com.iqmalr.iqmalrhris.model.response.CommonResponse;
import com.iqmalr.iqmalrhris.model.response.UserResponse;
import com.iqmalr.iqmalrhris.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Users")
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiBash.USERS)
public class UserController {
    private final UserService userService;

    @PreAuthorize(Roles.TENANT_ADMIN)
    @PostMapping
    public ResponseEntity<CommonResponse<UserResponse>> create(@Valid @RequestBody CreateUserRequest request) {
        return CommonResponse.of(HttpStatus.CREATED, ApiBash.SUCCESS_CREATE, userService.create(request));
    }

    @PreAuthorize(Roles.TENANT_ADMIN)
    @GetMapping
    public ResponseEntity<CommonResponse<List<UserResponse>>> list(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return CommonResponse.page(ApiBash.SUCCESS_GET, userService.list(Paging.of(page, size)));
    }

    @PreAuthorize(Roles.TENANT_ADMIN)
    @PatchMapping(ApiBash.DEACTIVATE)
    public ResponseEntity<CommonResponse<Void>> deactivate(@PathVariable UUID id) {
        userService.deactivate(id);
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_DEACTIVATE, null);
    }

    @PatchMapping(ApiBash.PASSWORD)
    public ResponseEntity<CommonResponse<Void>> changePassword(@PathVariable UUID id, @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(id, request);
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_PASSWORD, null);
    }
}
