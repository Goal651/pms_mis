package com.ne.backend.controller;

import com.ne.backend.dto.ApiResponse;
import com.ne.backend.dto.PayrollRequest;
import com.ne.backend.dto.PayslipResponse;
import com.ne.backend.entity.Employee;
import com.ne.backend.entity.User;
import com.ne.backend.exception.ResourceNotFoundException;
import com.ne.backend.repository.EmployeeRepository;
import com.ne.backend.repository.UserRepository;
import com.ne.backend.service.PayrollService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Payroll Management", description = "Endpoints for payroll processing and payslip management")
@SecurityRequirement(name = "bearerAuth")
public class PayrollController {

    private final PayrollService payrollService;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;

    @Operation(summary = "Process payroll for a given month/year (MANAGER only)")
    @PreAuthorize("hasRole('MANAGER')")
    @PostMapping("/process")
    public ApiResponse<List<PayslipResponse>> processPayroll(
            @Valid @RequestBody PayrollRequest request
    ) {
        log.info("Processing payroll request for {}/{}", request.getMonth(), request.getYear());
        List<PayslipResponse> payslips = payrollService.processPayroll(request.getMonth(), request.getYear());
        return ApiResponse.<List<PayslipResponse>>builder()
                .success(true)
                .message("Payroll processed successfully for " + request.getMonth() + "/" + request.getYear())
                .data(payslips)
                .build();
    }

    @Operation(summary = "Approve payroll for a given month/year (ADMIN only)")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/approve")
    public ApiResponse<List<PayslipResponse>> approvePayroll(
            @Valid @RequestBody PayrollRequest request
    ) {
        log.info("Approving payroll for {}/{}", request.getMonth(), request.getYear());
        List<PayslipResponse> approved = payrollService.approvePayroll(request.getMonth(), request.getYear());
        return ApiResponse.<List<PayslipResponse>>builder()
                .success(true)
                .message("Payroll approved successfully for " + request.getMonth() + "/" + request.getYear())
                .data(approved)
                .build();
    }

    @Operation(summary = "Get all payslips for a given month/year (MANAGER, ADMIN)")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    @GetMapping
    public ApiResponse<List<PayslipResponse>> getPayroll(
            @RequestParam Integer month,
            @RequestParam Integer year
    ) {
        return ApiResponse.<List<PayslipResponse>>builder()
                .success(true)
                .message("Payroll retrieved successfully")
                .data(payrollService.getPayrollByMonthYear(month, year))
                .build();
    }

    @Operation(summary = "Get payslip by ID (MANAGER, ADMIN, EMPLOYEE - own only)")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN','EMPLOYEE')")
    @GetMapping("/{id}")
    public ApiResponse<PayslipResponse> getPayslipById(@PathVariable Long id) {
        return ApiResponse.<PayslipResponse>builder()
                .success(true)
                .message("Payslip retrieved successfully")
                .data(payrollService.getPayslipById(id))
                .build();
    }

    @Operation(summary = "Get my payslips (EMPLOYEE: view own payslips)")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/my-payslips")
    public ApiResponse<List<PayslipResponse>> getMyPayslips(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Employee employee = resolveEmployee(userDetails.getUsername());
        return ApiResponse.<List<PayslipResponse>>builder()
                .success(true)
                .message("Your payslips retrieved successfully")
                .data(payrollService.getMyPayslips(employee.getId()))
                .build();
    }

    @Operation(summary = "Get my pending salary payments (EMPLOYEE)")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/my-pending")
    public ApiResponse<List<PayslipResponse>> getMyPending(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Employee employee = resolveEmployee(userDetails.getUsername());
        return ApiResponse.<List<PayslipResponse>>builder()
                .success(true)
                .message("Pending payslips retrieved")
                .data(payrollService.getPendingPayslipsByEmployee(employee.getId()))
                .build();
    }

    private Employee resolveEmployee(String email) {
        return employeeRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Employee profile not found for: " + email));
    }
}
