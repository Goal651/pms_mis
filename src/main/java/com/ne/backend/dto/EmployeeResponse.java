package com.ne.backend.dto;

import com.ne.backend.enums.EmploymentStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
public class EmployeeResponse {
    private Long id;
    private String employeeId;
    private String firstName;
    private String lastName;
    private String email;
    private String district;
    private String mobile;
    private LocalDate dateOfBirth;
    private String department;
    private String position;
    private Double baseSalary;
    private EmploymentStatus status;
    private LocalDate joiningDate;
}
