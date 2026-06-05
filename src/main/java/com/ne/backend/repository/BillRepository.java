package com.ne.backend.repository;

import com.ne.backend.entity.Bill;
import com.ne.backend.enums.BillStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BillRepository extends JpaRepository<Bill, Long> {
    Optional<Bill> findByBillReference(String billReference);
    List<Bill> findByCustomerId(Long customerId);
    List<Bill> findByStatus(BillStatus status);
    List<Bill> findByCustomerIdAndBillingYearAndBillingMonth(Long customerId, int year, int month);
    boolean existsByMeterReadingId(Long meterReadingId);
}
