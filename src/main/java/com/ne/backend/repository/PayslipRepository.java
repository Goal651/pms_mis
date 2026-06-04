package com.ne.backend.repository;

import com.ne.backend.entity.Payslip;
import com.ne.backend.enums.PayslipStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PayslipRepository extends JpaRepository<Payslip, Long> {
    Optional<Payslip> findByEmployeeIdAndMonthAndYear(Long employeeId, Integer month, Integer year);
    List<Payslip> findByMonthAndYear(Integer month, Integer year);
    List<Payslip> findByEmployeeId(Long employeeId);
    List<Payslip> findByStatus(PayslipStatus status);
    boolean existsByEmployeeIdAndMonthAndYear(Long employeeId, Integer month, Integer year);
}
