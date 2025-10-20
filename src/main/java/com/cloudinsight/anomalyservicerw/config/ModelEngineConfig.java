package com.cloudinsight.anomalyservicerw.config;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.cloudinsight.anomaly.ml.storage.LocalModelStorage;
import com.cloudinsight.anomaly.ml.storage.ModelStorage;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class ModelEngineConfig {

    private final AnomalyProperties properties;

    public ModelEngineConfig(AnomalyProperties properties) {
        this.properties = properties;
    }

    @Bean
    public ModelStorage modelStorage() {
        String basePath = properties.getModel().getBasePath();
        String fileName = properties.getModel().getDefaultFilename();

        File baseDir = new File(basePath);
        if (!baseDir.exists()) {
            boolean ok = baseDir.mkdirs();
            if (!ok) {
                log.warn("Could not create model base path: {}", baseDir.getAbsolutePath());
            } else {
                log.info("Created model base path: {}", baseDir.getAbsolutePath());
            }
        }
        File modelFile = new File(baseDir, fileName);
        log.info("Model storage initialized (path={})", modelFile.getAbsolutePath());
        return new LocalModelStorage(modelFile.getAbsolutePath());
    }

    @Bean(destroyMethod = "shutdown")
    public ExecutorService modelExecutorService() {
        int poolSize = properties.getExecutor().getThreadPoolSize();
        return Executors.newFixedThreadPool(Math.max(1, poolSize));
    }
}
