package com.ne.backend.controller;

import com.ne.backend.dto.ApiResponse;
import com.ne.backend.entity.Message;
import com.ne.backend.repository.MessageRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
@Tag(name = "Messages", description = "Salary notification messages generated on payroll approval")
@SecurityRequirement(name = "bearerAuth")
public class MessageController {

    private final MessageRepository messageRepository;

    @Operation(summary = "Get all messages (ADMIN only)")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ApiResponse<List<Message>> getAll() {
        return ApiResponse.<List<Message>>builder()
                .success(true)
                .message("Messages retrieved successfully")
                .data(messageRepository.findAll())
                .build();
    }

    @Operation(summary = "Get messages for a specific employee (ADMIN, MANAGER)")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    @GetMapping("/employee/{employeeId}")
    public ApiResponse<List<Message>> getByEmployee(@PathVariable Long employeeId) {
        return ApiResponse.<List<Message>>builder()
                .success(true)
                .message("Messages retrieved")
                .data(messageRepository.findByEmployeeId(employeeId))
                .build();
    }
}
