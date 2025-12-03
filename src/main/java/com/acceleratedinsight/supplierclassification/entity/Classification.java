//package com.acceleratedinsight.supplierclassification.entity;
//
//import jakarta.persistence.*;
//import lombok.*;
//import org.hibernate.annotations.CreationTimestamp;
//
//import java.time.LocalDateTime;
//
//@Entity
//@Table(name = "classifications", indexes = {
//    @Index(name = "idx_classification_category", columnList = "category"),
//    @Index(name = "idx_classification_subcategory", columnList = "subcategory")
//})
//@Data
//@Builder
//@NoArgsConstructor
//@AllArgsConstructor
//@EqualsAndHashCode(exclude = "audit")
//@ToString(exclude = "audit")
//public class Classification {
//    
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    private Long id;
//    
//    @ManyToOne
//    @JoinColumn(name = "supplier_id", nullable = false)
//    private SupplierMaster supplier;
//    
//    @Column(name = "category", length = 200)
//    private String category;
//    
//    @Column(name = "subcategory", length = 200)
//    private String subcategory;
//    
//    @Column(name = "class1", length = 200)
//    private String class1;
//    
//    @Column(name = "class2", length = 200)
//    private String class2;
//    
//    @Column(name = "supplier_classification", length = 500)
//    private String supplierClassification;
//    
//    @Column(name = "brief_description", columnDefinition = "TEXT")
//    private String briefDescription;
//    
//    @Column(name = "full_ai_response", columnDefinition = "TEXT")
//    private String fullAiResponse;
//    
//    @Column(name = "confidence_score")
//    private Double confidenceScore;
//    
//    @Column(name = "model_used", length = 50)
//    private String modelUsed;
//    
//    @Column(name = "tokens_used")
//    private Integer tokensUsed;
//    
//    @Column(name = "processing_time_ms")
//    private Long processingTimeMs;
//    
//    @Column(name = "is_primary")
//    @Builder.Default
//    private Boolean isPrimary = true;
//    
//    @Column(name = "classification_source")
//    @Enumerated(EnumType.STRING)
//    @Builder.Default
//    private ClassificationSource classificationSource = ClassificationSource.AI;
//    
//    @Column(name = "created_at")
//    @CreationTimestamp
//    private LocalDateTime createdAt;
//    
//    public enum ClassificationSource {
//        AI,
//        MANUAL,
//        DATABASE_MATCH,
//        RULE_BASED
//    }
//}
