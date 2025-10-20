package com.cloudinsight.anomalyservicerw.ml.storage;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.Optional;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LocalModelStorage implements ModelStorage {

    private final Path modelPath;

    public LocalModelStorage(String modelPathStr) {
        this.modelPath = Paths.get(modelPathStr).toAbsolutePath();
        try {
            File p = this.modelPath.getParent().toFile();
            if (!p.exists()) {
                boolean ok = p.mkdirs();
                if (!ok) {
                    log.warn("Unable to create model parent directories: {}", p.getAbsolutePath());
                }
            }
            if (!Files.exists(this.modelPath)) {
                // create empty placeholder file
                Files.createFile(this.modelPath);
            }
        } catch (IOException e) {
            log.warn("Failed to initialize model file path {}: {}", modelPathStr, e.getMessage());
        }
        log.info("LocalModelStorage initialized at {}", this.modelPath);
    }

    @Override
    public void save(byte[] modelBytes, String version) throws IOException {
        // Optionally write a versioned backup first
        Path backup = modelPath.resolveSibling(modelPath.getFileName().toString() + "." + System.currentTimeMillis() + ".bak");
        try {
            if (Files.exists(modelPath) && Files.size(modelPath) > 0) {
                Files.copy(modelPath, backup, StandardCopyOption.REPLACE_EXISTING);
                log.info("Backed up previous model to {}", backup);
            }
        } catch (IOException ex) {
            log.warn("Could not create model backup: {}", ex.getMessage());
        }

        Files.write(modelPath, modelBytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        log.info("Saved model (version: {}) to {}", version, modelPath);
    }

    @Override
    public Optional<byte[]> load() throws IOException {
        if (Files.exists(modelPath) && Files.size(modelPath) > 0) {
            byte[] data = Files.readAllBytes(modelPath);
            log.info("Loaded model from {}", modelPath);
            return Optional.of(data);
        } else {
            log.info("No model found at {}; returning empty", modelPath);
            return Optional.empty();
        }
    }

    @Override
    public Path getModelPath() {
        return modelPath;
    }
}
