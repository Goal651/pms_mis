package com.ne.backend.controller;

import com.ne.backend.dto.ApiResponse;
import com.ne.backend.dto.DeductionRequest;
import com.ne.backend.dto.DeductionResponse;
import com.ne.backend.service.DeductionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/deductions")
@RequiredArgsConstructor
@Tag(name = "Deductions Management", description = "Endpoints for managing salary deductions")
@SecurityRequirement(name = "bearerAuth")
public class DeductionController {

    private final DeductionService deductionService;

    @Operation(summary = "Create a deduction (ADMIN only)")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ApiResponse<DeductionResponse> create(@Valid @RequestBody DeductionRequest request) {
        return ApiResponse.<DeductionResponse>builder()
                .success(true)
                .message("Deduction created successfully")
                .data(deductionService.createDeduction(request))
                .build();
    }

    @Operation(summary = "Get all deductions (ADMIN, MANAGER)")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    @GetMapping
    public ApiResponse<List<DeductionResponse>> getAll() {
        return ApiResponse.<List<DeductionResponse>>builder()
                .success(true)
                .message("Deductions retrieved successfully")
                .data(deductionService.getAllDeductions())
                .build();
    }

    @Operation(summary = "Get deduction by ID (ADMIN, MANAGER)")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    @GetMapping("/{id}")
    public ApiResponse<DeductionResponse> getById(@PathVariable Long id) {
        return ApiResponse.<DeductionResponse>builder()
                .success(true)
                .message("Deduction retrieved successfully")
                .data(deductionService.getDeductionById(id))
                .build();
    }

    @Operation(summary = "Update a deduction (ADMIN only)")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ApiResponse<DeductionResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody DeductionRequest request
    ) {
        return ApiResponse.<DeductionResponse>builder()
                .success(true)
                .message("Deduction updated successfully")
                .data(deductionService.updateDeduction(id, request))
                .build();
    }

    @Operation(summary = "Delete a deduction (ADMIN only)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        deductionService.deleteDeduction(id);
        return ApiResponse.builder()
                .success(true)
                .message("Deduction deleted successfully")
                .data(null)
                .build();
    }
}
