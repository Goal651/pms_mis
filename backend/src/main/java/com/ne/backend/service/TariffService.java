package com.ne.backend.service;

import com.ne.backend.dto.TariffRequest;
import com.ne.backend.dto.TariffResponse;
import com.ne.backend.entity.Tariff;
import com.ne.backend.enums.MeterType;
import com.ne.backend.exception.ResourceNotFoundException;
import com.ne.backend.repository.TariffRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TariffService {

    private final TariffRepository tariffRepository;

    @Transactional
    public TariffResponse create(TariffRequest request) {
        Tariff tariff = Tariff.builder()
                .name(request.getName())
                .meterType(request.getMeterType())
                .tariffType(request.getTariffType())
                .ratePerUnit(request.getRatePerUnit())
                .fixedCharge(request.getFixedCharge())
                .vatPercentage(request.getVatPercentage())
                .latePaymentPenalty(request.getLatePaymentPenalty())
                .effectiveFrom(request.getEffectiveFrom())
                .active(true)
                .build();
        return toResponse(tariffRepository.save(tariff));
    }

    public List<TariffResponse> getAll() {
        return tariffRepository.findAll().stream().map(this::toResponse).toList();
    }

    public List<TariffResponse> getByMeterType(MeterType meterType) {
        return tariffRepository.findByMeterTypeAndActiveTrue(meterType)
                .stream().map(this::toResponse).toList();
    }

    public TariffResponse getById(Long id) {
        return toResponse(findById(id));
    }

    @Transactional
    public TariffResponse deactivate(Long id) {
        Tariff tariff = findById(id);
        tariff.setActive(false);
        tariff.setEffectiveTo(LocalDate.now());
        return toResponse(tariffRepository.save(tariff));
    }

    public Tariff findActiveTariff(MeterType meterType, LocalDate date) {
        return tariffRepository.findActiveTariffForDate(meterType, date)
                .orElseThrow(() -> new ResourceNotFoundException(
                    "No active tariff found for " + meterType + " on " + date
                ));
    }

    public Tariff findById(Long id) {
        return tariffRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tariff not found: " + id));
    }

    public TariffResponse toResponse(Tariff t) {
        return TariffResponse.builder()
                .id(t.getId())
                .name(t.getName())
                .meterType(t.getMeterType())
                .tariffType(t.getTariffType())
                .ratePerUnit(t.getRatePerUnit())
                .fixedCharge(t.getFixedCharge())
                .vatPercentage(t.getVatPercentage())
                .latePaymentPenalty(t.getLatePaymentPenalty())
                .effectiveFrom(t.getEffectiveFrom())
                .effectiveTo(t.getEffectiveTo())
                .active(t.getActive())
                .createdAt(t.getCreatedAt())
                .build();
    }
}
