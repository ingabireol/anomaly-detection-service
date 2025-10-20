package com.cloudinsight.anomalyservicerw.repository;

import com.cloudinsight.anomalyservicerw.model.ModelMetadata;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ModelMetadataRepository extends MongoRepository<ModelMetadata, String> {

    Optional<ModelMetadata> findTopByModelNameOrderByTrainedAtDesc(String modelName);

    boolean existsByModelNameAndVersion(String modelName, String version);
}
