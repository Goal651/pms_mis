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

    /**
     * Generate a bill from a meter reading.
     * The tariff effective on the reading date is applied.
     */
    @Transactional
    public BillResponse generateBill(Long meterReadingId) {
        MeterReading reading = meterReadingRepository.findById(meterReadingId)
                .orElseThrow(() -> new ResourceNotFoundException("Meter reading not found: " + meterReadingId));

        Customer customer = reading.getMeter().getCustomer();

        // Rule: inactive customers cannot receive bills
        if (customer.getStatus() == CustomerStatus.INACTIVE) {
            throw new AppException("Inactive customer cannot receive a bill: " + customer.getFullNames());
        }

        // Rule: bill should not already exist for this reading
        if (billRepository.existsByMeterReadingId(meterReadingId)) {
            throw new AppException("A bill already exists for this meter reading");
        }

        Tariff tariff = tariffService.findActiveTariff(
                reading.getMeter().getMeterType(),
                reading.getReadingDate()
        );

        double consumption = reading.getConsumption();
        double consumptionCharges = consumption * tariff.getRatePerUnit();
        double fixedCharge = tariff.getFixedCharge();
        double subTotal = consumptionCharges + fixedCharge;
        double vatAmount = subTotal * (tariff.getVatPercentage() / 100.0);
        double totalAmount = subTotal + vatAmount;

        String billRef = "BILL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        LocalDate dueDate = LocalDate.of(reading.getReadingYear(), reading.getReadingMonth(), 1)
                .plusMonths(1).withDayOfMonth(15);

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

        // Notification on bill generation
        String monthYear = monthYearLabel(reading.getReadingMonth(), reading.getReadingYear());
        String msg = buildNotificationMessage(customer.getFullNames(), monthYear, totalAmount);

        Notification notification = Notification.builder()
                .customer(customer)
                .bill(bill)
                .type(NotificationType.BILL_GENERATED)
                .message(msg)
                .sent(false)
                .build();
        notificationRepository.save(notification);

        // Send email
        emailService.sendBillNotification(customer.getEmail(), customer.getFullNames(), monthYear, totalAmount, billRef);

        log.info("Bill generated: {} for customer {}", billRef, customer.getFullNames());
        return toResponse(bill);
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

    /**
     * Used by ROLE_CUSTOMER to view their own bills.
     * Resolves the customer from the JWT userId claim — no ID guessing needed.
     */
    public List<BillResponse> getMyBills() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth.getPrincipal() instanceof JwtPrincipal principal)) {
            throw new AppException("Unable to resolve authenticated customer");
        }

        Customer customer = customerRepository.findByUserId(principal.getUserId())
                .orElseThrow(() -> new AppException(
                    "No customer profile found for your account. Contact the administrator."));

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
        // Exact format from spec: "Dear <CustomerName>, Your <Month/Year> utility bill of <Amount> FRW has been successfully processed."
        String amtStr = (amount == Math.floor(amount))
                ? String.valueOf((long) amount)
                : String.format("%.2f", amount);
        return String.format(
            "Dear %s, Your %s utility bill of %s FRW has been successfully processed.",
            customerName, monthYear, amtStr
        );
    }
}
