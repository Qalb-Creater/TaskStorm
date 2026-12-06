
package com.taskstorm.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public class ExecutionAnalyticsService {

    private final List<Map<String, Object>> history =
            new CopyOnWriteArrayList<>();

    public void recordExecution(
            String taskId,
            String taskName,
            String taskType,
            long executionTime,
            String status
    ) {
        Map<String, Object> record = new LinkedHashMap<>();

        record.put("taskId", taskId);
        record.put("taskName", taskName);
        record.put("taskType", taskType);
        record.put("executionTimeMs", executionTime);
        record.put("status", status);
        record.put("timestamp", System.currentTimeMillis());

        history.add(record);
    }

    public List<Map<String, Object>> getHistory() {
        return new ArrayList<>(history);
    }

    public Map<String, Object> getStatistics() {
        int total = history.size();
        int completed = 0;
        int failed = 0;
        long totalTime = 0;
        long fastest = Long.MAX_VALUE;
        long slowest = 0;

        for (Map<String, Object> record : history) {
            String status = String.valueOf(record.get("status"));
            long time = ((Number) record.get("executionTimeMs")).longValue();

            if ("COMPLETED".equalsIgnoreCase(status)) {
                completed++;
            }

            if ("FAILED".equalsIgnoreCase(status)) {
                failed++;
            }

            totalTime += time;
            fastest = Math.min(fastest, time);
            slowest = Math.max(slowest, time);
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("totalExecutions", total);
        result.put("completedExecutions", completed);
        result.put("failedExecutions", failed);
        result.put("averageExecutionTimeMs",
                total == 0 ? 0 : totalTime / (double) total);
        result.put("fastestExecutionMs",
                total == 0 ? 0 : fastest);
        result.put("slowestExecutionMs", slowest);
        result.put("successRate",
                total == 0 ? 0 : completed * 100.0 / total);

        return result;
    }

    public void clearHistory() {
        history.clear();
    }
}
