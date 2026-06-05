package com.ne.backend.repository;

import com.ne.backend.entity.MeterReading;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MeterReadingRepository extends JpaRepository<MeterReading, Long> {
    boolean existsByMeterIdAndReadingMonthAndReadingYear(Long meterId, int month, int year);
    List<MeterReading> findByMeterId(Long meterId);
    Optional<MeterReading> findByMeterIdAndReadingMonthAndReadingYear(Long meterId, int month, int year);
}
