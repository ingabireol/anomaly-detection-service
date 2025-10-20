package com.cloudinsight.anomalyservicerw.model;

import lombok.*;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Objects;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeatureVector implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Numeric feature array in the exact order expected by the model.
     */
    private double[] values;

    /**
     * Metadata (not used by model directly, but useful for mapping predictions back to domain).
     */
    private String accountId;
    private String serviceName;
    private String region;
    private LocalDate date;

    /**
     * Optional label (for supervised scenarios). e.g., "NORMAL" or "ANOMALY"
     */
    private String label;

    public double[] getValues() {
        return values;
    }

    public int length() {
        return values == null ? 0 : values.length;
    }

    public double get(int idx) {
        return values[idx];
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FeatureVector)) return false;
        FeatureVector that = (FeatureVector) o;
        return Arrays.equals(values, that.values) &&
               Objects.equals(accountId, that.accountId) &&
               Objects.equals(serviceName, that.serviceName) &&
               Objects.equals(region, that.region) &&
               Objects.equals(date, that.date);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(accountId, serviceName, region, date);
        result = 31 * result + Arrays.hashCode(values);
        return result;
    }
}
