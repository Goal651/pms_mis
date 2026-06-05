package com.ne.backend.repository;

import com.ne.backend.entity.Meter;
import com.ne.backend.enums.MeterStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MeterRepository extends JpaRepository<Meter, Long> {
    Optional<Meter> findByMeterNumber(String meterNumber);
    boolean existsByMeterNumber(String meterNumber);
    List<Meter> findByCustomerId(Long customerId);
    List<Meter> findByStatus(MeterStatus status);
}
