package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.model.request.SetTargetRequest;
import com.iqmalr.iqmalrhris.model.response.TargetResponse;

public interface TargetService {
    TargetResponse set(SetTargetRequest request);
}
