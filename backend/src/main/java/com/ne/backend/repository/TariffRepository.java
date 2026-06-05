package com.ne.backend.repository;

import com.ne.backend.entity.Tariff;
import com.ne.backend.enums.MeterType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TariffRepository extends JpaRepository<Tariff, Long> {

    List<Tariff> findByMeterTypeAndActiveTrue(MeterType meterType);

    /**
     * Finds the latest applicable tariff for a given meter type on a specific date.
     */
    @Query("""
        SELECT t FROM Tariff t
        WHERE t.meterType = :meterType
          AND t.active = true
          AND t.effectiveFrom <= :date
          AND (t.effectiveTo IS NULL OR t.effectiveTo >= :date)
        ORDER BY t.effectiveFrom DESC
        LIMIT 1
        """)
    Optional<Tariff> findActiveTariffForDate(
            @Param("meterType") MeterType meterType,
            @Param("date") LocalDate date
    );
}
