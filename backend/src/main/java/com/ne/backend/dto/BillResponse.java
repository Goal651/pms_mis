package com.ne.backend.dto;

import com.ne.backend.enums.BillStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class BillResponse {
    private Long id;
    private String billReference;
    private Long customerId;
    private String customerName;
    private String meterNumber;
    private Integer billingMonth;
    private Integer billingYear;
    private Double consumption;
    private Double consumptionCharges;
    private Double fixedCharge;
    private Double vatAmount;
    private Double totalAmount;
    private Double amountPaid;
    private Double outstandingBalance;
    private BillStatus status;
    private LocalDate dueDate;
    private Boolean approved;
    private LocalDateTime createdAt;
}
