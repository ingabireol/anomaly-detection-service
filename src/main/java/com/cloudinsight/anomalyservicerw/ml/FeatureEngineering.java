package com.cloudinsight.anomalyservicerw.ml;

import com.cloudinsight.anomalyservicerw.model.DailyCostMetric;
import com.cloudinsight.anomalyservicerw.model.FeatureVector;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Converts DailyCostMetric -> FeatureVector and supports batch transforms.
 *
 * Current feature vector layout (double[]):
 *  [0] cost (double)
 *  [1] rollingAvg (double)
 *  [2] rollingStdDev (double)
 *  [3] sampleCount (double)
 *
 */
@Component
@Slf4j
public class FeatureEngineering {
    /**
     * Convert a single metric to FeatureVector.
     */
    public FeatureVector fromMetric(DailyCostMetric metric) {
        double cost = safeDouble(metric.getCost());
        double rollingAvg = safeDouble(metric.getRollingAvg());
        double rollingStd = safeDouble(metric.getRollingStdDev());
        double sampleCount = metric.getSampleCount() == null ? 0.0 : metric.getSampleCount().doubleValue();

        double[] values = new double[] { cost, rollingAvg, rollingStd, sampleCount };

        return FeatureVector.builder()
                .values(values)
                .accountId(metric.getAccountId())
                .serviceName(metric.getServiceName())
                .region(metric.getRegion())
                .date(metric.getDate())
                .build();
    }

    /**
     * Convert list of DailyCostMetric -> list of FeatureVector (same order).
     */
    public List<FeatureVector> fromMetrics(List<DailyCostMetric> metrics) {
        if (metrics == null || metrics.isEmpty()) return Collections.emptyList();
        return metrics.stream().map(this::fromMetric).collect(Collectors.toList());
    }

    /**
     * Convert a list of FeatureVector -> 2D double array for Smile training/prediction.
     */
    public double[][] to2DArray(List<FeatureVector> vectors) {
        if (vectors == null || vectors.isEmpty()) return new double[0][0];
        int n = vectors.size();
        int dim = vectors.get(0).length();
        double[][] data = new double[n][dim];
        for (int i = 0; i < n; i++) {
            data[i] = Arrays.copyOf(vectors.get(i).getValues(), dim);
        }
        return data;
    }

    /**
     * Safely extract double value from BigDecimal (treat null as 0).
     */
    private double safeDouble(BigDecimal bd) {
        if (bd == null) return 0.0;
        try {
            return bd.doubleValue();
        } catch (Exception ex) {
            log.warn("Failed to convert BigDecimal to double: {}", ex.getMessage());
            return 0.0;
        }
    }
}
