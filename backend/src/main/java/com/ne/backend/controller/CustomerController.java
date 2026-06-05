package com.ne.backend.controller;

import com.ne.backend.dto.ApiResponse;
import com.ne.backend.dto.CustomerRequest;
import com.ne.backend.dto.CustomerResponse;
import com.ne.backend.enums.CustomerStatus;
import com.ne.backend.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Customer registration and management.
 * Registration and updates — ROLE_ADMIN (manages users)
 * Status changes           — ROLE_ADMIN
 * Viewing                  — ROLE_ADMIN, ROLE_FINANCE, ROLE_OPERATOR
 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Tag(name = "Customer Management", description = "ROLE_ADMIN: register and manage customers")
public class CustomerController {

    private final CustomerService customerService;

    @Operation(summary = "Register a new customer [ADMIN]")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PostMapping
    public ApiResponse<CustomerResponse> create(@Valid @RequestBody CustomerRequest request) {
        return ApiResponse.<CustomerResponse>builder()
                .success(true).message("Customer registered")
                .data(customerService.create(request)).build();
    }

    @Operation(summary = "Update customer details [ADMIN]")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PutMapping("/{id}")
    public ApiResponse<CustomerResponse> update(@PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
        return ApiResponse.<CustomerResponse>builder()
                .success(true).message("Customer updated")
                .data(customerService.update(id, request)).build();
    }

    @Operation(summary = "Activate or deactivate a customer [ADMIN]")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PatchMapping("/{id}/status")
    public ApiResponse<CustomerResponse> updateStatus(@PathVariable Long id, @RequestParam CustomerStatus status) {
        return ApiResponse.<CustomerResponse>builder()
                .success(true).message("Customer status updated")
                .data(customerService.updateStatus(id, status)).build();
    }

    @Operation(summary = "Get all customers [ADMIN, FINANCE, OPERATOR]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE', 'ROLE_OPERATOR')")
    @GetMapping
    public ApiResponse<List<CustomerResponse>> getAll() {
        return ApiResponse.<List<CustomerResponse>>builder()
                .success(true).data(customerService.getAll()).build();
    }

    @Operation(summary = "Get customer by ID [ADMIN, FINANCE, OPERATOR, CUSTOMER]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE', 'ROLE_OPERATOR', 'ROLE_CUSTOMER')")
    @GetMapping("/{id}")
    public ApiResponse<CustomerResponse> getById(@PathVariable Long id) {
        return ApiResponse.<CustomerResponse>builder()
                .success(true).data(customerService.getById(id)).build();
    }
}
