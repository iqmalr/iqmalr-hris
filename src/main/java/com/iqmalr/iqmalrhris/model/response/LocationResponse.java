package com.iqmalr.iqmalrhris.model.response;

import com.iqmalr.iqmalrhris.entity.Location;

import java.util.UUID;

public record LocationResponse(UUID id, String type, String name, String address, double latitude, double longitude, int radiusMeters, UUID createdBy) {
    public static LocationResponse from(Location l) {
        return new LocationResponse(l.getId(), l.getType().name(), l.getName(), l.getAddress(), l.getLatitude(), l.getLongitude(), l.getRadiusMeters(), l.getCreatedBy());
    }
}
