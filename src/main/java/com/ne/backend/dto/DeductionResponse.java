package com.ne.backend.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DeductionResponse {
    private Long id;
    private String deductionName;
    private Double percentage;
}
