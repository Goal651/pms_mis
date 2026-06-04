package com.ne.backend.entity;

import com.ne.backend.enums.EmploymentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "employees")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String employeeId; // e.g. EMP-001

    // Personal information
    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @Column(unique = true, nullable = false)
    private String email;

    private String district;

    private String mobile;

    private LocalDate dateOfBirth;

    // Professional / Employment information
    @Column(nullable = false)
    private String department;

    @Column(nullable = false)
    private String position;

    /**
     * Base salary used for all payroll computations.
     */
    @Column(nullable = false)
    private Double baseSalary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmploymentStatus status;

    private LocalDate joiningDate;

    // Each employee corresponds to one user account
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;
}
