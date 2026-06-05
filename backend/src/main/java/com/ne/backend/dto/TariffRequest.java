package com.ne.backend.dto;

import com.ne.backend.enums.MeterType;
import com.ne.backend.enums.TariffType;
import jakarta.validation.constraints.*;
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
    @PositiveOrZero(message = "Rate per unit must be zero or positive")
    private Double ratePerUnit;

    @NotNull(message = "Fixed charge is required")
    @PositiveOrZero(message = "Fixed charge must be zero or positive")
    private Double fixedCharge;

    @NotNull(message = "VAT percentage is required")
    @PositiveOrZero(message = "VAT percentage must be zero or positive")
    @Max(value = 100, message = "VAT percentage cannot exceed 100")
    private Double vatPercentage;

    @NotNull(message = "Late payment penalty is required")
    @PositiveOrZero(message = "Late payment penalty must be zero or positive")
    private Double latePaymentPenalty;

    /**
     * New tariffs apply only to future billing cycles.
     * Must be today or in the future (FutureOrPresent).
     * Service layer additionally rejects dates before today.
     */
    @NotNull(message = "Effective from date is required")
    @FutureOrPresent(message = "Effective from date must be today or in the future (new tariffs apply only to future billing cycles)")
    private LocalDate effectiveFrom;
}
