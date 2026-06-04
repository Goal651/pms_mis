package com.ne.backend.service;

import com.ne.backend.dto.PayslipResponse;
import com.ne.backend.entity.Deduction;
import com.ne.backend.entity.Employee;
import com.ne.backend.entity.Message;
import com.ne.backend.entity.Payslip;
import com.ne.backend.enums.EmploymentStatus;
import com.ne.backend.enums.PayslipStatus;
import com.ne.backend.exception.ResourceNotFoundException;
import com.ne.backend.repository.DeductionRepository;
import com.ne.backend.repository.EmployeeRepository;
import com.ne.backend.repository.MessageRepository;
import com.ne.backend.repository.PayslipRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PayrollService {

    private final PayslipRepository payslipRepository;
    private final EmployeeRepository employeeRepository;
    private final DeductionRepository deductionRepository;
    private final MessageRepository messageRepository;

    // Known deduction names (case-insensitive lookup)
    private static final String EMPLOYEE_TAX = "EmployeeTax";
    private static final String PENSION = "Pension";
    private static final String MEDICAL_INSURANCE = "MedicalInsurance";
    private static final String OTHERS = "Others";
    private static final String HOUSE = "House";
    private static final String TRANSPORT = "Transport";

    // Institution name for messages
    private static final String INSTITUTION = "RCA";

    /**
     * Manager: process payroll for all ACTIVE employees for a given month/year.
     * Prevents duplicate payslips.
     */
    @Transactional
    public List<PayslipResponse> processPayroll(Integer month, Integer year) {
        log.info("Processing payroll for {}/{}", month, year);

        Map<String, Double> deductionMap = buildDeductionMap();

        List<Employee> activeEmployees = employeeRepository.findByStatus(EmploymentStatus.ACTIVE);
        if (activeEmployees.isEmpty()) {
            throw new RuntimeException("No active employees found to process payroll");
        }

        return activeEmployees.stream()
                .map(employee -> processEmployeePayslip(employee, month, year, deductionMap))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toList());
    }

    private Optional<PayslipResponse> processEmployeePayslip(
            Employee employee, Integer month, Integer year,
            Map<String, Double> deductionMap) {

        // Prevent duplicate
        if (payslipRepository.existsByEmployeeIdAndMonthAndYear(employee.getId(), month, year)) {
            log.warn("Payslip already exists for employee {} for {}/{}", employee.getEmployeeId(), month, year);
            return Optional.empty();
        }

        double baseSalary = employee.getBaseSalary();

        // ---- Gross Salary Computation ----
        // grossSalary = baseSalary + (baseSalary * houseRate) + (baseSalary * transportRate)
        double houseRate = deductionMap.getOrDefault(HOUSE, 14.0) / 100.0;
        double transportRate = deductionMap.getOrDefault(TRANSPORT, 14.0) / 100.0;

        double houseAmount = baseSalary * houseRate;
        double transportAmount = baseSalary * transportRate;
        double grossSalary = baseSalary + houseAmount + transportAmount;

        // ---- Net Salary Computation ----
        // netSalary = baseSalary - (taxAmount + medicalAmount + pensionAmount + othersAmount)
        double taxRate = deductionMap.getOrDefault(EMPLOYEE_TAX, 30.0) / 100.0;
        double pensionRate = deductionMap.getOrDefault(PENSION, 6.0) / 100.0;
        double medicalRate = deductionMap.getOrDefault(MEDICAL_INSURANCE, 5.0) / 100.0;
        double othersRate = deductionMap.getOrDefault(OTHERS, 5.0) / 100.0;

        double taxAmount = baseSalary * taxRate;
        double pensionAmount = baseSalary * pensionRate;
        double medicalAmount = baseSalary * medicalRate;
        double othersAmount = baseSalary * othersRate;

        double totalDeductions = taxAmount + pensionAmount + medicalAmount + othersAmount;
        double netSalary = baseSalary - totalDeductions;

        // Safety check: deductions must not exceed gross salary
        if (totalDeductions > grossSalary) {
            log.error("Total deductions ({}) exceed gross salary ({}) for employee {}",
                    totalDeductions, grossSalary, employee.getEmployeeId());
            throw new RuntimeException("Total deductions exceed gross salary for employee: " + employee.getEmployeeId());
        }

        Payslip payslip = Payslip.builder()
                .employee(employee)
                .month(month)
                .year(year)
                .houseAmount(houseAmount)
                .transportAmount(transportAmount)
                .grossSalary(grossSalary)
                .employeeTaxAmount(taxAmount)
                .pensionAmount(pensionAmount)
                .medicalInsuranceAmount(medicalAmount)
                .othersAmount(othersAmount)
                .netSalary(netSalary)
                .status(PayslipStatus.PENDING)
                .build();

        Payslip saved = payslipRepository.save(payslip);
        log.info("Payslip created for employee {} for {}/{}", employee.getEmployeeId(), month, year);

        return Optional.of(toResponse(saved));
    }

    /**
     * Admin: approve payroll for a given month/year.
     * Updates all PENDING payslips to PAID and generates messages.
     */
    @Transactional
    public List<PayslipResponse> approvePayroll(Integer month, Integer year) {
        log.info("Approving payroll for {}/{}", month, year);

        List<Payslip> payslips = payslipRepository.findByMonthAndYear(month, year);
        if (payslips.isEmpty()) {
            throw new ResourceNotFoundException("No payslips found for " + month + "/" + year);
        }

        return payslips.stream()
                .filter(p -> p.getStatus() == PayslipStatus.PENDING)
                .map(payslip -> {
                    payslip.setStatus(PayslipStatus.PAID);
                    Payslip updated = payslipRepository.save(payslip);

                    // Generate notification message
                    generateMessage(updated);

                    return toResponse(updated);
                })
                .collect(Collectors.toList());
    }

    private void generateMessage(Payslip payslip) {
        Employee emp = payslip.getEmployee();
        String monthYear = String.format("%02d/%d", payslip.getMonth(), payslip.getYear());
        String msgText = String.format(
                "Dear %s Your salary of %s from %s %.2f FRW has been credited to your %s account Successfully.",
                emp.getFirstName(),
                monthYear,
                INSTITUTION,
                payslip.getNetSalary(),
                emp.getEmployeeId()
        );

        Message message = Message.builder()
                .employee(emp)
                .message(msgText)
                .monthYear(monthYear)
                .build();

        messageRepository.save(message);
        log.info("Message generated for employee {}", emp.getEmployeeId());
    }

    /**
     * Get all payslips for a given month/year (Manager/Admin view).
     */
    public List<PayslipResponse> getPayrollByMonthYear(Integer month, Integer year) {
        return payslipRepository.findByMonthAndYear(month, year).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get a specific employee's payslips (ROLE_EMPLOYEE can view own).
     */
    public List<PayslipResponse> getMyPayslips(Long employeeId) {
        return payslipRepository.findByEmployeeId(employeeId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get a single payslip by ID.
     */
    public PayslipResponse getPayslipById(Long id) {
        Payslip payslip = payslipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payslip not found with id: " + id));
        return toResponse(payslip);
    }

    /**
     * Get pending payslips (ROLE_EMPLOYEE sees his own pending payments).
     */
    public List<PayslipResponse> getPendingPayslipsByEmployee(Long employeeId) {
        return payslipRepository.findByEmployeeId(employeeId).stream()
                .filter(p -> p.getStatus() == PayslipStatus.PENDING)
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private Map<String, Double> buildDeductionMap() {
        return deductionRepository.findAll().stream()
                .collect(Collectors.toMap(Deduction::getDeductionName, Deduction::getPercentage));
    }

    public PayslipResponse toResponse(Payslip p) {
        Employee emp = p.getEmployee();
        return PayslipResponse.builder()
                .id(p.getId())
                .employeeId(emp.getEmployeeId())
                .employeeName(emp.getFirstName() + " " + emp.getLastName())
                .baseSalary(emp.getBaseSalary())
                .houseAmount(p.getHouseAmount())
                .transportAmount(p.getTransportAmount())
                .grossSalary(p.getGrossSalary())
                .employeeTaxAmount(p.getEmployeeTaxAmount())
                .pensionAmount(p.getPensionAmount())
                .medicalInsuranceAmount(p.getMedicalInsuranceAmount())
                .othersAmount(p.getOthersAmount())
                .netSalary(p.getNetSalary())
                .status(p.getStatus())
                .month(p.getMonth())
                .year(p.getYear())
                .build();
    }
}
