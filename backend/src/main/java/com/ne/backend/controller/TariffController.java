package com.ne.backend.controller;

import com.ne.backend.dto.ApiResponse;
import com.ne.backend.dto.TariffRequest;
import com.ne.backend.dto.TariffResponse;
import com.ne.backend.enums.MeterType;
import com.ne.backend.service.TariffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Tariff configuration — ROLE_ADMIN only.
 * Reading tariffs is also accessible to ROLE_FINANCE and ROLE_OPERATOR
 * so they can understand billing context, but only ADMIN can write.
 */
@RestController
@RequestMapping("/api/tariffs")
@RequiredArgsConstructor
@Tag(name = "Tariff Management", description = "ROLE_ADMIN: configure tariffs")
public class TariffController {

    private final TariffService tariffService;

    @Operation(summary = "Create a versioned tariff with a future effective date [ADMIN]")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PostMapping
    public ApiResponse<TariffResponse> create(@Valid @RequestBody TariffRequest request) {
        return ApiResponse.<TariffResponse>builder()
                .success(true).message("Tariff created")
                .data(tariffService.create(request)).build();
    }

    @Operation(summary = "Deactivate a tariff [ADMIN]")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PatchMapping("/{id}/deactivate")
    public ApiResponse<TariffResponse> deactivate(@PathVariable Long id) {
        return ApiResponse.<TariffResponse>builder()
                .success(true).message("Tariff deactivated")
                .data(tariffService.deactivate(id)).build();
    }

    @Operation(summary = "Get all tariffs [ADMIN, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @GetMapping
    public ApiResponse<List<TariffResponse>> getAll() {
        return ApiResponse.<List<TariffResponse>>builder()
                .success(true).data(tariffService.getAll()).build();
    }

    @Operation(summary = "Get tariff by ID [ADMIN, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @GetMapping("/{id}")
    public ApiResponse<TariffResponse> getById(@PathVariable Long id) {
        return ApiResponse.<TariffResponse>builder()
                .success(true).data(tariffService.getById(id)).build();
    }

    @Operation(summary = "Get active tariffs by meter type [ADMIN, FINANCE, OPERATOR]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE', 'ROLE_OPERATOR')")
    @GetMapping("/type/{meterType}")
    public ApiResponse<List<TariffResponse>> getByMeterType(@PathVariable MeterType meterType) {
        return ApiResponse.<List<TariffResponse>>builder()
                .success(true).data(tariffService.getByMeterType(meterType)).build();
    }
}
