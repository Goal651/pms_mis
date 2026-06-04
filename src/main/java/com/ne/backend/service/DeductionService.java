package com.ne.backend.service;

import com.ne.backend.dto.DeductionRequest;
import com.ne.backend.dto.DeductionResponse;
import com.ne.backend.entity.Deduction;
import com.ne.backend.exception.ResourceNotFoundException;
import com.ne.backend.repository.DeductionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeductionService {

    private final DeductionRepository deductionRepository;

    @Transactional
    public DeductionResponse createDeduction(DeductionRequest request) {
        if (deductionRepository.existsByDeductionName(request.getDeductionName())) {
            throw new RuntimeException("Deduction already exists: " + request.getDeductionName());
        }
        Deduction deduction = Deduction.builder()
                .deductionName(request.getDeductionName())
                .percentage(request.getPercentage())
                .build();
        return toResponse(deductionRepository.save(deduction));
    }

    public List<DeductionResponse> getAllDeductions() {
        return deductionRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public DeductionResponse getDeductionById(Long id) {
        Deduction deduction = deductionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Deduction not found with id: " + id));
        return toResponse(deduction);
    }

    @Transactional
    public DeductionResponse updateDeduction(Long id, DeductionRequest request) {
        Deduction deduction = deductionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Deduction not found with id: " + id));
        deduction.setDeductionName(request.getDeductionName());
        deduction.setPercentage(request.getPercentage());
        return toResponse(deductionRepository.save(deduction));
    }

    @Transactional
    public void deleteDeduction(Long id) {
        if (!deductionRepository.existsById(id)) {
            throw new ResourceNotFoundException("Deduction not found with id: " + id);
        }
        deductionRepository.deleteById(id);
    }

    private DeductionResponse toResponse(Deduction deduction) {
        return DeductionResponse.builder()
                .id(deduction.getId())
                .deductionName(deduction.getDeductionName())
                .percentage(deduction.getPercentage())
                .build();
    }
}
