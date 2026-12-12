package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.constant.LocationType;
import com.iqmalr.iqmalrhris.constant.VisitStatus;
import com.iqmalr.iqmalrhris.entity.Employee;
import com.iqmalr.iqmalrhris.entity.Location;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.entity.Visit;
import com.iqmalr.iqmalrhris.model.request.AttendancePointRequest;
import com.iqmalr.iqmalrhris.model.request.CompleteVisitRequest;
import com.iqmalr.iqmalrhris.model.request.PlanVisitRequest;
import com.iqmalr.iqmalrhris.model.response.VisitResponse;
import com.iqmalr.iqmalrhris.repository.AttendanceRepository;
import com.iqmalr.iqmalrhris.repository.EmployeeRepository;
import com.iqmalr.iqmalrhris.repository.LocationRepository;
import com.iqmalr.iqmalrhris.repository.VisitRepository;
import com.iqmalr.iqmalrhris.service.CurrentUser;
import com.iqmalr.iqmalrhris.service.EmployeeScope;
import com.iqmalr.iqmalrhris.service.VisitService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VisitServiceImpl implements VisitService {
    private final VisitRepository visitRepository;
    private final EmployeeRepository employeeRepository;
    private final LocationRepository locationRepository;
    private final AttendanceRepository attendanceRepository;
    private final EmployeeScope employeeScope;
    private final CurrentUser currentUser;
    private final Clock clock;

    @Override
    @Transactional
    public VisitResponse plan(PlanVisitRequest request) {
        Employee self = profileOf(currentUser.get());
        if (request.plannedDate().isBefore(LocalDate.now(clock))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, Constant.VISIT_PAST_DATE);
        }
        Location location = locationRepository.findByIdAndTenantId(request.locationId(), self.getTenantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.LOCATION_NOT_FOUND));
        if (location.getType() != LocationType.CLIENT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, Constant.NOT_A_CLIENT_LOCATION);
        }
        return VisitResponse.from(visitRepository.save(Visit.builder()
                .tenantId(self.getTenantId())
                .employeeId(self.getId())
                .locationId(location.getId())
                .plannedDate(request.plannedDate())
                .status(VisitStatus.PLANNED)
                .build()));
    }

    @Override
    @Transactional
    public VisitResponse checkIn(UUID id, AttendancePointRequest request) {
        Employee self = profileOf(currentUser.get());
        Visit visit = own(id, self);
        requireStatus(visit, VisitStatus.PLANNED);
        if (!visit.getPlannedDate().equals(LocalDate.now(clock))) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, Constant.VISIT_NOT_TODAY);
        }
        if (request.accuracyMeters() > Constant.MAX_ACCURACY_METERS) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, Constant.ACCURACY_TOO_LOW);
        }
        if (attendanceRepository.findByEmployeeIdAndCheckOutAtIsNull(self.getId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, Constant.NO_OPEN_ATTENDANCE);
        }
        boolean inside = locationRepository.isWithinRadius(self.getTenantId(), visit.getLocationId(), request.latitude(), request.longitude())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.LOCATION_NOT_FOUND));
        if (!inside) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, Constant.OUTSIDE_VISIT_RADIUS);
        }
        visit.setStatus(VisitStatus.IN_PROGRESS);
        visit.setCheckInAt(LocalDateTime.now(clock));
        visit.setCheckInLatitude(request.latitude());
        visit.setCheckInLongitude(request.longitude());
        visit.setCheckInAccuracyMeters(request.accuracyMeters());
        try {
            return VisitResponse.from(visitRepository.saveAndFlush(visit));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, Constant.VISIT_IN_PROGRESS_EXISTS);
        }
    }

    @Override
    @Transactional
    public VisitResponse complete(UUID id, CompleteVisitRequest request) {
        Visit visit = own(id, profileOf(currentUser.get()));
        requireStatus(visit, VisitStatus.IN_PROGRESS);
        visit.setStatus(VisitStatus.COMPLETED);
        visit.setCompletedAt(LocalDateTime.now(clock));
        visit.setNotes(request == null ? null : request.notes());
        return VisitResponse.from(visit);
    }

    @Override
    @Transactional
    public VisitResponse cancel(UUID id) {
        Visit visit = own(id, profileOf(currentUser.get()));
        requireStatus(visit, VisitStatus.PLANNED);
        visit.setStatus(VisitStatus.CANCELLED);
        return VisitResponse.from(visit);
    }

    @Override
    @Transactional(readOnly = true)
    public VisitResponse get(UUID id) {
        UserAccount actor = currentUser.get();
        Visit visit = visitRepository.findByIdAndTenantId(id, actor.getTenant().getId()).orElseThrow(VisitServiceImpl::notFound);
        List<UUID> visible = employeeScope.visibleIds(actor);
        if (visible != null && !visible.contains(visit.getEmployeeId())) {
            throw notFound();
        }
        return VisitResponse.from(visit);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<VisitResponse> list(UUID employeeId, LocalDate from, LocalDate to, Pageable pageable) {
        UserAccount actor = currentUser.get();
        UUID tenantId = actor.getTenant().getId();
        LocalDate today = LocalDate.now(clock);
        LocalDate start = from == null ? today.minusDays(Constant.DEFAULT_LIST_DAYS) : from;
        LocalDate end = to == null ? today.plusDays(Constant.DEFAULT_LIST_DAYS) : to;

        List<UUID> visible = employeeScope.visibleIds(actor);
        if (employeeId != null) {
            if (visible != null && !visible.contains(employeeId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.EMPLOYEE_NOT_FOUND);
            }
            visible = List.of(employeeId);
        }
        if (visible == null) {
            return visitRepository.search(tenantId, start, end, pageable).map(VisitResponse::from);
        }
        if (visible.isEmpty()) {
            return Page.empty(pageable);
        }
        return visitRepository.searchByEmployees(tenantId, visible, start, end, pageable).map(VisitResponse::from);
    }

    private Visit own(UUID id, Employee self) {
        Visit visit = visitRepository.findByIdAndTenantId(id, self.getTenantId()).orElseThrow(VisitServiceImpl::notFound);
        if (!visit.getEmployeeId().equals(self.getId())) {
            throw notFound();
        }
        return visit;
    }

    private Employee profileOf(UserAccount actor) {
        return employeeRepository.findByUserId(actor.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, Constant.NO_PROFILE));
    }

    private static void requireStatus(Visit visit, VisitStatus expected) {
        if (visit.getStatus() != expected) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, Constant.VISIT_BAD_STATE);
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.VISIT_NOT_FOUND);
    }
}
