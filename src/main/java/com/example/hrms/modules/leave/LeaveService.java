package com.example.hrms.modules.leave;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class LeaveService {

    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository balanceRepository;
    private final LeaveRequestRepository requestRepository;

    public LeaveService(LeaveTypeRepository leaveTypeRepository,
                        LeaveBalanceRepository balanceRepository,
                        LeaveRequestRepository requestRepository) {
        this.leaveTypeRepository = leaveTypeRepository;
        this.balanceRepository = balanceRepository;
        this.requestRepository = requestRepository;
    }

    @Transactional
    public LeaveRequest apply(LeaveRequest request) {
        if (request.getFromDate() == null || request.getToDate() == null
                || request.getToDate().isBefore(request.getFromDate())) {
            throw new ApiException("Invalid leave date range");
        }
        LeaveType type = leaveTypeRepository.findById(request.getLeaveTypeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Leave type not found"));
        BigDecimal days = BigDecimal.valueOf(
                ChronoUnit.DAYS.between(request.getFromDate(), request.getToDate()) + 1);
        request.setDays(days);
        request.setStatus("PENDING");
        LeaveRequest saved = requestRepository.save(request);

        int year = request.getFromDate().getYear();
        LeaveBalance balance = balanceRepository.findByTenantIdAndEmployeeIdAndLeaveTypeIdAndYear(
                TenantContext.currentTenant(), request.getEmployeeId(), request.getLeaveTypeId(), year)
                .orElseGet(() -> {
                    LeaveBalance created = new LeaveBalance();
                    created.setEmployeeId(request.getEmployeeId());
                    created.setLeaveTypeId(request.getLeaveTypeId());
                    created.setYear(year);
                    created.setAccrued(type.getAnnualQuota() == null ? BigDecimal.ZERO : type.getAnnualQuota());
                    return created;
                });
        balance.setPending(balance.getPending().add(days));
        balanceRepository.save(balance);
        return saved;
    }

    @Transactional
    public LeaveRequest approve(Long id, Long approverId, String remarks) {
        LeaveRequest request = require(id);
        if (!"PENDING".equalsIgnoreCase(request.getStatus())) {
            throw new ApiException("Only pending leave requests can be approved");
        }
        request.setStatus("APPROVED");
        request.setApproverId(approverId);
        request.setRemarks(remarks);
        request.setActionedAt(LocalDateTime.now());
        LeaveRequest saved = requestRepository.save(request);
        adjustBalance(request, request.getDays().negate(), request.getDays().negate());
        return saved;
    }

    @Transactional
    public LeaveRequest reject(Long id, Long approverId, String remarks) {
        LeaveRequest request = require(id);
        if (!"PENDING".equalsIgnoreCase(request.getStatus())) {
            throw new ApiException("Only pending leave requests can be rejected");
        }
        request.setStatus("REJECTED");
        request.setApproverId(approverId);
        request.setRemarks(remarks);
        request.setActionedAt(LocalDateTime.now());
        LeaveRequest saved = requestRepository.save(request);
        adjustBalance(request, BigDecimal.ZERO, request.getDays().negate());
        return saved;
    }

    @Transactional(readOnly = true)
    public LeaveRequest require(Long id) {
        LeaveRequest request = requestRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Leave request not found"));
        if (!TenantContext.currentTenant().equals(request.getTenantId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Leave request not found");
        }
        return request;
    }

    @Transactional(readOnly = true)
    public List<LeaveRequest> byEmployee(Long employeeId) {
        return requestRepository.findByTenantIdAndEmployeeId(TenantContext.currentTenant(), employeeId);
    }

    private void adjustBalance(LeaveRequest request, BigDecimal usedDelta, BigDecimal pendingDelta) {
        int year = request.getFromDate().getYear();
        balanceRepository.findByTenantIdAndEmployeeIdAndLeaveTypeIdAndYear(
                        TenantContext.currentTenant(), request.getEmployeeId(), request.getLeaveTypeId(), year)
                .ifPresent(balance -> {
                    balance.setUsed(balance.getUsed().add(usedDelta));
                    balance.setPending(balance.getPending().add(pendingDelta));
                    balanceRepository.save(balance);
                });
    }
}
