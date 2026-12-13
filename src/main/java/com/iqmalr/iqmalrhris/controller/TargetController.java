package com.iqmalr.iqmalrhris.controller;

import com.iqmalr.iqmalrhris.constant.ApiBash;
import com.iqmalr.iqmalrhris.constant.Roles;
import com.iqmalr.iqmalrhris.model.request.SetTargetRequest;
import com.iqmalr.iqmalrhris.model.response.CommonResponse;
import com.iqmalr.iqmalrhris.model.response.TargetResponse;
import com.iqmalr.iqmalrhris.service.TargetService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Target")
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiBash.TARGETS)
@PreAuthorize(Roles.ADMIN_OR_MANAGER)
public class TargetController {
    private final TargetService targetService;

    @PutMapping
    public ResponseEntity<CommonResponse<TargetResponse>> set(@Valid @RequestBody SetTargetRequest request) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_UPDATE, targetService.set(request));
    }
}
