package com.acceleratedinsight.supplierclassification.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "processing_batches")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessingBatch {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "batch_id", unique = true, nullable = false, length = 100)
    private String batchId;
    
    @Column(name = "file_name", length = 500)
    private String fileName;
    
    @Column(name = "total_records")
    private Integer totalRecords;
    
    @Column(name = "processed_records")
    @Builder.Default
    private Integer processedRecords = 0;
    
    @Column(name = "successful_records")
    @Builder.Default
    private Integer successfulRecords = 0;
    
    @Column(name = "failed_records")
    @Builder.Default
    private Integer failedRecords = 0;
    
    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private BatchStatus status = BatchStatus.PENDING;
    
    @Column(name = "processing_mode")
    @Enumerated(EnumType.STRING)
    private ProcessingMode processingMode;
    
    @Column(name = "step1_completed")
    @Builder.Default
    private Boolean step1Completed = false;
    
    @Column(name = "step2_completed")
    @Builder.Default
    private Boolean step2Completed = false;
    
    @Column(name = "step3_completed")
    @Builder.Default
    private Boolean step3Completed = false;
    
    @Column(name = "step4_completed")
    @Builder.Default
    private Boolean step4Completed = false;
    
    @Column(name = "total_tokens_gpt4")
    @Builder.Default
    private Long totalTokensGpt4 = 0L;
    
    @Column(name = "total_tokens_gpt35")
    @Builder.Default
    private Long totalTokensGpt35 = 0L;
    
    @Column(name = "estimated_cost")
    @Builder.Default
    private Double estimatedCost = 0.0;
    
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
    
    @Column(name = "started_at")
    private LocalDateTime startedAt;
    
    @Column(name = "completed_at")
    private LocalDateTime completedAt;
    
    @Column(name = "created_at")
    @CreationTimestamp
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    @UpdateTimestamp
    private LocalDateTime updatedAt;
    
    public enum BatchStatus {
        PENDING,
        IN_PROGRESS,
        COMPLETED,
        FAILED,
        CANCELLED,
        ENRICHED,
        MATCHED,
        CLASSIFIED
    }
    
    public enum ProcessingMode {
        MANUAL,
        AUTOMATIC
    }
}
