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

@RestController
@RequestMapping("/api/bills")
@RequiredArgsConstructor
@Tag(name = "Bill Management")
public class BillController {

    private final BillService billService;

    @Operation(summary = "Generate a bill from a meter reading")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @PostMapping("/generate/{meterReadingId}")
    public ApiResponse<BillResponse> generate(@PathVariable Long meterReadingId) {
        System.out.println("MeetReading id : " + meterReadingId);
        return ApiResponse.<BillResponse>builder()
                .success(true).message("Bill generated").data(billService.generateBill(meterReadingId)).build();
    }

    @Operation(summary = "Approve a bill")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @PatchMapping("/{id}/approve")
    public ApiResponse<BillResponse> approve(@PathVariable Long id) {
        return ApiResponse.<BillResponse>builder()
                .success(true).message("Bill approved").data(billService.approveBill(id)).build();
    }

    @Operation(summary = "Get all bills")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @GetMapping
    public ApiResponse<List<BillResponse>> getAll() {
        return ApiResponse.<List<BillResponse>>builder()
                .success(true).data(billService.getAll()).build();
    }

    @Operation(summary = "Get bill by ID")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/{id}")
    public ApiResponse<BillResponse> getById(@PathVariable Long id) {
        return ApiResponse.<BillResponse>builder()
                .success(true).data(billService.getBillById(id)).build();
    }

    @Operation(summary = "Get bill by reference number")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/ref/{reference}")
    public ApiResponse<BillResponse> getByRef(@PathVariable String reference) {
        return ApiResponse.<BillResponse>builder()
                .success(true).data(billService.getByReference(reference)).build();
    }

    @Operation(summary = "Get all bills for a customer")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/customer/{customerId}")
    public ApiResponse<List<BillResponse>> getByCustomer(@PathVariable Long customerId) {
        return ApiResponse.<List<BillResponse>>builder()
                .success(true).data(billService.getByCustomer(customerId)).build();
    }
}
