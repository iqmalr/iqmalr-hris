package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.model.request.TeamRequest;
import com.iqmalr.iqmalrhris.model.response.TeamResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface TeamService {
    TeamResponse create(TeamRequest request);

    Page<TeamResponse> list(Pageable pageable);

    TeamResponse update(UUID id, TeamRequest request);
}
