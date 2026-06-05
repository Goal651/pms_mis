package com.ne.backend.service;

import com.ne.backend.dto.CustomerRequest;
import com.ne.backend.dto.CustomerResponse;
import com.ne.backend.entity.Customer;
import com.ne.backend.enums.CustomerStatus;
import com.ne.backend.exception.AppException;
import com.ne.backend.exception.ResourceNotFoundException;
import com.ne.backend.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerService {

    private final CustomerRepository customerRepository;

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        if (customerRepository.existsByNationalId(request.getNationalId())) {
            throw new AppException("Customer with National ID already registered: " + request.getNationalId());
        }
        if (customerRepository.existsByEmail(request.getEmail())) {
            throw new AppException("Customer with email already registered: " + request.getEmail());
        }

        Customer customer = Customer.builder()
                .fullNames(request.getFullNames())
                .nationalId(request.getNationalId())
                .email(request.getEmail())
                .phoneNumber(request.getPhoneNumber())
                .address(request.getAddress())
                .status(CustomerStatus.ACTIVE)
                .build();

        return toResponse(customerRepository.save(customer));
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
        Customer customer = findById(id);
        customer.setStatus(status);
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
                .createdAt(c.getCreatedAt())
                .build();
    }
}
