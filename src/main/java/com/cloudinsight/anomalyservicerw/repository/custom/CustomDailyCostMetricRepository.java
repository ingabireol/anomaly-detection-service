package com.cloudinsight.anomalyservicerw.repository.custom;

import com.cloudinsight.anomalyservicerw.model.DailyCostMetric;

import java.time.LocalDate;
import java.util.List;

public interface CustomDailyCostMetricRepository {
    List<DailyCostMetric> findRecentMetrics(String accountId, String serviceName, int limit);
    List<DailyCostMetric> findMetricsForRollingWindow(String accountId, String serviceName, LocalDate endDate, int daysBack);
}
