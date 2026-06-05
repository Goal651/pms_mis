package com.ne.backend.dto;

import com.ne.backend.enums.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.LocalDate;

@Data
public class PaymentRequest {

    @NotBlank(message = "Bill reference is required")
    private String billReference;

    @NotNull(message = "Amount paid is required")
    @Positive(message = "Amount must be greater than zero")
    private Double amountPaid;

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;

    @NotNull(message = "Payment date is required")
    private LocalDate paymentDate;
}
