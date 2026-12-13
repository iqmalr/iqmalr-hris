package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.constant.LeaveStatus;
import com.iqmalr.iqmalrhris.entity.Attendance;
import com.iqmalr.iqmalrhris.entity.Employee;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.model.request.AttendancePointRequest;
import com.iqmalr.iqmalrhris.model.response.AttendanceResponse;
import com.iqmalr.iqmalrhris.repository.AttendanceRepository;
import com.iqmalr.iqmalrhris.repository.LeaveRequestRepository;
import com.iqmalr.iqmalrhris.repository.EmployeeRepository;
import com.iqmalr.iqmalrhris.repository.LocationRepository;
import com.iqmalr.iqmalrhris.service.AttendanceService;
import com.iqmalr.iqmalrhris.service.CurrentUser;
import com.iqmalr.iqmalrhris.service.EmployeeScope;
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
public class AttendanceServiceImpl implements AttendanceService {
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRepository employeeRepository;
    private final LocationRepository locationRepository;
    private final EmployeeScope employeeScope;
    private final CurrentUser currentUser;
    private final Clock clock;

    @Override
    @Transactional
    public AttendanceResponse checkIn(AttendancePointRequest request) {
        UserAccount actor = currentUser.get();
        Employee employee = profileOf(actor);
        LocalDate today = LocalDate.now(clock);
        if (leaveRequestRepository.existsOverlap(employee.getId(), List.of(LeaveStatus.APPROVED), today, today)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, Constant.ON_APPROVED_LEAVE);
        }
        requireAccurate(request);
        UUID office = locationRepository.findOfficeWithin(employee.getTenantId(), request.latitude(), request.longitude())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, Constant.OUTSIDE_GEOFENCE));
        try {
            return AttendanceResponse.from(attendanceRepository.saveAndFlush(Attendance.builder()
                    .tenantId(employee.getTenantId())
                    .employeeId(employee.getId())
                    .checkInAt(LocalDateTime.now(clock))
                    .checkInLatitude(request.latitude())
                    .checkInLongitude(request.longitude())
                    .checkInAccuracyMeters(request.accuracyMeters())
                    .checkInLocationId(office)
                    .build()));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, Constant.ALREADY_CHECKED_IN);
        }
    }

    @Override
    @Transactional
    public AttendanceResponse checkOut(AttendancePointRequest request) {
        Employee employee = profileOf(currentUser.get());
        requireAccurate(request);
        Attendance open = attendanceRepository.findByEmployeeIdAndCheckOutAtIsNull(employee.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, Constant.NOT_CHECKED_IN));
        open.setCheckOutAt(LocalDateTime.now(clock));
        open.setCheckOutLatitude(request.latitude());
        open.setCheckOutLongitude(request.longitude());
        open.setCheckOutAccuracyMeters(request.accuracyMeters());
        open.setCheckOutInOffice(locationRepository.findOfficeWithin(employee.getTenantId(), request.latitude(), request.longitude()).isPresent());
        return AttendanceResponse.from(open);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AttendanceResponse> list(UUID employeeId, LocalDate from, LocalDate to, Pageable pageable) {
        UserAccount actor = currentUser.get();
        UUID tenantId = actor.getTenant().getId();
        LocalDate today = LocalDate.now(clock);
        LocalDateTime start = (from == null ? today.minusDays(Constant.DEFAULT_LIST_DAYS) : from).atStartOfDay();
        LocalDateTime end = (to == null ? today : to).plusDays(1).atStartOfDay();

        List<UUID> visible = employeeScope.visibleIds(actor);
        if (employeeId != null) {
            if (visible != null && !visible.contains(employeeId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.EMPLOYEE_NOT_FOUND);
            }
            visible = List.of(employeeId);
        }
        if (visible == null) {
            return attendanceRepository.search(tenantId, start, end, pageable).map(AttendanceResponse::from);
        }
        if (visible.isEmpty()) {
            return Page.empty(pageable);
        }
        return attendanceRepository.searchByEmployees(tenantId, visible, start, end, pageable).map(AttendanceResponse::from);
    }

    private Employee profileOf(UserAccount actor) {
        return employeeRepository.findByUserId(actor.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, Constant.NO_PROFILE));
    }

    private static void requireAccurate(AttendancePointRequest request) {
        if (request.accuracyMeters() > Constant.MAX_ACCURACY_METERS) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, Constant.ACCURACY_TOO_LOW);
        }
    }
}
