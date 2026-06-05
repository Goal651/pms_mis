package com.ne.backend.dto;

import com.ne.backend.enums.BillStatus;
import com.ne.backend.enums.PaymentMethod;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class PaymentResponse {
    private Long id;
    private String billReference;
    private Double amountPaid;
    private PaymentMethod paymentMethod;
    private LocalDate paymentDate;
    private Double remainingBalance;
    private BillStatus billStatus;
    private Boolean approved;
    private LocalDateTime createdAt;
}
