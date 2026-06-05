package com.ne.backend.controller;

import com.ne.backend.dto.ApiResponse;
import com.ne.backend.entity.User;
import com.ne.backend.enums.UserStatus;
import com.ne.backend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * ROLE_ADMIN only — manage users.
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "User Management", description = "ROLE_ADMIN: manage system users")
public class UserController {

    private final UserService userService;

    @Operation(summary = "Get all users [ADMIN]")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @GetMapping
    public ApiResponse<List<User>> getAll() {
        return ApiResponse.<List<User>>builder()
                .success(true).data(userService.getAll()).build();
    }

    @Operation(summary = "Get user by ID [ADMIN]")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @GetMapping("/{id}")
    public ApiResponse<User> getById(@PathVariable Long id) {
        return ApiResponse.<User>builder()
                .success(true).data(userService.getById(id)).build();
    }

    @Operation(summary = "Activate or deactivate a user [ADMIN]")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PatchMapping("/{id}/status")
    public ApiResponse<User> updateStatus(@PathVariable Long id, @RequestParam UserStatus status) {
        return ApiResponse.<User>builder()
                .success(true).message("User status updated")
                .data(userService.updateStatus(id, status)).build();
    }

    @Operation(summary = "Delete a user [ADMIN]")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        userService.delete(id);
        return ApiResponse.builder().success(true).message("User deleted").build();
    }
}
