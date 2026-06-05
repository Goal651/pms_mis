package com.ne.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

/**
 * Captures monthly meter readings for a given meter.
 * Business rules:
 *  - currentReading > previousReading
 *  - Only one reading per meter per Month/Year
 *  - Meter must be ACTIVE
 */
@Entity
@Table(
    name = "meter_readings",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_meter_month_year",
        columnNames = {"meter_id", "reading_month", "reading_year"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeterReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meter_id", nullable = false)
    private Meter meter;

    @Column(nullable = false)
    private Double previousReading;

    @Column(nullable = false)
    private Double currentReading;

    @Column(nullable = false)
    private LocalDate readingDate;

    @Column(nullable = false)
    private Integer readingMonth;  // 1-12

    @Column(nullable = false)
    private Integer readingYear;

    /** Consumption = currentReading - previousReading */
    @Column(nullable = false)
    private Double consumption;
}
