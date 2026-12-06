
package com.taskstorm.core;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class CudaExperimentService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public Map<String, Object> getCudaResults() {
        Path[] possiblePaths = {
                Path.of("../experiments/cuda/cuda_results.json"),
                Path.of("experiments/cuda/cuda_results.json")
        };

        for (Path path : possiblePaths) {
            if (Files.exists(path)) {
                try {
                    Map<String, Object> results = objectMapper.readValue(
                            Files.readString(path),
                            new TypeReference<Map<String, Object>>() {}
                    );

                    Map<String, Object> response = new LinkedHashMap<>();
                    response.put("status", "AVAILABLE");
                    response.put("experiment", "CUDA GPU Performance");
                    response.put("platform", "Google Colab");
                    response.put("gpu", "NVIDIA Tesla T4");
                    response.put("executionType", "Previously recorded experiment");
                    response.put("results", results);

                    return response;

                } catch (IOException e) {
                    return Map.of(
                            "status", "ERROR",
                            "message", "Could not read CUDA results: " + e.getMessage()
                    );
                }
            }
        }

        return Map.of(
                "status", "NOT_FOUND",
                "experiment", "CUDA GPU Performance",
                "platform", "Google Colab",
                "message", "CUDA results file was not found.",
                "expectedFile", "experiments/cuda/cuda_results.json"
        );
    }
}
