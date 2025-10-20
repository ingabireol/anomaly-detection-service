package com.cloudinsight.anomalyservicerw.model;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.*;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "daily_cost_metrics")
@CompoundIndexes({
    @CompoundIndex(name = "acct_service_date_idx", def = "{'accountId': 1, 'serviceName': 1, 'date': 1}", unique = true)
})
public class DailyCostMetric {

    @Id
    private String id;

    @Indexed
    private String accountId;

    @Indexed
    private String serviceName;

    @Indexed
    private String region;

    private String usageType;

    @Indexed
    private LocalDate date;

    private BigDecimal cost;
    private BigDecimal rollingAvg;
    private BigDecimal rollingStdDev;
    private Integer sampleCount;
    @CreatedDate
    private OffsetDateTime createdAt;
    public boolean isZeroCost() {
        return cost == null || BigDecimal.ZERO.compareTo(cost) == 0;
    }
}
