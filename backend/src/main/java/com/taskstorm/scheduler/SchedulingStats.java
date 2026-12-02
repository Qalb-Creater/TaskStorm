package com.taskstorm.scheduler;

import java.util.LinkedHashMap;
import java.util.Map;

public class SchedulingStats {

    private final String strategy;
    private final long schedulingTimeMs;
    private final Map<String, Integer> tasksPerWorker;
    private final Map<String, Long> estimatedLoadPerWorker;

    public SchedulingStats(
            String strategy,
            long schedulingTimeMs,
            Map<String, Integer> tasksPerWorker,
            Map<String, Long> estimatedLoadPerWorker
    ) {
        this.strategy = strategy;
        this.schedulingTimeMs = schedulingTimeMs;
        this.tasksPerWorker = new LinkedHashMap<>(tasksPerWorker);
        this.estimatedLoadPerWorker =
                new LinkedHashMap<>(estimatedLoadPerWorker);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> result = new LinkedHashMap<>();

        result.put("strategy", strategy);
        result.put("schedulingTimeMs", schedulingTimeMs);
        result.put("tasksPerWorker", tasksPerWorker);
        result.put("estimatedLoadPerWorker", estimatedLoadPerWorker);

        return result;
    }
}