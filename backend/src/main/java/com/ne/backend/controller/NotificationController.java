package com.ne.backend.controller;

import com.ne.backend.dto.ApiResponse;
import com.ne.backend.dto.NotificationResponse;
import com.ne.backend.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Role permissions:
 *
 *  ROLE_ADMIN   → get all, get unsent, get by customer ID, mark sent, mark all sent
 *  ROLE_FINANCE → get all, get unsent, get by customer ID, mark sent
 *  ROLE_CUSTOMER → GET /my-notifications (own notifications only, resolved via JWT)
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Billing and payment event notifications")
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "Get all notifications in the system [ADMIN, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @GetMapping
    public ApiResponse<List<NotificationResponse>> getAll() {
        return ApiResponse.<List<NotificationResponse>>builder()
                .success(true)
                .data(notificationService.getAll())
                .build();
    }

    @Operation(summary = "Get all unsent notifications [ADMIN, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @GetMapping("/unsent")
    public ApiResponse<List<NotificationResponse>> getUnsent() {
        return ApiResponse.<List<NotificationResponse>>builder()
                .success(true)
                .data(notificationService.getUnsent())
                .build();
    }

    @Operation(summary = "Get all notifications for a specific customer [ADMIN, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @GetMapping("/customer/{customerId}")
    public ApiResponse<List<NotificationResponse>> getByCustomer(@PathVariable Long customerId) {
        return ApiResponse.<List<NotificationResponse>>builder()
                .success(true)
                .data(notificationService.getByCustomer(customerId))
                .build();
    }

    @Operation(
        summary = "Get MY notifications [CUSTOMER only]",
        description = "Returns all notifications for the logged-in customer. Resolved from JWT — no ID needed."
    )
    @PreAuthorize("hasAuthority('ROLE_CUSTOMER')")
    @GetMapping("/my-notifications")
    public ApiResponse<List<NotificationResponse>> getMyNotifications() {
        return ApiResponse.<List<NotificationResponse>>builder()
                .success(true)
                .data(notificationService.getMyNotifications())
                .build();
    }

    @Operation(summary = "Mark a single notification as sent [ADMIN, FINANCE]")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_FINANCE')")
    @PatchMapping("/{id}/mark-sent")
    public ApiResponse<NotificationResponse> markSent(@PathVariable Long id) {
        return ApiResponse.<NotificationResponse>builder()
                .success(true)
                .message("Notification marked as sent")
                .data(notificationService.markSent(id))
                .build();
    }

    @Operation(summary = "Mark ALL unsent notifications as sent [ADMIN]")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PatchMapping("/mark-all-sent")
    public ApiResponse<String> markAllSent() {
        int count = notificationService.markAllSent();
        return ApiResponse.<String>builder()
                .success(true)
                .message(count + " notifications marked as sent")
                .build();
    }
}
