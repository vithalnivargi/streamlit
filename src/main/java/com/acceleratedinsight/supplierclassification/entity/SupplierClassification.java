package com.acceleratedinsight.supplierclassification.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;

@Entity
@Table(name = "supplier_classification", schema = "streamlit")
@Data
public class SupplierClassification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_id", length = 100)
    private String batchId;

    @Column(name = "supplier_name", length = 255)
    private String supplierName;

    @Column(name = "supplier_master", length = 255)
    private String supplierMaster;

    @Column(name = "titles", columnDefinition = "TEXT")
    private String titles;

    @Column(name = "snippets", columnDefinition = "TEXT")
    private String snippets;

    @Column(name = "supplier_classification", length = 255)
    private String supplierClassification;

    @Column(name = "brief_description", columnDefinition = "TEXT")
    private String briefDescription;

    @Column(name = "full_ai_response", columnDefinition = "TEXT")
    private String fullAiResponse;

    @Column(name = "offerings", columnDefinition = "TEXT")
    private String offerings;

    @Column(name = "response_time", precision = 6, scale = 2)
    private BigDecimal responseTime;

    @Column(name = "urls", columnDefinition = "TEXT")
    private String urls;

    @Column(name = "first_url", length = 255)
    private String firstUrl;

    @Column(name = "category", length = 255)
    private String category;

    @Column(name = "subcategory", length = 255)
    private String subcategory;

    @Column(name = "match_confidence", length = 50)
    private String matchConfidence;

    @Column(name = "confidence_score", precision = 6, scale = 2)
    private BigDecimal confidenceScore;

    @Column(name = "class1", length = 255)
    private String class1;

    @Column(name = "class2", length = 255)
    private String class2;
}
