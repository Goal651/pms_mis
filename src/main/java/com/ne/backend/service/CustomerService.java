package com.ne.backend.service;

import com.ne.backend.dto.CustomerRequest;
import com.ne.backend.dto.CustomerResponse;
import com.ne.backend.entity.Customer;
import com.ne.backend.entity.User;
import com.ne.backend.enums.CustomerStatus;
import com.ne.backend.enums.Role;
import com.ne.backend.enums.UserStatus;
import com.ne.backend.exception.AppException;
import com.ne.backend.exception.ResourceNotFoundException;
import com.ne.backend.repository.CustomerRepository;
import com.ne.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        if (customerRepository.existsByNationalId(request.getNationalId())) {
            throw new AppException("Customer with National ID already registered: " + request.getNationalId());
        }
        if (customerRepository.existsByEmail(request.getEmail())) {
            throw new AppException("Customer with email already registered: " + request.getEmail());
        }

        Optional<User> userOpt = userRepository.findByEmail(request.getEmail());
        User user = null;

        if(userOpt.isPresent() && userOpt.get().getRole() != Role.ROLE_CUSTOMER) {
            throw new AppException("Email already in use by another account: " + request.getEmail());
        }
        
        if (userOpt.isPresent()) {
            user = userOpt.get();
        } else {
            String tempPassword = "Customer@123";
            user = User.builder()
                    .fullNames(request.getFullNames())
                    .email(request.getEmail())
                    .countryCode("+250")
                    .phoneNumber(request.getPhoneNumber())
                    .password(passwordEncoder.encode(tempPassword))
                    .role(Role.ROLE_CUSTOMER)
                    .status(UserStatus.ACTIVE)
                    .build();
            userRepository.save(user);
        }
        Customer customer = Customer.builder()
                .fullNames(request.getFullNames())
                .nationalId(request.getNationalId())
                .email(request.getEmail())
                .phoneNumber(request.getPhoneNumber())
                .address(request.getAddress())
                .status(CustomerStatus.ACTIVE)
                .user(user)
                .build();

        Customer saved = customerRepository.save(customer);

        // Send login credentials to the customer
        emailService.sendCustomerWelcome(request.getEmail(), request.getFullNames());

        log.info("Customer registered with linked user account: {}", request.getEmail());
        return toResponse(saved);
    }

    public CustomerResponse getById(Long id) {
        return toResponse(findById(id));
    }

    public List<CustomerResponse> getAll() {
        return customerRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = findById(id);
        customer.setFullNames(request.getFullNames());
        customer.setEmail(request.getEmail());
        customer.setPhoneNumber(request.getPhoneNumber());
        customer.setAddress(request.getAddress());
        return toResponse(customerRepository.save(customer));
    }

    @Transactional
    public CustomerResponse updateStatus(Long id, CustomerStatus status) {
        System.out.println("Updating status for customer: " + id + " to: " + status);
        Customer customer = findById(id);
        customer.setStatus(status);
        System.out.println("Customer status updated: " + customer.getStatus());
        System.out.println("Customer: " + customer);
        return toResponse(customerRepository.save(customer));
    }

    public Customer findById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + id));
    }

    public CustomerResponse toResponse(Customer c) {
        return CustomerResponse.builder()
                .id(c.getId())
                .fullNames(c.getFullNames())
                .nationalId(c.getNationalId())
                .email(c.getEmail())
                .phoneNumber(c.getPhoneNumber())
                .address(c.getAddress())
                .status(c.getStatus())
                .userId(c.getUser() != null ? c.getUser().getId() : null)
                .createdAt(c.getCreatedAt())
                .build();
    }

    private String generateTempPassword() {
        String chars = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789@#$!";
        SecureRandom rng = new SecureRandom();
        StringBuilder sb = new StringBuilder(10);
        // Guarantee at least one uppercase, one digit, one special char
        sb.append("ABCDEFGHJKMNPQRSTUVWXYZ".charAt(rng.nextInt(23)));
        sb.append("23456789".charAt(rng.nextInt(8)));
        sb.append("@#$!".charAt(rng.nextInt(4)));
        for (int i = 3; i < 10; i++) {
            sb.append(chars.charAt(rng.nextInt(chars.length())));
        }
        // Shuffle
        char[] arr = sb.toString().toCharArray();
        for (int i = arr.length - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            char tmp = arr[i];
            arr[i] = arr[j];
            arr[j] = tmp;
        }
        return new String(arr);
    }
}
