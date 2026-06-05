package com.ne.backend.service;

import com.ne.backend.config.JwtPrincipal;
import com.ne.backend.dto.BillResponse;
import com.ne.backend.entity.*;
import com.ne.backend.enums.BillStatus;
import com.ne.backend.enums.CustomerStatus;
import com.ne.backend.enums.NotificationType;
import com.ne.backend.exception.AppException;
import com.ne.backend.exception.ResourceNotFoundException;
import com.ne.backend.repository.*;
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
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillService {

    private final BillRepository billRepository;
    private final MeterReadingRepository meterReadingRepository;
    private final TariffService tariffService;
    private final NotificationRepository notificationRepository;
    private final CustomerService customerService;
    private final CustomerRepository customerRepository;
    private final EmailService emailService;

    @Transactional
    public BillResponse generateBill(Long meterReadingId) {
        MeterReading reading = meterReadingRepository.findById(meterReadingId)
                .orElseThrow(() -> new ResourceNotFoundException("Meter reading not found: " + meterReadingId));

        Customer customer = reading.getMeter().getCustomer();

        // Rule: inactive customers cannot receive bills
        if (customer.getStatus() == CustomerStatus.INACTIVE) {
            throw new AppException("Inactive customer cannot receive a bill: " + customer.getFullNames());
        }

        // Rule: one bill per meter reading
        if (billRepository.existsByMeterReadingId(meterReadingId)) {
            throw new AppException("A bill already exists for this meter reading");
        }

        Tariff tariff = tariffService.findActiveTariff(
                reading.getMeter().getMeterType(),
                reading.getReadingDate()
        );

        // ── Bill calculation ──────────────────────────────────────────────
        double consumption        = reading.getConsumption();
        double consumptionCharges = consumption * tariff.getRatePerUnit();
        double fixedCharge        = tariff.getFixedCharge();
        double subTotal           = consumptionCharges + fixedCharge;
        double vatAmount          = subTotal * (tariff.getVatPercentage() / 100.0);
        double totalAmount        = subTotal + vatAmount;
        // NOTE: latePaymentPenalty is NOT added here.
        // It is only added at payment time if the bill is past its due date.
        // See PaymentService.applyPenaltyIfOverdue()

        // Due date: 15th of the month following the billing month
        LocalDate dueDate = LocalDate.of(reading.getReadingYear(), reading.getReadingMonth(), 1)
                .plusMonths(1).withDayOfMonth(15);

        String billRef = "BILL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Bill bill = Bill.builder()
                .billReference(billRef)
                .customer(customer)
                .meterReading(reading)
                .tariff(tariff)
                .billingMonth(reading.getReadingMonth())
                .billingYear(reading.getReadingYear())
                .consumption(consumption)
                .consumptionCharges(consumptionCharges)
                .fixedCharge(fixedCharge)
                .vatAmount(vatAmount)
                .totalAmount(totalAmount)
                .amountPaid(0.0)
                .outstandingBalance(totalAmount)
                .status(BillStatus.UNPAID)
                .dueDate(dueDate)
                .approved(false)
                .build();

        bill = billRepository.save(bill);

        // Insert notification on bill generation
        String monthYear = monthYearLabel(reading.getReadingMonth(), reading.getReadingYear());
        String msg = buildNotificationMessage(customer.getFullNames(), monthYear, totalAmount);

        notificationRepository.save(Notification.builder()
                .customer(customer)
                .bill(bill)
                .type(NotificationType.BILL_GENERATED)
                .message(msg)
                .sent(false)
                .build());

        emailService.sendBillNotification(
                customer.getEmail(), customer.getFullNames(), monthYear, totalAmount, billRef);

        log.info("Bill generated: {} | Customer: {} | Total: {} FRW | Due: {}",
                billRef, customer.getFullNames(), totalAmount, dueDate);
        return toResponse(bill);
    }

    /**
     * Called by PaymentService before recording a payment.
     * If the bill is past its dueDate and not yet paid, the late payment penalty
     * from the tariff is added ONCE to the outstanding balance.
     * This is the correct place — penalty only kicks in when the customer is
     * actually late (paying after the due date), not at bill generation time.
     */
    @Transactional
    public void applyPenaltyIfOverdue(Bill bill) {
        if (bill.getDueDate() == null) return;
        if (bill.getStatus() == BillStatus.PAID) return;
        if (bill.getTariff() == null) return;
        if (bill.getStatus() == BillStatus.OVERDUE) return; // penalty already applied

        LocalDate today = LocalDate.now();
        if (today.isAfter(bill.getDueDate())) {
            double penalty = bill.getTariff().getLatePaymentPenalty();
            if (penalty > 0) {
                bill.setTotalAmount(bill.getTotalAmount() + penalty);
                bill.setOutstandingBalance(bill.getOutstandingBalance() + penalty);
                bill.setStatus(BillStatus.OVERDUE);
                billRepository.save(bill);

                log.info("Late payment penalty of {} FRW applied to bill {} (overdue since {})",
                        penalty, bill.getBillReference(), bill.getDueDate());
            }
        }
    }

    @Transactional
    public BillResponse approveBill(Long id) {
        Bill bill = findById(id);
        bill.setApproved(true);
        return toResponse(billRepository.save(bill));
    }

    public BillResponse getBillById(Long id) {
        return toResponse(findById(id));
    }

    public BillResponse getByReference(String ref) {
        return toResponse(billRepository.findByBillReference(ref)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + ref)));
    }

    public List<BillResponse> getAll() {
        return billRepository.findAll().stream().map(this::toResponse).toList();
    }

    public List<BillResponse> getByCustomer(Long customerId) {
        return billRepository.findByCustomerId(customerId).stream().map(this::toResponse).toList();
    }

    public List<BillResponse> getMyBills() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth.getPrincipal() instanceof JwtPrincipal principal)) {
            throw new AppException("Unable to resolve authenticated customer");
        }
        Customer customer = customerRepository.findByUserId(principal.getUserId())
                .orElseThrow(() -> new AppException(
                    "No customer profile found. Contact the administrator."));
        return billRepository.findByCustomerId(customer.getId())
                .stream().map(this::toResponse).toList();
    }

    public Bill findById(Long id) {
        return billRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + id));
    }

    public Bill findByReference(String ref) {
        return billRepository.findByBillReference(ref)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + ref));
    }

    public BillResponse toResponse(Bill b) {
        return BillResponse.builder()
                .id(b.getId())
                .billReference(b.getBillReference())
                .customerId(b.getCustomer().getId())
                .customerName(b.getCustomer().getFullNames())
                .meterNumber(b.getMeterReading().getMeter().getMeterNumber())
                .billingMonth(b.getBillingMonth())
                .billingYear(b.getBillingYear())
                .consumption(b.getConsumption())
                .consumptionCharges(b.getConsumptionCharges())
                .fixedCharge(b.getFixedCharge())
                .vatAmount(b.getVatAmount())
                .totalAmount(b.getTotalAmount())
                .amountPaid(b.getAmountPaid())
                .outstandingBalance(b.getOutstandingBalance())
                .status(b.getStatus())
                .dueDate(b.getDueDate())
                .approved(b.getApproved())
                .createdAt(b.getCreatedAt())
                .build();
    }

    private String monthYearLabel(int month, int year) {
        return LocalDate.of(year, month, 1)
                .getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + "/" + year;
    }

    private String buildNotificationMessage(String customerName, String monthYear, double amount) {
        String amtStr = (amount == Math.floor(amount))
                ? String.valueOf((long) amount)
                : String.format("%.2f", amount);
        return String.format(
            "Dear %s, Your %s utility bill of %s FRW has been successfully processed.",
            customerName, monthYear, amtStr
        );
    }
}
