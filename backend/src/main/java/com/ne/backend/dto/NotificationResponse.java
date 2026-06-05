package com.ne.backend.dto;

import com.ne.backend.enums.NotificationType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class NotificationResponse {
    private Long id;
    private Long customerId;
    private String customerName;
    private Long billId;
    private String billReference;
    private NotificationType type;
    private String message;
    private Boolean sent;
    private LocalDateTime createdAt;
}
