package com.ne.backend.service;

import com.ne.backend.config.JwtPrincipal;
import com.ne.backend.dto.NotificationResponse;
import com.ne.backend.entity.Notification;
import com.ne.backend.exception.AppException;
import com.ne.backend.exception.ResourceNotFoundException;
import com.ne.backend.repository.CustomerRepository;
import com.ne.backend.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final CustomerRepository customerRepository;

    /** ADMIN / FINANCE — get all notifications in the system */
    public List<NotificationResponse> getAll() {
        return notificationRepository.findAll()
                .stream().map(this::toResponse).toList();
    }

    /** ADMIN / FINANCE — get all unsent notifications */
    public List<NotificationResponse> getUnsent() {
        return notificationRepository.findBySentFalse()
                .stream().map(this::toResponse).toList();
    }

    /** ADMIN / FINANCE — get all notifications for a specific customer */
    public List<NotificationResponse> getByCustomer(Long customerId) {
        return notificationRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream().map(this::toResponse).toList();
    }

    /**
     * ROLE_CUSTOMER — get MY notifications resolved from JWT.
     * No customer ID needed in the URL.
     */
    public List<NotificationResponse> getMyNotifications() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth.getPrincipal() instanceof JwtPrincipal principal)) {
            throw new AppException("Unable to resolve authenticated customer");
        }

        var customer = customerRepository.findByUserId(principal.getUserId())
                .orElseThrow(() -> new AppException(
                    "No customer profile found for your account. Contact the administrator."));

        return notificationRepository
                .findByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream().map(this::toResponse).toList();
    }

    /** ADMIN / FINANCE — mark a notification as sent */
    @Transactional
    public NotificationResponse markSent(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id));
        notification.setSent(true);
        return toResponse(notificationRepository.save(notification));
    }

    /** ADMIN — mark all unsent notifications as sent */
    @Transactional
    public int markAllSent() {
        List<Notification> unsent = notificationRepository.findBySentFalse();
        unsent.forEach(n -> n.setSent(true));
        notificationRepository.saveAll(unsent);
        log.info("Marked {} notifications as sent", unsent.size());
        return unsent.size();
    }

    private NotificationResponse toResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .customerId(n.getCustomer().getId())
                .customerName(n.getCustomer().getFullNames())
                .billId(n.getBill() != null ? n.getBill().getId() : null)
                .billReference(n.getBill() != null ? n.getBill().getBillReference() : null)
                .type(n.getType())
                .message(n.getMessage())
                .sent(n.getSent())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
