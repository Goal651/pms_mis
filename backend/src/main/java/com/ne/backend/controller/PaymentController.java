package com.ne.backend.controller;

import com.ne.backend.dto.ApiResponse;
import com.ne.backend.dto.PaymentRequest;
import com.ne.backend.dto.PaymentResponse;
import com.ne.backend.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Payment recording — ROLE_CUSTOMER (pays their own bills)
 * Payment approval  — ROLE_FINANCE
 * View all payments — ROLE_ADMIN, ROLE_FINANCE
 * View own payments — ROLE_CUSTOMER
 */
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payment Processing", description = "ROLE_CUSTOMER: pay bills | ROLE_FINANCE: approve payments | ROLE_ADMIN/FINANCE: view all")
public class PaymentController {

    private final PaymentService paymentService;

    @Operation(summary = "Record a payment against a bill [CUSTOMER]")
    @PreAuthorize("hasAuthority('ROLE_CUSTOMER')")
    @PostMapping
    public ApiResponse<PaymentResponse> recordPayment(@Valid @RequestBody PaymentRequest request) {
        return ApiResponse.<PaymentResponse>builder()
                .success(true).message("Payment recorded")
                .data(paymentService.recordPayment(request)).build();
    }

    @Operation(summary = "Approve a payment [FINANCE]")
    @PreAuthorize("hasAuthority('ROLE_FINANCE')")
    @PatchMapping("/{id}/approve")
    public ApiResponse<PaymentResponse> approvePayment(@PathVariable Long id) {
        return ApiResponse.<PaymentResponse>builder()
                .success(true).message("Payment approved")
                .data(paymentService.approvePayment(id)).build();
    }

    @Operation(summary = "Get all payments [ADMIN, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @GetMapping
    public ApiResponse<List<PaymentResponse>> getAll() {
        return ApiResponse.<List<PaymentResponse>>builder()
                .success(true).data(paymentService.getAll()).build();
    }

    @Operation(summary = "Get payments for a bill [ADMIN, FINANCE, CUSTOMER]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/bill/{billId}")
    public ApiResponse<List<PaymentResponse>> getByBill(@PathVariable Long billId) {
        return ApiResponse.<List<PaymentResponse>>builder()
                .success(true).data(paymentService.getByBill(billId)).build();
    }
}
