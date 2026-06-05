package com.ne.backend.entity;

import com.ne.backend.enums.BillStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Monthly utility bill generated per meter reading.
 */
@Entity
@Table(
    name = "bills",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_bill_meter_month_year",
        columnNames = {"meter_reading_id"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String billReference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meter_reading_id", nullable = false)
    private MeterReading meterReading;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tariff_id")
    private Tariff tariff;

    @Column(nullable = false)
    private Integer billingMonth;

    @Column(nullable = false)
    private Integer billingYear;

    /** Consumption in units. */
    @Column(nullable = false)
    private Double consumption;

    @Column(nullable = false)
    private Double consumptionCharges;

    @Column(nullable = false)
    private Double fixedCharge;

    @Column(nullable = false)
    private Double vatAmount;

    @Column(nullable = false)
    private Double totalAmount;

    @Column(nullable = false)
    private Double amountPaid;

    @Column(nullable = false)
    private Double outstandingBalance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private BillStatus status = BillStatus.UNPAID;

    private LocalDate dueDate;

    @Column(nullable = false)
    @Builder.Default
    private Boolean approved = false;

    @OneToMany(mappedBy = "bill", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Payment> payments = new ArrayList<>();

    @CreationTimestamp
    private LocalDateTime createdAt;
}
