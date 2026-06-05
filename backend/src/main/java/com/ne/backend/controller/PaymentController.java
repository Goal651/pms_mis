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

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payment Processing")
public class PaymentController {

    private final PaymentService paymentService;

    @Operation(summary = "Record a payment (partial or full) against a bill")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @PostMapping
    public ApiResponse<PaymentResponse> recordPayment(@Valid @RequestBody PaymentRequest request) {
        return ApiResponse.<PaymentResponse>builder()
                .success(true).message("Payment recorded").data(paymentService.recordPayment(request)).build();
    }

    @Operation(summary = "Get all payments")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @GetMapping
    public ApiResponse<List<PaymentResponse>> getAll() {
        return ApiResponse.<List<PaymentResponse>>builder()
                .success(true).data(paymentService.getAll()).build();
    }

    @Operation(summary = "Get payments for a specific bill")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/bill/{billId}")
    public ApiResponse<List<PaymentResponse>> getByBill(@PathVariable Long billId) {
        return ApiResponse.<List<PaymentResponse>>builder()
                .success(true).data(paymentService.getByBill(billId)).build();
    }
}
