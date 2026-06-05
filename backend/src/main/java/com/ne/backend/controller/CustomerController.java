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

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Tag(name = "Customer Management")
public class CustomerController {

    private final CustomerService customerService;

    @Operation(summary = "Register a new customer")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR')")
    @PostMapping
    public ApiResponse<CustomerResponse> create(@Valid @RequestBody CustomerRequest request) {
        return ApiResponse.<CustomerResponse>builder()
                .success(true).message("Customer registered").data(customerService.create(request)).build();
    }

    @Operation(summary = "Get all customers")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE')")
    @GetMapping
    public ApiResponse<List<CustomerResponse>> getAll() {
        return ApiResponse.<List<CustomerResponse>>builder()
                .success(true).data(customerService.getAll()).build();
    }

    @Operation(summary = "Get customer by ID")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/{id}")
    public ApiResponse<CustomerResponse> getById(@PathVariable Long id) {
        return ApiResponse.<CustomerResponse>builder()
                .success(true).data(customerService.getById(id)).build();
    }

    @Operation(summary = "Update customer details")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_OPERATOR')")
    @PutMapping("/{id}")
    public ApiResponse<CustomerResponse> update(@PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
        return ApiResponse.<CustomerResponse>builder()
                .success(true).message("Customer updated").data(customerService.update(id, request)).build();
    }

    @Operation(summary = "Activate or deactivate a customer")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PatchMapping("/{id}/status")
    public ApiResponse<CustomerResponse> updateStatus(@PathVariable Long id, @RequestParam CustomerStatus status) {
        return ApiResponse.<CustomerResponse>builder()
                .success(true).message("Status updated").data(customerService.updateStatus(id, status)).build();
    }
}
