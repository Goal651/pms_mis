package com.ne.backend.repository;

import com.ne.backend.entity.Customer;
import com.ne.backend.enums.CustomerStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByNationalId(String nationalId);
    Optional<Customer> findByEmail(String email);
    boolean existsByNationalId(String nationalId);
    boolean existsByEmail(String email);
    List<Customer> findByStatus(CustomerStatus status);
    Optional<Customer> findByUserId(Long userId);
}
