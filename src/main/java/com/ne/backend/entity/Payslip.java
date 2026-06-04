package com.ne.backend.entity;

import com.ne.backend.enums.PayslipStatus;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "payslips",
    uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "month", "year"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payslip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(nullable = false)
    private Integer month;  // 1-12

    @Column(nullable = false)
    private Integer year;

    // ---- Earnings ----
    private Double houseAmount;
    private Double transportAmount;
    private Double grossSalary;

    // ---- Deductions ----
    private Double employeeTaxAmount;
    private Double pensionAmount;
    private Double medicalInsuranceAmount;
    private Double othersAmount;

    private Double netSalary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PayslipStatus status;
}
