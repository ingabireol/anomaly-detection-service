package com.cloudinsight.anomalyservicerw.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import lombok.Data;

@Data
@Component
@ConfigurationProperties(prefix = "anomaly")
public class AnomalyProperties {

    private Kafka kafka = new Kafka();
    private Model model = new Model();
    private Storage storage = new Storage();
    private Executor executor = new Executor();

    @Data
    public static class Kafka {
        private String bootstrapServers;
        private String consumerGroup = "anomaly-group";
        private String topicCost = "cost.daily.metrics";
        private String topicAnomaly = "anomaly.detected";
    }

    @Data
    public static class Model {
        private String basePath = "./models";
        private String defaultFilename = "isolation_forest.model";
        private int trees = 100;
        private int sampleSize = 256;
        private double threshold = 0.75; // decision threshold - tune later
        private int windowDays = 90;     // sliding window for training
        private int retrainDays = 7;     // retrain cadence
    }

    @Data
    public static class Storage {
        private String serializeFormat = "java-serialization";
    }

    @Data
    public static class Executor {
        private int threadPoolSize = 4;
    }
}
