package com.ne.backend.entity;

import com.ne.backend.enums.MeterType;
import com.ne.backend.enums.TariffType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Versioned tariff configuration per meter type.
 * New tariffs only apply to future billing cycles (effectiveFrom >= today).
 */
@Entity
@Table(name = "tariffs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tariff {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MeterType meterType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TariffType tariffType;

    /** Rate per unit consumed (for FLAT type, or base rate for TIER_BASED). */
    @Column(nullable = false)
    private Double ratePerUnit;

    /** Fixed monthly service charge. */
    @Column(nullable = false)
    private Double fixedCharge;

    /** VAT percentage (e.g. 18.0 for 18%). */
    @Column(nullable = false)
    private Double vatPercentage;

    /** Late payment penalty (flat fee in FRW). */
    @Column(nullable = false)
    private Double latePaymentPenalty;

    /** Date from which this tariff applies (future-only enforcement). */
    @Column(nullable = false)
    private LocalDate effectiveFrom;

    /** Optional end date; null means currently active. */
    private LocalDate effectiveTo;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
