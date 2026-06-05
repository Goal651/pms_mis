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

@RestController
@RequestMapping("/api/meter-readings")
@RequiredArgsConstructor
@Tag(name = "Meter Readings")
public class MeterReadingController {

    private final MeterReadingService meterReadingService;

    @Operation(summary = "Capture a monthly meter reading")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR')")
    @PostMapping
    public ApiResponse<MeterReadingResponse> capture(@Valid @RequestBody MeterReadingRequest request) {
        return ApiResponse.<MeterReadingResponse>builder()
                .success(true).message("Meter reading captured").data(meterReadingService.capture(request)).build();
    }

    @Operation(summary = "Get all meter readings")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE')")
    @GetMapping
    public ApiResponse<List<MeterReadingResponse>> getAll() {
        return ApiResponse.<List<MeterReadingResponse>>builder()
                .success(true).data(meterReadingService.getAll()).build();
    }

    @Operation(summary = "Get meter reading by ID")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE')")
    @GetMapping("/{id}")
    public ApiResponse<MeterReadingResponse> getById(@PathVariable Long id) {
        return ApiResponse.<MeterReadingResponse>builder()
                .success(true).data(meterReadingService.getById(id)).build();
    }

    @Operation(summary = "Get all readings for a specific meter")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/meter/{meterId}")
    public ApiResponse<List<MeterReadingResponse>> getByMeter(@PathVariable Long meterId) {
        return ApiResponse.<List<MeterReadingResponse>>builder()
                .success(true).data(meterReadingService.getByMeter(meterId)).build();
    }
}
