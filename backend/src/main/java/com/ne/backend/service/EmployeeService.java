package com.ne.backend.service;

import com.ne.backend.dto.EmployeeRequest;
import com.ne.backend.dto.EmployeeResponse;
import com.ne.backend.entity.Employee;
import com.ne.backend.entity.User;
import com.ne.backend.enums.EmploymentStatus;
import com.ne.backend.enums.Role;
import com.ne.backend.enums.UserStatus;
import com.ne.backend.exception.ResourceNotFoundException;
import com.ne.backend.repository.EmployeeRepository;
import com.ne.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public EmployeeResponse createEmployee(EmployeeRequest request) {
        log.info("Creating employee with email: {}", request.getEmail());

        if (employeeRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Employee with email already exists: " + request.getEmail());
        }

        long count = employeeRepository.count() + 1;
        String employeeId = String.format("EMP-%03d", count);

        // Automatically create a linked user account for this employee
        User user;
        if (request.getUserId() != null) {
            user = userRepository.findById(request.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + request.getUserId()));
        } else {
            // Create user account using email as username, default password
            if (!userRepository.existsByEmail(request.getEmail())) {
                long userCount = userRepository.count() + 1;
                user = User.builder()
                        .code(employeeId)
                        .firstName(request.getFirstName())
                        .lastName(request.getLastName())
                        .email(request.getEmail())
                        .password(passwordEncoder.encode("Employee@1234"))
                        .mobile(request.getMobile())
                        .status(UserStatus.ACTIVE)
                        .roles(Set.of(Role.ROLE_EMPLOYEE))
                        .build();
                user = userRepository.save(user);
            } else {
                user = userRepository.findByEmail(request.getEmail()).orElse(null);
            }
        }

        Employee employee = Employee.builder()
                .employeeId(employeeId)
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .district(request.getDistrict())
                .mobile(request.getMobile())
                .dateOfBirth(request.getDateOfBirth())
                .department(request.getDepartment())
                .position(request.getPosition())
                .baseSalary(request.getBaseSalary())
                .status(request.getStatus() != null ? request.getStatus() : EmploymentStatus.ACTIVE)
                .joiningDate(request.getJoiningDate())
                .user(user)
                .build();

        Employee saved = employeeRepository.save(employee);
        log.info("Employee created successfully with ID: {}", saved.getEmployeeId());
        return toResponse(saved);
    }

    public List<EmployeeResponse> getAllEmployees() {
        return employeeRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public EmployeeResponse getEmployeeById(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + id));
        return toResponse(employee);
    }

    public EmployeeResponse getEmployeeByEmployeeId(String employeeId) {
        Employee employee = employeeRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + employeeId));
        return toResponse(employee);
    }

    @Transactional
    public EmployeeResponse updateEmployee(Long id, EmployeeRequest request) {
        log.info("Updating employee with id: {}", id);

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + id));

        // Check for email conflict (only if changing email)
        if (!employee.getEmail().equals(request.getEmail()) && employeeRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already in use: " + request.getEmail());
        }

        employee.setFirstName(request.getFirstName());
        employee.setLastName(request.getLastName());
        employee.setEmail(request.getEmail());
        employee.setDistrict(request.getDistrict());
        employee.setMobile(request.getMobile());
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setDepartment(request.getDepartment());
        employee.setPosition(request.getPosition());
        employee.setBaseSalary(request.getBaseSalary());
        if (request.getStatus() != null) {
            employee.setStatus(request.getStatus());
        }
        employee.setJoiningDate(request.getJoiningDate());

        Employee updated = employeeRepository.save(employee);
        log.info("Employee updated: {}", updated.getEmployeeId());
        return toResponse(updated);
    }

    @Transactional
    public void deleteEmployee(Long id) {
        if (!employeeRepository.existsById(id)) {
            throw new ResourceNotFoundException("Employee not found with id: " + id);
        }
        employeeRepository.deleteById(id);
        log.info("Employee deleted with id: {}", id);
    }

    public EmployeeResponse toResponse(Employee employee) {
        return EmployeeResponse.builder()
                .id(employee.getId())
                .employeeId(employee.getEmployeeId())
                .firstName(employee.getFirstName())
                .lastName(employee.getLastName())
                .email(employee.getEmail())
                .district(employee.getDistrict())
                .mobile(employee.getMobile())
                .dateOfBirth(employee.getDateOfBirth())
                .department(employee.getDepartment())
                .position(employee.getPosition())
                .baseSalary(employee.getBaseSalary())
                .status(employee.getStatus())
                .joiningDate(employee.getJoiningDate())
                .build();
    }
}
