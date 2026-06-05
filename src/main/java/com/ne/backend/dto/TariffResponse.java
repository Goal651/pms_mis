package com.ne.backend.dto;

import com.ne.backend.enums.MeterType;
import com.ne.backend.enums.TariffType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class TariffResponse {
    private Long id;
    private String name;
    private MeterType meterType;
    private TariffType tariffType;
    private Double ratePerUnit;
    private Double fixedCharge;
    private Double vatPercentage;
    private Double latePaymentPenalty;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private Boolean active;
    private LocalDateTime createdAt;
}
