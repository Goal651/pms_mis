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
 * Role permissions:
 *
 *  ROLE_FINANCE  → generate bills
 *  ROLE_ADMIN    → approve bills
 *  ROLE_FINANCE  → approve bills
 *  ROLE_ADMIN    → view all bills, view by customer ID
 *  ROLE_FINANCE  → view all bills, view by customer ID
 *  ROLE_CUSTOMER → GET /my-bills  (own bills only, resolved via JWT)
 *                  GET /{id}       (single bill by ID)
 *                  GET /ref/{ref}  (single bill by reference)
 *
 *  ROLE_CUSTOMER must NOT use /customer/{customerId} — they use /my-bills instead.
 */
@RestController
@RequestMapping("/api/bills")
@RequiredArgsConstructor
@Tag(name = "Bill Management")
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

    @Operation(summary = "Get all bills in the system [ADMIN, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @GetMapping
    public ApiResponse<List<BillResponse>> getAll() {
        return ApiResponse.<List<BillResponse>>builder()
                .success(true).data(billService.getAll()).build();
    }

    @Operation(summary = "Get bills for any customer by their customer ID [ADMIN, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @GetMapping("/customer/{customerId}")
    public ApiResponse<List<BillResponse>> getByCustomer(@PathVariable Long customerId) {
        return ApiResponse.<List<BillResponse>>builder()
                .success(true).data(billService.getByCustomer(customerId)).build();
    }

    @Operation(
        summary = "Get MY bills [CUSTOMER only]",
        description = "Returns all bills belonging to the currently logged-in customer. " +
                      "No ID needed — resolved automatically from the JWT token."
    )
    @PreAuthorize("hasAuthority('ROLE_CUSTOMER')")
    @GetMapping("/my-bills")
    public ApiResponse<List<BillResponse>> getMyBills() {
        return ApiResponse.<List<BillResponse>>builder()
                .success(true).data(billService.getMyBills()).build();
    }

    @Operation(summary = "Get a single bill by ID [ADMIN, FINANCE, CUSTOMER]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/{id}")
    public ApiResponse<BillResponse> getById(@PathVariable Long id) {
        return ApiResponse.<BillResponse>builder()
                .success(true).data(billService.getBillById(id)).build();
    }

    @Operation(summary = "Get a single bill by reference number [ADMIN, FINANCE, CUSTOMER]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE', 'ROLE_CUSTOMER')")
    @GetMapping("/ref/{reference}")
    public ApiResponse<BillResponse> getByRef(@PathVariable String reference) {
        return ApiResponse.<BillResponse>builder()
                .success(true).data(billService.getByReference(reference)).build();
    }
}
