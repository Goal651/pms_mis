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
 * Role permissions:
 *
 *  ROLE_CUSTOMER → POST /         (record payment against their own bill only)
 *                  GET  /my-payments (full payment history, resolved from JWT)
 *  ROLE_FINANCE  → PATCH /{id}/approve (approve a payment)
 *                  GET  /          (view all payments)
 *                  GET  /bill/{billId} (payments for a specific bill)
 *  ROLE_ADMIN    → GET  /          (view all payments)
 *                  GET  /bill/{billId}
 */
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payment Processing")
public class PaymentController {

    private final PaymentService paymentService;

    @Operation(
        summary = "Record a payment against a bill [CUSTOMER only]",
        description = "Customers pay their own bills. The bill must belong to the logged-in customer " +
                      "(enforced via JWT). Supports partial and full payments."
    )
    @PreAuthorize("hasAuthority('ROLE_CUSTOMER')")
    @PostMapping
    public ApiResponse<PaymentResponse> recordPayment(@Valid @RequestBody PaymentRequest request) {
        return ApiResponse.<PaymentResponse>builder()
                .success(true).message("Payment recorded")
                .data(paymentService.recordPayment(request)).build();
    }

    @Operation(
        summary = "Get MY full payment history [CUSTOMER only]",
        description = "Returns all payments made by the currently logged-in customer across all their bills. " +
                      "No ID needed — resolved automatically from the JWT token."
    )
    @PreAuthorize("hasAuthority('ROLE_CUSTOMER')")
    @GetMapping("/my-payments")
    public ApiResponse<List<PaymentResponse>> getMyPayments() {
        return ApiResponse.<List<PaymentResponse>>builder()
                .success(true).data(paymentService.getMyPayments()).build();
    }

    @Operation(summary = "Approve a payment [FINANCE]")
    @PreAuthorize("hasAuthority('ROLE_FINANCE')")
    @PatchMapping("/{id}/approve")
    public ApiResponse<PaymentResponse> approvePayment(@PathVariable Long id) {
        return ApiResponse.<PaymentResponse>builder()
                .success(true).message("Payment approved")
                .data(paymentService.approvePayment(id)).build();
    }

    @Operation(summary = "Get all payments in the system [ADMIN, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @GetMapping
    public ApiResponse<List<PaymentResponse>> getAll() {
        return ApiResponse.<List<PaymentResponse>>builder()
                .success(true).data(paymentService.getAll()).build();
    }

    @Operation(summary = "Get all payments for a specific bill [ADMIN, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @GetMapping("/bill/{billId}")
    public ApiResponse<List<PaymentResponse>> getByBill(@PathVariable Long billId) {
        return ApiResponse.<List<PaymentResponse>>builder()
                .success(true).data(paymentService.getByBill(billId)).build();
    }
}
