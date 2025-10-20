package com.cloudinsight.anomalyservicerw.ml.storage;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

@Service
public interface ModelStorage {

    /**
     * Save the given model bytes to storage with the given version or name.
     * Implementation detail: could accept a serialized object or bytes.
     */
    void save(byte[] modelBytes, String version) throws IOException;

    /**
     * Load currently deployed model bytes.
     */
    Optional<byte[]> load() throws IOException;

    /**
     * Get the path (or identifier) used by the storage.
     */
    Path getModelPath();
}
