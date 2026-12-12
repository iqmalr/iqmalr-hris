package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.model.request.ChangePasswordRequest;
import com.iqmalr.iqmalrhris.model.response.UserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface UserService {
    Page<UserResponse> list(Pageable pageable);

    void deactivate(UUID id);

    void changePassword(UUID id, ChangePasswordRequest request);
}
