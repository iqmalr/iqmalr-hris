package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.constant.LocationType;
import com.iqmalr.iqmalrhris.model.request.CreateLocationRequest;
import com.iqmalr.iqmalrhris.model.request.UpdateLocationRequest;
import com.iqmalr.iqmalrhris.model.response.LocationResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface LocationService {
    LocationResponse create(CreateLocationRequest request);

    Page<LocationResponse> list(LocationType type, Pageable pageable);

    LocationResponse get(UUID id);

    LocationResponse update(UUID id, UpdateLocationRequest request);

    void delete(UUID id);
}
