package com.ne.backend.dto;

import com.ne.backend.enums.MeterType;
import com.ne.backend.enums.TariffType;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.time.LocalDate;

@Data
public class TariffRequest {

    @NotBlank(message = "Tariff name is required")
    private String name;

    @NotNull(message = "Meter type is required")
    private MeterType meterType;

    @NotNull(message = "Tariff type is required")
    private TariffType tariffType;

    @NotNull(message = "Rate per unit is required")
    @PositiveOrZero
    private Double ratePerUnit;

    @NotNull(message = "Fixed charge is required")
    @PositiveOrZero
    private Double fixedCharge;

    @NotNull(message = "VAT percentage is required")
    @PositiveOrZero
    private Double vatPercentage;

    @NotNull(message = "Late payment penalty is required")
    @PositiveOrZero
    private Double latePaymentPenalty;

    @NotNull(message = "Effective from date is required")
    @Future(message = "Effective from date must be in the future")
    private LocalDate effectiveFrom;
}
