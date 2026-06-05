package com.ne.backend.service;

import com.ne.backend.dto.MeterReadingRequest;
import com.ne.backend.dto.MeterReadingResponse;
import com.ne.backend.entity.Meter;
import com.ne.backend.entity.MeterReading;
import com.ne.backend.enums.MeterStatus;
import com.ne.backend.exception.AppException;
import com.ne.backend.exception.ResourceNotFoundException;
import com.ne.backend.repository.MeterReadingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MeterReadingService {

    private final MeterReadingRepository meterReadingRepository;
    private final MeterService meterService;

    @Transactional
    public MeterReadingResponse capture(MeterReadingRequest request) {
        Meter meter = meterService.findById(request.getMeterId());

        // Rule: meter must be active
        if (meter.getStatus() != MeterStatus.ACTIVE) {
            throw new AppException("Cannot capture reading for an inactive meter: " + meter.getMeterNumber());
        }

        // Rule: current reading must be greater than previous reading
        if (request.getCurrentReading() <= request.getPreviousReading()) {
            throw new AppException("Current reading must be greater than previous reading");
        }

        int month = request.getReadingDate().getMonthValue();
        int year = request.getReadingDate().getYear();

        // Rule: only one reading per meter per month/year
        if (meterReadingRepository.existsByMeterIdAndReadingMonthAndReadingYear(meter.getId(), month, year)) {
            throw new AppException(
                String.format("A reading for meter %s already exists for %02d/%d", meter.getMeterNumber(), month, year)
            );
        }

        double consumption = request.getCurrentReading() - request.getPreviousReading();

        MeterReading reading = MeterReading.builder()
                .meter(meter)
                .previousReading(request.getPreviousReading())
                .currentReading(request.getCurrentReading())
                .readingDate(request.getReadingDate())
                .readingMonth(month)
                .readingYear(year)
                .consumption(consumption)
                .build();

        return toResponse(meterReadingRepository.save(reading));
    }

    public List<MeterReadingResponse> getByMeter(Long meterId) {
        return meterReadingRepository.findByMeterId(meterId)
                .stream().map(this::toResponse).toList();
    }

    public MeterReadingResponse getById(Long id) {
        return toResponse(meterReadingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meter reading not found: " + id)));
    }

    public List<MeterReadingResponse> getAll() {
        return meterReadingRepository.findAll().stream().map(this::toResponse).toList();
    }

    public MeterReadingResponse toResponse(MeterReading r) {
        return MeterReadingResponse.builder()
                .id(r.getId())
                .meterId(r.getMeter().getId())
                .meterNumber(r.getMeter().getMeterNumber())
                .previousReading(r.getPreviousReading())
                .currentReading(r.getCurrentReading())
                .consumption(r.getConsumption())
                .readingDate(r.getReadingDate())
                .readingMonth(r.getReadingMonth())
                .readingYear(r.getReadingYear())
                .build();
    }
}
