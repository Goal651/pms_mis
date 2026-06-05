package com.ne.backend.controller;

import com.ne.backend.dto.ApiResponse;
import com.ne.backend.dto.BillResponse;
import com.ne.backend.service.BillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Bill generation  — ROLE_FINANCE
 * Bill approval    — ROLE_ADMIN, ROLE_FINANCE
 * Viewing bills    — ROLE_ADMIN, ROLE_FINANCE, ROLE_CUSTOMER
 *
 * ROLE_CUSTOMER can only view (their own) bills — not generate or approve.
 */
@RestController
@RequestMapping("/api/bills")
@RequiredArgsConstructor
@Tag(name = "Bill Management", description = "ROLE_FINANCE: generate and approve bills | ROLE_ADMIN: approve bills | ROLE_CUSTOMER: view bills")
public class BillController {

    private final BillService billService;

    @Operation(summary = "Generate a bill from a meter reading [FINANCE]")
    @PreAuthorize("hasAuthority('ROLE_FINANCE')")
    @PostMapping("/generate/{meterReadingId}")
    public ApiResponse<BillResponse> generate(@PathVariable Long meterReadingId) {
        return ApiResponse.<BillResponse>builder()
                .success(true).message("Bill generated")
                .data(billService.generateBill(meterReadingId)).build();
    }

    @Operation(summary = "Approve a bill [ADMIN, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @PatchMapping("/{id}/approve")
    public ApiResponse<BillResponse> approve(@PathVariable Long id) {
        return ApiResponse.<BillResponse>builder()
                .success(true).message("Bill approved")
                .data(billService.approveBill(id)).build();
    }

    @Operation(summary = "Get all bills [ADMIN, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @GetMapping
    public ApiResponse<List<BillResponse>> getAll() {
        return ApiResponse.<List<BillResponse>>builder()
                .success(true).data(billService.getAll()).build();
    }

    @Operation(summary = "Get bill by ID [ADMIN, FINANCE, CUSTOMER]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/{id}")
    public ApiResponse<BillResponse> getById(@PathVariable Long id) {
        return ApiResponse.<BillResponse>builder()
                .success(true).data(billService.getBillById(id)).build();
    }

    @Operation(summary = "Get bill by reference [ADMIN, FINANCE, CUSTOMER]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/ref/{reference}")
    public ApiResponse<BillResponse> getByRef(@PathVariable String reference) {
        return ApiResponse.<BillResponse>builder()
                .success(true).data(billService.getByReference(reference)).build();
    }

    @Operation(summary = "Get all bills for a customer [ADMIN, FINANCE, CUSTOMER]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/customer/{customerId}")
    public ApiResponse<List<BillResponse>> getByCustomer(@PathVariable Long customerId) {
        return ApiResponse.<List<BillResponse>>builder()
                .success(true).data(billService.getByCustomer(customerId)).build();
    }
}
