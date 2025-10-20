package com.cloudinsight.anomalyservicerw.service;

import com.cloudinsight.anomalyservicerw.model.*;
import com.cloudinsight.anomalyservicerw.ml.ModelPredictor;
import com.cloudinsight.anomalyservicerw.ml.ModelTrainer;
import com.cloudinsight.anomalyservicerw.repository.AnomalyRecordRepository;
import com.cloudinsight.anomalyservicerw.repository.DailyCostMetricRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@Transactional
public class AnomalyDetectionService {

    private final ModelTrainer trainer;
    private final ModelPredictor predictor;
    private final DailyCostMetricRepository metricRepository;
    private final AnomalyRecordRepository anomalyRepository;

    public AnomalyDetectionService(ModelTrainer trainer,
                                   ModelPredictor predictor,
                                   DailyCostMetricRepository metricRepository,
                                   AnomalyRecordRepository anomalyRepository) {
        this.trainer = trainer;
        this.predictor = predictor;
        this.metricRepository = metricRepository;
        this.anomalyRepository = anomalyRepository;
    }

    /**
     * Train a model for the given context and persist its metadata.
     */
    public ModelMetadata trainAndSaveModel(String accountId, String serviceName, String region) throws IOException {
        log.info("Starting training for service={} account={} region={}", serviceName, accountId, region);
        return trainer.trainModel(accountId, serviceName, region);
    }

    /**
     * Detect anomalies using the latest model.
     * Loads recent metrics and flags anomalies.
     */
    public List<AnomalyRecord> detectAnomalies(String accountId, String serviceName, String region, int lookbackDays) {
        Objects.requireNonNull(serviceName, "serviceName is required");
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(lookbackDays);

        List<DailyCostMetric> metrics = metricRepository.findByServiceAndDateRange(serviceName, start, end);
        if (metrics.isEmpty()) {
            log.warn("No recent metrics found for service={} between {} - {}", serviceName, start, end);
            return Collections.emptyList();
        }

        // Use predictor to score the recent metrics
        List<ModelPredictor.PredictionResult> results = predictor.predict(accountId, serviceName, region, metrics);

        // Convert results into anomaly records
        List<AnomalyRecord> anomalies = results.stream()
                .filter(ModelPredictor.PredictionResult::anomaly)
                .map(r -> AnomalyRecord.builder()
                        .accountId(accountId)
                        .serviceName(serviceName)
                        .region(region)
                        .metricDate(r.metric().getDate())
                        .cost(r.metric().getCost())
                        .score(r.score())
                        .threshold(properties.getModel().getThreshold())
                        .isAnomaly(true)
                        .detectedAt(OffsetDateTime.now())
                        .build())
                .collect(Collectors.toList());

        // Save anomalies if any
        if (!anomalies.isEmpty()) {
            anomalyRepository.saveAll(anomalies);
            log.info("Detected and saved {} anomalies for service={} account={}", anomalies.size(), serviceName, accountId);
        } else {
            log.info("No anomalies detected for service={} in last {} days", serviceName, lookbackDays);
        }

        return anomalies;
    }

    /**
     * Retrieve stored anomalies for visualization or API response.
     */
    @Transactional(readOnly = true)
    public List<AnomalyRecord> getRecentAnomalies(String accountId, String serviceName, String region, int limit) {
        return anomalyRepository.findTopByAccountAndServiceAndRegion(accountId, serviceName, region, limit);
    }
}
