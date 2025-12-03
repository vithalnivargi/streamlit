package com.acceleratedinsight.supplierclassification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// BatchInitiationResponse.java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchInitiationResponse {
    private String batchId;
    private Boolean success;
    private String message;
    private Integer totalRecords;
    private String fileName;
    private LocalDateTime createdAt;
}
