package com.ne.backend.service;

import com.ne.backend.config.JwtPrincipal;
import com.ne.backend.dto.PaymentRequest;
import com.ne.backend.dto.PaymentResponse;
import com.ne.backend.entity.Bill;
import com.ne.backend.entity.Customer;
import com.ne.backend.entity.Notification;
import com.ne.backend.entity.Payment;
import com.ne.backend.enums.BillStatus;
import com.ne.backend.enums.NotificationType;
import com.ne.backend.exception.AppException;
import com.ne.backend.exception.ResourceNotFoundException;
import com.ne.backend.repository.BillRepository;
import com.ne.backend.repository.CustomerRepository;
import com.ne.backend.repository.NotificationRepository;
import com.ne.backend.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BillRepository billRepository;
    private final BillService billService;
    private final CustomerRepository customerRepository;
    private final NotificationRepository notificationRepository;
    private final EmailService emailService;

    @Transactional
    public PaymentResponse recordPayment(PaymentRequest request) {
        Bill bill = billService.findByReference(request.getBillReference());

        // ── Guard: bill already fully paid ───────────────────────────────
        if (bill.getStatus() == BillStatus.PAID) {
            throw new AppException("Bill is already fully paid: " + request.getBillReference());
        }

        // ── Guard: amount must be positive ───────────────────────────────
        if (request.getAmountPaid() <= 0) {
            throw new AppException("Payment amount must be greater than zero");
        }

        // ── Apply late payment penalty if past due date (only once) ──────
        // This is the correct place: penalty only applies when the customer
        // is actually paying late, not when the bill was generated.
        billService.applyPenaltyIfOverdue(bill);

        // ── Guard: customer may only pay their OWN bills ─────────────────
        // The JWT principal carries the userId embedded at login time.
        // Fail hard if principal is missing — never silently skip ownership check.
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof JwtPrincipal principal)) {
            throw new AppException("Unable to verify your identity. Please log in again.");
        }

        Long loggedInUserId = principal.getUserId();
        Long billOwnerUserId = bill.getCustomer().getUser() != null
                ? bill.getCustomer().getUser().getId()
                : null;

        if (billOwnerUserId == null || !billOwnerUserId.equals(loggedInUserId)) {
            throw new AppException("You can only pay your own bills");
        }

        // ── Clamp payment: never subtract below zero ─────────────────────
        double outstanding  = bill.getOutstandingBalance();
        double requestedPay = request.getAmountPaid();
        double effectivePay = Math.min(requestedPay, outstanding);

        // Record the payment entry
        Payment payment = Payment.builder()
                .bill(bill)
                .amountPaid(effectivePay)
                .paymentMethod(request.getPaymentMethod())
                .paymentDate(request.getPaymentDate())
                .approved(false)
                .build();
        paymentRepository.save(payment);

        // Update bill financials
        double newAmountPaid   = bill.getAmountPaid() + effectivePay;
        double newOutstanding  = outstanding - effectivePay;

        // Safety: floating point guard — treat anything ≤ 0.001 as fully paid
        if (newOutstanding <= 0.001) {
            newOutstanding = 0.0;
        }

        bill.setAmountPaid(newAmountPaid);
        bill.setOutstandingBalance(newOutstanding);

        if (newOutstanding == 0.0) {
            bill.setStatus(BillStatus.PAID);

            String monthYear = monthYearLabel(bill.getBillingMonth(), bill.getBillingYear());
            String msg = String.format(
                "Dear %s, Your %s utility bill of %s FRW has been successfully processed.",
                bill.getCustomer().getFullNames(),
                monthYear,
                formatAmount(bill.getTotalAmount())
            );

            notificationRepository.save(Notification.builder()
                    .customer(bill.getCustomer())
                    .bill(bill)
                    .type(NotificationType.PAYMENT_RECEIVED)
                    .message(msg)
                    .sent(false)
                    .build());

            emailService.sendPaymentConfirmation(
                    bill.getCustomer().getEmail(),
                    bill.getCustomer().getFullNames(),
                    monthYear,
                    bill.getTotalAmount()
            );

            log.info("Bill {} fully PAID by customer {}", bill.getBillReference(), bill.getCustomer().getFullNames());
        } else {
            bill.setStatus(BillStatus.PARTIALLY_PAID);
            log.info("Bill {} partially paid. Remaining: {} FRW", bill.getBillReference(), newOutstanding);
        }

        billRepository.save(bill);

        return toResponse(payment, bill);
    }

    @Transactional
    public PaymentResponse approvePayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentId));
        payment.setApproved(true);
        paymentRepository.save(payment);
        log.info("Payment {} approved by Finance", paymentId);
        return toResponse(payment, payment.getBill());
    }

    public List<PaymentResponse> getByBill(Long billId) {
        Bill bill = billService.findById(billId);
        return paymentRepository.findByBillId(billId)
                .stream().map(p -> toResponse(p, bill)).toList();
    }

    public List<PaymentResponse> getAll() {
        return paymentRepository.findAll().stream()
                .map(p -> toResponse(p, p.getBill())).toList();
    }

    /**
     * Used by ROLE_CUSTOMER to see their full payment history.
     * Resolves customer from JWT — no ID needed.
     */
    public List<PaymentResponse> getMyPayments() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth.getPrincipal() instanceof JwtPrincipal principal)) {
            throw new AppException("Unable to resolve authenticated customer");
        }

        Customer customer = customerRepository.findByUserId(principal.getUserId())
                .orElseThrow(() -> new AppException(
                    "No customer profile found for your account. Contact the administrator."));

        // Fetch all bills for this customer, then collect their payments
        return billRepository.findByCustomerId(customer.getId()).stream()
                .flatMap(bill -> paymentRepository.findByBillId(bill.getId())
                        .stream().map(p -> toResponse(p, bill)))
                .toList();
    }

    private PaymentResponse toResponse(Payment p, Bill bill) {
        return PaymentResponse.builder()
                .id(p.getId())
                .billReference(bill.getBillReference())
                .amountPaid(p.getAmountPaid())
                .paymentMethod(p.getPaymentMethod())
                .paymentDate(p.getPaymentDate())
                .remainingBalance(bill.getOutstandingBalance())
                .billStatus(bill.getStatus())
                .approved(p.getApproved())
                .createdAt(p.getCreatedAt())
                .build();
    }

    private String monthYearLabel(int month, int year) {
        return LocalDate.of(year, month, 1)
                .getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + "/" + year;
    }

    private String formatAmount(double amount) {
        if (amount == Math.floor(amount)) return String.valueOf((long) amount);
        return String.format("%.2f", amount);
    }
}
