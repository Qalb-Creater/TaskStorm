
package com.taskstorm.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.taskstorm.events.EventPublisher;
import com.taskstorm.events.TaskEvent;
import com.taskstorm.models.Task;
import com.taskstorm.monitoring.SystemMonitor;
import com.taskstorm.monitoring.WorkerInfo;
import com.taskstorm.monitoring.WorkerRegistry;
import com.taskstorm.parallel.ParallelEngine;

public class TaskManager {

    private final List<Task> tasks = new ArrayList<>();

    private final EventPublisher eventPublisher =
            new EventPublisher();

    private final WorkerRegistry workerRegistry =
            new WorkerRegistry();

    private final SystemMonitor systemMonitor =
            new SystemMonitor();

    private final BenchmarkService benchmarkService =
            new BenchmarkService();

    private final ExecutorService executionService =
            Executors.newSingleThreadExecutor();

    private volatile ParallelEngine lastParallelEngine;

    private volatile long executionStartedAt;
    private volatile long executionFinishedAt;
    private volatile long executionWallTimeMs;

    public synchronized Task submitTask(
            String taskName,
            String taskType
    ) {

        if (taskName == null || taskName.isBlank()) {
            throw new IllegalArgumentException(
                    "Task name cannot be empty"
            );
        }

        if (taskType == null || taskType.isBlank()) {
            throw new IllegalArgumentException(
                    "Task type cannot be empty"
            );
        }

        Task task = new Task(taskName, taskType);

        tasks.add(task);

        eventPublisher.publish(new TaskEvent(
                task.getTaskId(),
                task.getTaskName(),
                "TASK_SUBMITTED",
                "SYSTEM",
                "New task submitted"
        ));

        return task;
    }

    public Task submitCustomJavaTask(
            String taskName,
            String javaCode
    ) {

        if (taskName == null || taskName.isBlank()) {
            throw new IllegalArgumentException(
                    "Task name is required."
            );
        }

        if (javaCode == null || javaCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Java source code is required."
            );
        }

        Task task = submitTask(taskName, "CUSTOM_JAVA");
        task.setJavaCode(javaCode);

        return task;
    }

    public void executeCustomTaskAsync(
            Task task,
            int workerCount,
            String strategy
    ) {

        if (task == null) {
            throw new IllegalArgumentException(
                    "Task cannot be null."
            );
        }

        executionService.submit(() -> {

            try {
                ParallelEngine engine = new ParallelEngine(
                        workerCount,
                        eventPublisher,
                        workerRegistry
                );

                lastParallelEngine = engine;

                engine.executeParallel(
        List.of(task),
        strategy
);

            } catch (Exception e) {
                System.err.println(
                        "Custom task execution error: " + e.getMessage()
                );
            }
        });
    }

    public synchronized List<Task> getAllTasks() {
        return new ArrayList<>(tasks);
    }

    public synchronized Task getTaskById(String taskId) {

        for (Task task : tasks) {
            if (task.getTaskId().equals(taskId)) {
                return task;
            }
        }

        return null;
    }

    public List<TaskEvent> getAllEvents() {
        return eventPublisher.getAllEvents();
    }

    public List<WorkerInfo> getAllWorkers() {
        return workerRegistry.getAllWorkers();
    }

    public WorkerInfo getWorker(String workerId) {
        return workerRegistry.getWorker(workerId);
    }

    public Map<String, Object> getSystemMetrics() {
        return systemMonitor.getSystemMetrics();
    }

    public Map<String, Object> getProcessInfo() {
        return systemMonitor.getProcessInfo();
    }

    public void executeAllParallel(
            int workerCount,
            String strategy
    ) {

        executionStartedAt = System.currentTimeMillis();
        executionFinishedAt = 0;
        executionWallTimeMs = 0;

        try {

            ParallelEngine engine = new ParallelEngine(
                    workerCount,
                    eventPublisher,
                    workerRegistry
            );

            lastParallelEngine = engine;

            engine.executeParallel(getAllTasks(), strategy);

        } finally {

            executionFinishedAt = System.currentTimeMillis();

            executionWallTimeMs =
                    executionFinishedAt - executionStartedAt;
        }
    }

    public void startParallelExecution(
            int workerCount,
            String strategy
    ) {
        executionService.submit(() ->
                executeAllParallel(workerCount, strategy)
        );
    }

    public Map<String, Object> getExecutionMetrics() {

        List<Task> taskSnapshot = getAllTasks();

        int total = taskSnapshot.size();
        int completed = 0;
        int failed = 0;
        int running = 0;
        int pending = 0;

        long totalTaskExecutionTime = 0;

        for (Task task : taskSnapshot) {

            switch (task.getStatus()) {
                case "COMPLETED":
                    completed++;
                    break;

                case "FAILED":
                    failed++;
                    break;

                case "RUNNING":
                    running++;
                    break;

                default:
                    pending++;
                    break;
            }

            totalTaskExecutionTime += task.getExecutionTime();
        }

        double averageExecutionTime =
                total > 0
                        ? (double) totalTaskExecutionTime / total
                        : 0;

        double throughput =
                executionWallTimeMs > 0
                        ? completed / (executionWallTimeMs / 1000.0)
                        : 0;

        Map<String, Object> metrics = new LinkedHashMap<>();

        metrics.put("totalTasks", total);
        metrics.put("completedTasks", completed);
        metrics.put("failedTasks", failed);
        metrics.put("runningTasks", running);
        metrics.put("pendingTasks", pending);

        metrics.put("totalTaskExecutionTimeMs",
                totalTaskExecutionTime);

        metrics.put("averageTaskExecutionTimeMs",
                round(averageExecutionTime));

        metrics.put("executionWallTimeMs",
                executionWallTimeMs);

        metrics.put("throughputTasksPerSecond",
                round(throughput));

        metrics.put("executionInProgress",
                executionStartedAt > 0 && executionFinishedAt == 0);

        return metrics;
    }

    public Map<String, Object> getSchedulingStats() {

        ParallelEngine engine = lastParallelEngine;

        if (engine == null || engine.getSchedulingStats() == null) {
            return Map.of(
                    "message",
                    "No scheduling operation has been performed yet"
            );
        }

        return engine.getSchedulingStats().toMap();
    }

    public Map<String, Object> runBenchmark(
            long size,
            int workerCount
    ) {
        return benchmarkService.runBenchmark(size, workerCount);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public void displayEventHistory() {
        eventPublisher.displayEventHistory();
    }

    public void shutdown() {
        executionService.shutdown();
    }
}
