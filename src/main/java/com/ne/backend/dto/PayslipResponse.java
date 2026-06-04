package com.ne.backend.dto;

import com.ne.backend.enums.PayslipStatus;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PayslipResponse {
    private Long id;
    private String employeeId;   // e.g. EMP-001
    private String employeeName; // firstName + lastName
    private Double baseSalary;
    private Double houseAmount;
    private Double transportAmount;
    private Double grossSalary;
    private Double employeeTaxAmount;
    private Double pensionAmount;
    private Double medicalInsuranceAmount;
    private Double othersAmount;
    private Double netSalary;
    private PayslipStatus status;
    private Integer month;
    private Integer year;
}
