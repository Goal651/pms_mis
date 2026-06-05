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

@RestController
@RequestMapping("/api/meters")
@RequiredArgsConstructor
@Tag(name = "Meter Management")
public class MeterController {

    private final MeterService meterService;

    @Operation(summary = "Register a new meter for a customer")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR')")
    @PostMapping
    public ApiResponse<MeterResponse> create(@Valid @RequestBody MeterRequest request) {
        return ApiResponse.<MeterResponse>builder()
                .success(true).message("Meter registered").data(meterService.create(request)).build();
    }

    @Operation(summary = "Get all meters")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE')")
    @GetMapping
    public ApiResponse<List<MeterResponse>> getAll() {
        return ApiResponse.<List<MeterResponse>>builder()
                .success(true).data(meterService.getAll()).build();
    }

    @Operation(summary = "Get meter by ID")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/{id}")
    public ApiResponse<MeterResponse> getById(@PathVariable Long id) {
        return ApiResponse.<MeterResponse>builder()
                .success(true).data(meterService.getById(id)).build();
    }

    @Operation(summary = "Get all meters for a specific customer")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/customer/{customerId}")
    public ApiResponse<List<MeterResponse>> getByCustomer(@PathVariable Long customerId) {
        return ApiResponse.<List<MeterResponse>>builder()
                .success(true).data(meterService.getByCustomer(customerId)).build();
    }

    @Operation(summary = "Activate or deactivate a meter")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PatchMapping("/{id}/status")
    public ApiResponse<MeterResponse> updateStatus(@PathVariable Long id, @RequestParam MeterStatus status) {
        return ApiResponse.<MeterResponse>builder()
                .success(true).message("Meter status updated").data(meterService.updateStatus(id, status)).build();
    }
}
