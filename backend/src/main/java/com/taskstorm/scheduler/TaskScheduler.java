package com.taskstorm.scheduler;

import com.taskstorm.models.Task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TaskScheduler {

    private SchedulingStats lastStats;

    public List<List<Task>> scheduleTasks(
            List<Task> tasks,
            int workerCount,
            String strategy
    ) {
        if (workerCount <= 0) {
            throw new IllegalArgumentException(
                    "Worker count must be greater than zero"
            );
        }

        if (strategy == null) {
            throw new IllegalArgumentException(
                    "Scheduling strategy is required"
            );
        }

        long startTime = System.nanoTime();

        String selectedStrategy = strategy.toUpperCase();

        if (!List.of("ROUND_ROBIN", "LEAST_LOADED", "SJF")
                .contains(selectedStrategy)) {
            throw new IllegalArgumentException(
                    "Unknown scheduling strategy: " + strategy
            );
        }

        List<List<Task>> assignments = new ArrayList<>();
        long[] workerLoads = new long[workerCount];

        Map<String, Integer> tasksPerWorker = new LinkedHashMap<>();
        Map<String, Long> estimatedLoads = new LinkedHashMap<>();

        for (int i = 0; i < workerCount; i++) {
            assignments.add(new ArrayList<>());
            tasksPerWorker.put("Worker-" + (i + 1), 0);
            estimatedLoads.put("Worker-" + (i + 1), 0L);
        }

        List<Task> tasksToSchedule = new ArrayList<>(tasks);

        if ("SJF".equals(selectedStrategy)) {
            tasksToSchedule.sort(
                    Comparator.comparingLong(this::estimateWork)
            );
        }

        for (int i = 0; i < tasksToSchedule.size(); i++) {

            Task task = tasksToSchedule.get(i);
            int selectedWorker;

            if ("ROUND_ROBIN".equals(selectedStrategy)) {
                selectedWorker = i % workerCount;
            } else {
                selectedWorker = findLeastLoadedWorker(workerLoads);
            }

            assignments.get(selectedWorker).add(task);

            long estimatedWork = estimateWork(task);
            workerLoads[selectedWorker] += estimatedWork;

            String workerName = "Worker-" + (selectedWorker + 1);

            tasksPerWorker.put(
                    workerName,
                    tasksPerWorker.get(workerName) + 1
            );

            estimatedLoads.put(
                    workerName,
                    workerLoads[selectedWorker]
            );
        }

        long schedulingTimeMs =
                (System.nanoTime() - startTime) / 1_000_000;

        lastStats = new SchedulingStats(
                selectedStrategy,
                schedulingTimeMs,
                tasksPerWorker,
                estimatedLoads
        );

        return assignments;
    }

    private int findLeastLoadedWorker(long[] workerLoads) {

        int selectedWorker = 0;

        for (int i = 1; i < workerLoads.length; i++) {
            if (workerLoads[i] < workerLoads[selectedWorker]) {
                selectedWorker = i;
            }
        }

        return selectedWorker;
    }

    private long estimateWork(Task task) {

        switch (task.getTaskType().toUpperCase()) {
            case "SUM":
            case "COUNT":
                return 1_000_000L;

            case "MULTIPLICATION":
                return 10L;

            default:
                return 100_000L;
        }
    }

    public SchedulingStats getLastStats() {
        return lastStats;
    }
}