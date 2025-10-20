package com.cloudinsight.anomalyservicerw.model;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.OffsetDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "model_metadata")
public class ModelMetadata {

    @Id
    private String id;

    @Indexed
    private String modelName;       // e.g., "isolation_forest_service_cost"

    @Indexed
    private String version;

    private OffsetDateTime trainedAt;

    private Integer trainingDataSize;

    /**
     * Training/validation metrics (map e.g., {"precision":0.8, "recall":0.6, "auc":0.72})
     */
    private Map<String, Double> metrics;
    private String modelPath;
    /**
     * Optional human note about training (hyperparams, dataset slice).
     */
    private String note;

    @CreatedDate
    private OffsetDateTime createdAt;
}
