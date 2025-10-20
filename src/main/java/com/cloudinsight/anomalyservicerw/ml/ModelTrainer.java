package com.cloudinsight.anomalyservicerw.ml;

import com.cloudinsight.anomalyservicerw.config.AnomalyProperties;
import com.cloudinsight.anomalyservicerw.model.FeatureVector;
import com.cloudinsight.anomalyservicerw.model.ModelMetadata;
import com.cloudinsight.anomalyservicerw.model.DailyCostMetric;
import com.cloudinsight.anomalyservicerw.ml.storage.ModelStorage;
import com.cloudinsight.anomalyservicerw.repository.DailyCostMetricRepository;
import com.cloudinsight.anomalyservicerw.repository.ModelMetadataRepository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import smile.anomaly.IsolationForest;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * This trainer trains per: accountId + serviceName + region (you can adapt).
 */
@Component
@Slf4j
public class ModelTrainer {

    private final DailyCostMetricRepository metricRepository;
    private final FeatureEngineering engineering;
    private final ModelStorage modelStorage;
    private final ModelMetadataRepository metadataRepository;
    private final AnomalyProperties properties;

    public ModelTrainer(DailyCostMetricRepository metricRepository,
                        FeatureEngineering engineering,
                        ModelStorage modelStorage,
                        ModelMetadataRepository metadataRepository,
                        AnomalyProperties properties) {
        this.metricRepository = metricRepository;
        this.engineering = engineering;
        this.modelStorage = modelStorage;
        this.metadataRepository = metadataRepository;
        this.properties = properties;
    }

    /**
     * Train a model for the given service (optionally pass accountId & region).
     *
     * @param accountId may be null to train global across accounts
     * @param serviceName required
     * @param region may be null
     * @return ModelMetadata describing the saved model
     */
    public ModelMetadata trainModel(String accountId, String serviceName, String region) throws IOException {
        Objects.requireNonNull(serviceName, "serviceName is required");

        int windowDays = properties.getModel().getWindowDays();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        String version = "v" + OffsetDateTime.now().format(fmt);

        // Fetch data
        List<DailyCostMetric> metrics;
        if (accountId != null && region != null) {
            metrics = metricRepository.findMetricsForRollingWindow(accountId, serviceName,
                    java.time.LocalDate.now(), windowDays);
        } else if (accountId != null) {
            metrics = metricRepository.findRecentMetrics(accountId, serviceName, windowDays);
        } else {
            java.time.LocalDate end = java.time.LocalDate.now();
            java.time.LocalDate start = end.minusDays(windowDays);
            metrics = metricRepository.findByServiceAndDateRange(serviceName, start, end);
        }

        if (metrics == null || metrics.isEmpty()) {
            log.warn("No training data found for service={} accountId={} region={}", serviceName, accountId, region);
            throw new IllegalStateException("Not enough data to train model");
        }

        // Feature extraction
        List<FeatureVector> vectors = engineering.fromMetrics(metrics);
        double[][] data = engineering.to2DArray(vectors);
        if (data.length == 0) {
            throw new IllegalStateException("No data after feature engineering");
        }

        // Isolation Forest params
        int trees = properties.getModel().getTrees();
        int maxDepth = (int) Math.log(data.length) / (int) Math.log(2); // reasonable default
        double subsample = 0.7;
        int extensionLevel = Math.max(0, data[0].length - 1);

        log.info("Training IsolationForest (service={}, account={}, region={}, rows={}, trees={}, depth={}, subsample={})",
                serviceName, accountId, region, data.length, trees, maxDepth, subsample);

        // ✅ Correct Smile 3.x way
        IsolationForest model = IsolationForest.fit(data, trees, maxDepth, subsample, extensionLevel);

        // Serialize model
        byte[] bytes;
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
             ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            oos.writeObject(model);
            oos.flush();
            bytes = bos.toByteArray();
        } catch (Exception ex) {
            log.error("Failed to serialize model: {}", ex.getMessage(), ex);
            throw new RuntimeException("Failed to serialize model", ex);
        }

        // Save model bytes
        modelStorage.save(bytes, version);

        // Save metadata
        ModelMetadata metadata = ModelMetadata.builder()
                .modelName(buildModelName(accountId, serviceName, region))
                .version(version)
                .trainedAt(OffsetDateTime.now())
                .trainingDataSize(data.length)
                .modelPath(modelStorage.getModelPath().toString())
                .metrics(Collections.emptyMap())
                .note("IsolationForest trees=" + trees + ", maxDepth=" + maxDepth + ", subsample=" + subsample)
                .build();

        metadata = metadataRepository.save(metadata);
        log.info("✅ Model trained and metadata saved: {}", metadata.getId());
        return metadata;
    }


    private String buildModelName(String accountId, String serviceName, String region) {
        String k = serviceName;
        if (accountId != null) k = accountId + "_" + k;
        if (region != null) k = k + "_" + region;
        return k;
    }
}
