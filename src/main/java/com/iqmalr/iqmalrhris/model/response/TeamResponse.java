package com.iqmalr.iqmalrhris.model.response;

import com.iqmalr.iqmalrhris.entity.Team;

import java.util.UUID;

public record TeamResponse(UUID id, String name, UUID managerId) {
    public static TeamResponse from(Team t) {
        return new TeamResponse(t.getId(), t.getName(), t.getManagerId());
    }
}
