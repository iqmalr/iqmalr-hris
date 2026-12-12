package com.iqmalr.iqmalrhris.controller;

import com.iqmalr.iqmalrhris.constant.ApiBash;
import com.iqmalr.iqmalrhris.constant.Roles;
import com.iqmalr.iqmalrhris.model.request.TeamRequest;
import com.iqmalr.iqmalrhris.model.response.CommonResponse;
import com.iqmalr.iqmalrhris.model.response.TeamResponse;
import com.iqmalr.iqmalrhris.service.TeamService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Teams")
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiBash.TEAMS)
public class TeamController {
    private final TeamService teamService;

    @PreAuthorize(Roles.TENANT_ADMIN)
    @PostMapping
    public ResponseEntity<CommonResponse<TeamResponse>> create(@Valid @RequestBody TeamRequest request) {
        return CommonResponse.of(HttpStatus.CREATED, ApiBash.SUCCESS_CREATE, teamService.create(request));
    }

    @PreAuthorize(Roles.ADMIN_OR_MANAGER)
    @GetMapping
    public ResponseEntity<CommonResponse<List<TeamResponse>>> list(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return CommonResponse.page(ApiBash.SUCCESS_GET, teamService.list(Paging.of(page, size)));
    }

    @PreAuthorize(Roles.TENANT_ADMIN)
    @PutMapping(ApiBash.BY_ID)
    public ResponseEntity<CommonResponse<TeamResponse>> update(@PathVariable UUID id, @Valid @RequestBody TeamRequest request) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_UPDATE, teamService.update(id, request));
    }
}
