package com.ne.backend.controller;

import com.ne.backend.dto.ApiResponse;
import com.ne.backend.dto.MeterRequest;
import com.ne.backend.dto.MeterResponse;
import com.ne.backend.enums.MeterStatus;
import com.ne.backend.service.MeterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Meter registration and status — ROLE_ADMIN
 * Viewing meters              — ROLE_ADMIN, ROLE_OPERATOR, ROLE_FINANCE
 * ROLE_CUSTOMER can view their own meters (for context when paying)
 */
@RestController
@RequestMapping("/api/meters")
@RequiredArgsConstructor
@Tag(name = "Meter Management", description = "ROLE_ADMIN: register and manage meters | ROLE_OPERATOR: view meters")
public class MeterController {

    private final MeterService meterService;

    @Operation(summary = "Register a new meter for a customer [ADMIN]")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PostMapping
    public ApiResponse<MeterResponse> create(@Valid @RequestBody MeterRequest request) {
        return ApiResponse.<MeterResponse>builder()
                .success(true).message("Meter registered")
                .data(meterService.create(request)).build();
    }

    @Operation(summary = "Activate or deactivate a meter [ADMIN]")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PatchMapping("/{id}/status")
    public ApiResponse<MeterResponse> updateStatus(@PathVariable Long id, @RequestParam MeterStatus status) {
        return ApiResponse.<MeterResponse>builder()
                .success(true).message("Meter status updated")
                .data(meterService.updateStatus(id, status)).build();
    }

    @Operation(summary = "Get all meters [ADMIN, OPERATOR, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE')")
    @GetMapping
    public ApiResponse<List<MeterResponse>> getAll() {
        return ApiResponse.<List<MeterResponse>>builder()
                .success(true).data(meterService.getAll()).build();
    }

    @Operation(summary = "Get meter by ID [ADMIN, OPERATOR, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE')")
    @GetMapping("/{id}")
    public ApiResponse<MeterResponse> getById(@PathVariable Long id) {
        return ApiResponse.<MeterResponse>builder()
                .success(true).data(meterService.getById(id)).build();
    }

    @Operation(summary = "Get meters by customer [ADMIN, OPERATOR, FINANCE, CUSTOMER]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/customer/{customerId}")
    public ApiResponse<List<MeterResponse>> getByCustomer(@PathVariable Long customerId) {
        return ApiResponse.<List<MeterResponse>>builder()
                .success(true).data(meterService.getByCustomer(customerId)).build();
    }
}
