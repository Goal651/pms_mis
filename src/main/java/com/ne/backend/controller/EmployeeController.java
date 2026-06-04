package com.ne.backend.controller;

import com.ne.backend.dto.ApiResponse;
import com.ne.backend.dto.EmployeeRequest;
import com.ne.backend.dto.EmployeeResponse;
import com.ne.backend.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Employee Management", description = "Endpoints for managing employees")
@SecurityRequirement(name = "bearerAuth")
public class EmployeeController {

    private final EmployeeService employeeService;

    @Operation(summary = "Create a new employee (MANAGER only)")
    @PreAuthorize("hasRole('MANAGER')")
    @PostMapping
    public ApiResponse<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request) {
        return ApiResponse.<EmployeeResponse>builder()
                .success(true)
                .message("Employee created successfully")
                .data(employeeService.createEmployee(request))
                .build();
    }

    @Operation(summary = "Get all employees (MANAGER, ADMIN)")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    @GetMapping
    public ApiResponse<List<EmployeeResponse>> getAll() {
        return ApiResponse.<List<EmployeeResponse>>builder()
                .success(true)
                .message("Employees retrieved successfully")
                .data(employeeService.getAllEmployees())
                .build();
    }

    @Operation(summary = "Get employee by ID (MANAGER, ADMIN, EMPLOYEE)")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN','EMPLOYEE')")
    @GetMapping("/{id}")
    public ApiResponse<EmployeeResponse> getById(@PathVariable Long id) {
        return ApiResponse.<EmployeeResponse>builder()
                .success(true)
                .message("Employee retrieved successfully")
                .data(employeeService.getEmployeeById(id))
                .build();
    }

    @Operation(summary = "Get employee by employee ID string (MANAGER, ADMIN, EMPLOYEE)")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN','EMPLOYEE')")
    @GetMapping("/code/{employeeId}")
    public ApiResponse<EmployeeResponse> getByEmployeeId(@PathVariable String employeeId) {
        return ApiResponse.<EmployeeResponse>builder()
                .success(true)
                .message("Employee retrieved successfully")
                .data(employeeService.getEmployeeByEmployeeId(employeeId))
                .build();
    }

    @Operation(summary = "Update an employee (MANAGER only)")
    @PreAuthorize("hasRole('MANAGER')")
    @PutMapping("/{id}")
    public ApiResponse<EmployeeResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeRequest request
    ) {
        return ApiResponse.<EmployeeResponse>builder()
                .success(true)
                .message("Employee updated successfully")
                .data(employeeService.updateEmployee(id, request))
                .build();
    }

    @Operation(summary = "Delete an employee (MANAGER only)")
    @PreAuthorize("hasRole('MANAGER')")
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        employeeService.deleteEmployee(id);
        return ApiResponse.builder()
                .success(true)
                .message("Employee deleted successfully")
                .data(null)
                .build();
    }
}
