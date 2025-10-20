package com.cloudinsight.anomalyservicerw.ml;

import com.cloudinsight.anomalyservicerw.config.AnomalyProperties;
import com.cloudinsight.anomalyservicerw.model.DailyCostMetric;
import com.cloudinsight.anomalyservicerw.model.FeatureVector;
import com.cloudinsight.anomalyservicerw.model.ModelMetadata;
import com.cloudinsight.anomalyservicerw.ml.storage.ModelStorage;
import com.cloudinsight.anomalyservicerw.repository.ModelMetadataRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import smile.anomaly.IsolationForest;

import java.io.ByteArrayInputStream;
import java.io.ObjectInputStream;
import java.util.*;

/**
 * Handles model inference — scoring new data using trained models.
 */
@Component
@Slf4j
public class ModelPredictor {

    private final ModelMetadataRepository metadataRepository;
    private final ModelStorage modelStorage;
    private final FeatureEngineering featureEngineering;
    private final AnomalyProperties properties;

    // Simple in-memory cache of loaded models
    private final Map<String, IsolationForest> modelCache = new HashMap<>();

    public ModelPredictor(ModelMetadataRepository metadataRepository,
                          ModelStorage modelStorage,
                          FeatureEngineering featureEngineering,
                          AnomalyProperties properties) {
        this.metadataRepository = metadataRepository;
        this.modelStorage = modelStorage;
        this.featureEngineering = featureEngineering;
        this.properties = properties;
    }

    /**
     * Predict anomalies for given metrics (per service/account/region).
     */
    public List<PredictionResult> predict(String accountId, String serviceName, String region, List<DailyCostMetric> metrics) {
        Objects.requireNonNull(serviceName, "serviceName is required");
        if (metrics == null || metrics.isEmpty()) {
            throw new IllegalArgumentException("Metrics list cannot be empty for prediction");
        }

        // Build model name and load
        String modelName = buildModelName(accountId, serviceName, region);
        IsolationForest model = loadModel(modelName);
        if (model == null) {
            throw new IllegalStateException("No trained model found for: " + modelName);
        }

        // Convert input metrics → feature vectors → 2D array
        List<FeatureVector> vectors = featureEngineering.fromMetrics(metrics);
        double[][] data = featureEngineering.to2DArray(vectors);

        // Compute anomaly scores (0..1, higher = more anomalous)
        double[] scores = model.score(data);

        double threshold = properties.getModel().getThreshold(); // configurable cutoff (e.g., 0.65)
        List<PredictionResult> results = new ArrayList<>();

        for (int i = 0; i < metrics.size(); i++) {
            boolean isAnomaly = scores[i] > threshold;
            results.add(new PredictionResult(metrics.get(i), scores[i], isAnomaly));
        }

        log.info("Predicted {} records using model={} (threshold={})", results.size(), modelName, threshold);
        return results;
    }

    /**
     * Load model from cache or deserialize from storage.
     */
    private IsolationForest loadModel(String modelName) {
        if (modelCache.containsKey(modelName)) {
            return modelCache.get(modelName);
        }

        ModelMetadata metadata = metadataRepository.findTopByModelNameOrderByTrainedAtDesc(modelName)
                .orElse(null);

        if (metadata == null) {
            log.warn("Model metadata not found for {}", modelName);
            return null;
        }

        try {
            byte[] bytes = modelStorage.load().orElseThrow(() -> new IllegalStateException("Model file not found"));
            try (ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
                 ObjectInputStream ois = new ObjectInputStream(bis)) {
                IsolationForest model = (IsolationForest) ois.readObject();
                modelCache.put(modelName, model);
                return model;
            }
        } catch (Exception ex) {
            log.error("Failed to load model {}: {}", modelName, ex.getMessage(), ex);
            return null;
        }
    }

    private String buildModelName(String accountId, String serviceName, String region) {
        String k = serviceName;
        if (accountId != null) k = accountId + "_" + k;
        if (region != null) k = k + "_" + region;
        return k;
    }

    /**
     * Simple DTO representing one prediction result
     */
    public record PredictionResult(DailyCostMetric metric, double score, boolean anomaly) {
        @Override
        public String toString() {
            return String.format("PredictionResult[date=%s, service=%s, score=%.4f, anomaly=%s]",
                    metric.getDate(), metric.getServiceName(), score, anomaly);
        }
    }
}
