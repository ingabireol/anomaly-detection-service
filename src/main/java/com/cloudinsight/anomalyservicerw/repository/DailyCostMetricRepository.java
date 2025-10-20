package com.cloudinsight.anomalyservicerw.repository;

import com.cloudinsight.anomalyservicerw.model.DailyCostMetric;
import com.cloudinsight.anomalyservicerw.repository.custom.CustomDailyCostMetricRepository;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DailyCostMetricRepository extends MongoRepository<DailyCostMetric, String>, CustomDailyCostMetricRepository {

    @Query("{'serviceName': ?0, 'date': {$gte: ?1, $lte: ?2}}")
    List<DailyCostMetric> findByServiceAndDateRange(String serviceName, LocalDate start, LocalDate end);

    @Query("{'date': {$gte: ?0, $lte: ?1}}")
    List<DailyCostMetric> findAllWithinDateRange(LocalDate start, LocalDate end);
}
