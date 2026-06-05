package com.ne.backend.service;

import com.ne.backend.dto.MeterRequest;
import com.ne.backend.dto.MeterResponse;
import com.ne.backend.entity.Customer;
import com.ne.backend.entity.Meter;
import com.ne.backend.enums.MeterStatus;
import com.ne.backend.exception.AppException;
import com.ne.backend.exception.ResourceNotFoundException;
import com.ne.backend.repository.MeterRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MeterService {

    private final MeterRepository meterRepository;
    private final CustomerService customerService;

    @Transactional
    public MeterResponse create(MeterRequest request) {
        if (meterRepository.existsByMeterNumber(request.getMeterNumber())) {
            throw new AppException("Meter number already exists: " + request.getMeterNumber());
        }

        Customer customer = customerService.findById(request.getCustomerId());

        Meter meter = Meter.builder()
                .meterNumber(request.getMeterNumber())
                .meterType(request.getMeterType())
                .installationDate(request.getInstallationDate())
                .status(MeterStatus.ACTIVE)
                .customer(customer)
                .build();

        return toResponse(meterRepository.save(meter));
    }

    public MeterResponse getById(Long id) {
        return toResponse(findById(id));
    }

    public List<MeterResponse> getAll() {
        return meterRepository.findAll().stream().map(this::toResponse).toList();
    }

    public List<MeterResponse> getByCustomer(Long customerId) {
        return meterRepository.findByCustomerId(customerId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public MeterResponse updateStatus(Long id, MeterStatus status) {
        Meter meter = findById(id);
        meter.setStatus(status);
        return toResponse(meterRepository.save(meter));
    }

    public Meter findById(Long id) {
        return meterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meter not found with ID: " + id));
    }

    public MeterResponse toResponse(Meter m) {
        return MeterResponse.builder()
                .id(m.getId())
                .meterNumber(m.getMeterNumber())
                .meterType(m.getMeterType())
                .installationDate(m.getInstallationDate())
                .status(m.getStatus())
                .customerId(m.getCustomer().getId())
                .customerName(m.getCustomer().getFullNames())
                .build();
    }
}
