package com.cloudinsight.anomalyservicerw.repository;

import com.cloudinsight.anomalyservicerw.model.AnomalyRecord;
import com.cloudinsight.anomalyservicerw.model.AnomalyStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface AnomalyRecordRepository extends MongoRepository<AnomalyRecord, String>{
}
