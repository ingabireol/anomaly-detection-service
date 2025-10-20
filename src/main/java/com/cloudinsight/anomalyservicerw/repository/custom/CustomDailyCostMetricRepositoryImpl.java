package com.cloudinsight.anomalyservicerw.repository.custom;

import com.cloudinsight.anomalyservicerw.model.DailyCostMetric;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class CustomDailyCostMetricRepositoryImpl implements CustomDailyCostMetricRepository {

    private final MongoTemplate mongoTemplate;

    @Override
    public List<DailyCostMetric> findRecentMetrics(String accountId, String serviceName, int limit) {
        Query query = new Query()
                .addCriteria(Criteria.where("accountId").is(accountId)
                        .and("serviceName").is(serviceName))
                .with(Sort.by(Sort.Direction.DESC, "date"))
                .limit(limit);
        return mongoTemplate.find(query, DailyCostMetric.class);
    }

    @Override
    public List<DailyCostMetric> findMetricsForRollingWindow(String accountId, String serviceName, LocalDate endDate, int daysBack) {
        LocalDate startDate = endDate.minusDays(daysBack);
        Query query = new Query()
                .addCriteria(Criteria.where("accountId").is(accountId)
                        .and("serviceName").is(serviceName)
                        .and("date").gte(startDate).lte(endDate))
                .with(Sort.by(Sort.Direction.ASC, "date"));
        return mongoTemplate.find(query, DailyCostMetric.class);
    }
}
