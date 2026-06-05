package com.ne.backend.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
public class MeterReadingResponse {
    private Long id;
    private Long meterId;
    private String meterNumber;
    private Double previousReading;
    private Double currentReading;
    private Double consumption;
    private LocalDate readingDate;
    private Integer readingMonth;
    private Integer readingYear;
}
