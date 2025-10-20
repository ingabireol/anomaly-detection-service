package com.cloudinsight.anomalyservicerw.model;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "anomalies")
public class AnomalyRecord {

    @Id
    private String id;

    @Indexed
    private String accountId;

    @Indexed
    private String serviceName;

    @Indexed
    private String region;

    /**
     * The date for which the anomaly was detected (the metric date).
     */
    @Indexed
    private LocalDate metricDate;

    private OffsetDateTime detectedAt;
    private BigDecimal expectedValue;

    private BigDecimal actualValue;
    private Double deviationPercent;

    private Severity severity;

    /**
     * Model-provided confidence/score (0.0 - 1.0).
     */
    private Double modelConfidence;
    private String modelVersion;
    private String note;
    private AnomalyStatus status;

    @CreatedDate
    private OffsetDateTime createdAt;
    public boolean isResolved() {
        return status == AnomalyStatus.RESOLVED;
    }

    public void markResolved(String note) {
        this.status = AnomalyStatus.RESOLVED;
        this.note = note;
    }
}
