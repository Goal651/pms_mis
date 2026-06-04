package com.ne.backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "deductions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Deduction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String deductionName;

    /**
     * Percentage value (e.g. 30 for 30%).
     */
    @Column(nullable = false)
    private Double percentage;
}
