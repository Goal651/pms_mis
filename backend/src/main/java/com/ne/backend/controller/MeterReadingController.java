package com.ne.backend.controller;

import com.ne.backend.dto.ApiResponse;
import com.ne.backend.dto.MeterReadingRequest;
import com.ne.backend.dto.MeterReadingResponse;
import com.ne.backend.service.MeterReadingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Meter reading capture — ROLE_OPERATOR only.
 * Viewing readings is available to ADMIN and FINANCE for billing context.
 */
@RestController
@RequestMapping("/api/meter-readings")
@RequiredArgsConstructor
@Tag(name = "Meter Readings", description = "ROLE_OPERATOR: capture meter readings")
public class MeterReadingController {

    private final MeterReadingService meterReadingService;

    @Operation(summary = "Capture a monthly meter reading [OPERATOR]")
    @PreAuthorize("hasAuthority('ROLE_OPERATOR')")
    @PostMapping
    public ApiResponse<MeterReadingResponse> capture(@Valid @RequestBody MeterReadingRequest request) {
        return ApiResponse.<MeterReadingResponse>builder()
                .success(true).message("Meter reading captured")
                .data(meterReadingService.capture(request)).build();
    }

    @Operation(summary = "Get all meter readings [ADMIN, OPERATOR, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE')")
    @GetMapping
    public ApiResponse<List<MeterReadingResponse>> getAll() {
        return ApiResponse.<List<MeterReadingResponse>>builder()
                .success(true).data(meterReadingService.getAll()).build();
    }

    @Operation(summary = "Get meter reading by ID [ADMIN, OPERATOR, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE')")
    @GetMapping("/{id}")
    public ApiResponse<MeterReadingResponse> getById(@PathVariable Long id) {
        return ApiResponse.<MeterReadingResponse>builder()
                .success(true).data(meterReadingService.getById(id)).build();
    }

    @Operation(summary = "Get all readings for a meter [ADMIN, OPERATOR, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE')")
    @GetMapping("/meter/{meterId}")
    public ApiResponse<List<MeterReadingResponse>> getByMeter(@PathVariable Long meterId) {
        return ApiResponse.<List<MeterReadingResponse>>builder()
                .success(true).data(meterReadingService.getByMeter(meterId)).build();
    }
}
