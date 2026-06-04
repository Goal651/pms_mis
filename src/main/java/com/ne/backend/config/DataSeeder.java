package com.ne.backend.config;

import com.ne.backend.entity.Deduction;
import com.ne.backend.entity.Employee;
import com.ne.backend.entity.User;
import com.ne.backend.enums.EmploymentStatus;
import com.ne.backend.enums.Role;
import com.ne.backend.enums.UserStatus;
import com.ne.backend.repository.DeductionRepository;
import com.ne.backend.repository.EmployeeRepository;
import com.ne.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final DeductionRepository deductionRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String @NonNull ... args) {
        log.info("Checking if data seeding is required...");

        seedUsers();
        seedDeductions();
        seedEmployees();

        log.info("Data seeding completed.");
    }

    private void seedUsers() {
        if (userRepository.count() > 0) {
            log.info("Users already seeded. Skipping.");
            return;
        }

        log.info("Seeding default users...");

        User admin = User.builder()
                .code("EMP-001")
                .firstName("System")
                .lastName("Admin")
                .email("admin@rca.ac.rw")
                .password(passwordEncoder.encode("Admin@1234"))
                .mobile("0700000001")
                .status(UserStatus.ACTIVE)
                .roles(Set.of(Role.ROLE_ADMIN))
                .build();

        User manager = User.builder()
                .code("EMP-002")
                .firstName("System")
                .lastName("Manager")
                .email("manager@rca.ac.rw")
                .password(passwordEncoder.encode("Manager@1234"))
                .mobile("0700000002")
                .status(UserStatus.ACTIVE)
                .roles(Set.of(Role.ROLE_MANAGER))
                .build();

        User employee = User.builder()
                .code("EMP-003")
                .firstName("Mugabo")
                .lastName("Javis")
                .email("javis@rca.ac.rw")
                .password(passwordEncoder.encode("Employee@1234"))
                .mobile("0700000003")
                .status(UserStatus.ACTIVE)
                .roles(Set.of(Role.ROLE_EMPLOYEE))
                .build();

        userRepository.saveAll(List.of(admin, manager, employee));
        log.info("Default users seeded.");
    }

    private void seedDeductions() {
        if (deductionRepository.count() > 0) {
            log.info("Deductions already seeded. Skipping.");
            return;
        }

        log.info("Seeding deductions...");

        List<Deduction> deductions = List.of(
                Deduction.builder().deductionName("EmployeeTax").percentage(30.0).build(),
                Deduction.builder().deductionName("Pension").percentage(6.0).build(),
                Deduction.builder().deductionName("MedicalInsurance").percentage(5.0).build(),
                Deduction.builder().deductionName("Others").percentage(5.0).build(),
                Deduction.builder().deductionName("House").percentage(14.0).build(),
                Deduction.builder().deductionName("Transport").percentage(14.0).build()
        );

        deductionRepository.saveAll(deductions);
        log.info("Deductions seeded successfully.");
    }

    private void seedEmployees() {
        if (employeeRepository.count() > 0) {
            log.info("Employees already seeded. Skipping.");
            return;
        }

        log.info("Seeding sample employees...");

        // Link to the employee user
        User javisUser = userRepository.findByEmail("javis@rca.ac.rw").orElse(null);

        Employee emp1 = Employee.builder()
                .employeeId("EMP-001")
                .firstName("Mugabo")
                .lastName("Javis")
                .email("javis@rca.ac.rw")
                .district("Kicukiro")
                .mobile("0700000003")
                .dateOfBirth(LocalDate.of(1990, 5, 15))
                .department("ICT")
                .position("Software Engineer")
                .baseSalary(70000.0)
                .status(EmploymentStatus.ACTIVE)
                .joiningDate(LocalDate.of(2020, 1, 15))
                .user(javisUser)
                .build();

        Employee emp2 = Employee.builder()
                .employeeId("EMP-002")
                .firstName("Michou")
                .lastName("Michelle")
                .email("michelle@rca.ac.rw")
                .district("Nyarugenge")
                .mobile("0700000004")
                .dateOfBirth(LocalDate.of(1992, 8, 22))
                .department("Finance")
                .position("Accountant")
                .baseSalary(35000.0)
                .status(EmploymentStatus.ACTIVE)
                .joiningDate(LocalDate.of(2021, 3, 1))
                .user(null)
                .build();

        employeeRepository.saveAll(List.of(emp1, emp2));
        log.info("Sample employees seeded.");
    }
}