
package com.taskstorm.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.taskstorm.events.EventPublisher;
import com.taskstorm.events.TaskEvent;
import com.taskstorm.models.Task;
import com.taskstorm.monitoring.SystemMonitor;
import com.taskstorm.monitoring.WorkerInfo;
import com.taskstorm.monitoring.WorkerRegistry;
import com.taskstorm.parallel.ParallelEngine;
import com.taskstorm.parallel.PartitionedTaskEngine;

public class TaskManager {

    private final List<Task> tasks = new ArrayList<>();

    private final EventPublisher eventPublisher = new EventPublisher();
    private final WorkerRegistry workerRegistry = new WorkerRegistry();
    private final SystemMonitor systemMonitor = new SystemMonitor();
    private final BenchmarkService benchmarkService = new BenchmarkService();

    // New services
    private final ExperimentService experimentService = new ExperimentService();
    private final CudaExperimentService cudaExperimentService = new CudaExperimentService();
    private final ExecutionAnalyticsService analyticsService = new ExecutionAnalyticsService();
    private final ReportExportService reportService = new ReportExportService();
    private final TaskPriorityService priorityService = new TaskPriorityService();

    private final Set<String> recordedTaskIds = ConcurrentHashMap.newKeySet();

    private final ExecutorService executionService =
            Executors.newSingleThreadExecutor();

    private volatile ParallelEngine lastParallelEngine;

    private volatile long executionStartedAt;
    private volatile long executionFinishedAt;
    private volatile long executionWallTimeMs;

    public synchronized Task submitTask(String taskName, String taskType) {

        if (taskName == null || taskName.isBlank()) {
            throw new IllegalArgumentException("Task name cannot be empty");
        }

        if (taskType == null || taskType.isBlank()) {
            throw new IllegalArgumentException("Task type cannot be empty");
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

    public synchronized List<Task> getAllTasks() {
        return new ArrayList<>(tasks);
    }

    public synchronized Task getTaskById(String taskId) {
        for (Task task : tasks) {
            if (task.getTaskId().equals(taskId)) return task;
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

    public void executeAllParallel(int workerCount, String strategy) {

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
            executionWallTimeMs = executionFinishedAt - executionStartedAt;

            for (Task task : getAllTasks()) {
                recordTaskAnalytics(task);
            }
        }
    }

    public void startParallelExecution(int workerCount, String strategy) {
        executionService.submit(() ->
                executeAllParallel(workerCount, strategy)
        );
    }

    private void recordTaskAnalytics(Task task) {
        if (task == null) return;

        if (!"COMPLETED".equals(task.getStatus())
                && !"FAILED".equals(task.getStatus())) {
            return;
        }

        if (recordedTaskIds.add(task.getTaskId())) {
            analyticsService.recordExecution(
                    task.getTaskId(),
                    task.getTaskName(),
                    task.getTaskType(),
                    task.getExecutionTime(),
                    task.getStatus()
            );
        }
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
                case "COMPLETED": completed++; break;
                case "FAILED": failed++; break;
                case "RUNNING": running++; break;
                default: pending++; break;
            }

            totalTaskExecutionTime += task.getExecutionTime();
        }

        double averageExecutionTime =
                total > 0 ? (double) totalTaskExecutionTime / total : 0;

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
        metrics.put("totalTaskExecutionTimeMs", totalTaskExecutionTime);
        metrics.put("averageTaskExecutionTimeMs", round(averageExecutionTime));
        metrics.put("executionWallTimeMs", executionWallTimeMs);
        metrics.put("throughputTasksPerSecond", round(throughput));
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

    public Map<String, Object> executePartitionedSum(
            String taskId,
            long start,
            long end,
            int workerCount
    ) throws Exception {

        Task task = getTaskById(taskId);

        if (task == null) {
            throw new IllegalArgumentException("Task not found");
        }

        if (!"SUM".equalsIgnoreCase(task.getTaskType())) {
            throw new IllegalArgumentException(
                    "Partitioned execution currently supports SUM tasks only"
            );
        }

        if (!"PENDING".equals(task.getStatus())) {
            throw new IllegalStateException(
                    "Task must be PENDING before partitioned execution"
            );
        }

        if (start < 1 || end < start || end - start > 10_000_000) {
            throw new IllegalArgumentException(
                    "Invalid range. Maximum range is 10 million numbers."
            );
        }

        if (workerCount < 1 || workerCount > 32) {
            throw new IllegalArgumentException(
                    "Worker count must be between 1 and 32"
            );
        }

        long started = System.currentTimeMillis();
        task.setStatus("RUNNING");

        eventPublisher.publish(new TaskEvent(
                task.getTaskId(),
                task.getTaskName(),
                "TASK_STARTED",
                "PARTITIONED-ENGINE",
                "Partitioned SUM execution started"
        ));

        try {
            PartitionedTaskEngine engine =
                    new PartitionedTaskEngine(eventPublisher);

            long result = engine.executeSum(
                    task.getTaskId(),
                    task.getTaskName(),
                    start,
                    end,
                    workerCount
            );

            task.setResult("Sum calculated: " + result);
            task.setStatus("COMPLETED");

            eventPublisher.publish(new TaskEvent(
                    task.getTaskId(),
                    task.getTaskName(),
                    "TASK_COMPLETED",
                    "PARTITIONED-ENGINE",
                    "All chunks completed and final result aggregated"
            ));

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("taskId", task.getTaskId());
            response.put("taskName", task.getTaskName());
            response.put("status", task.getStatus());
            response.put("start", start);
            response.put("end", end);
            response.put("workerCount", workerCount);
            response.put("result", result);
            response.put("executionTimeMs",
                    System.currentTimeMillis() - started);

            return response;

        } catch (Exception e) {
            task.setStatus("FAILED");
            task.setResult(
                    e.getMessage() == null
                            ? "Partitioned execution failed"
                            : e.getMessage()
            );

            eventPublisher.publish(new TaskEvent(
                    task.getTaskId(),
                    task.getTaskName(),
                    "TASK_FAILED",
                    "PARTITIONED-ENGINE",
                    task.getResult()
            ));

            throw e;

        } finally {
            task.setExecutionTime(System.currentTimeMillis() - started);
            recordTaskAnalytics(task);
        }
    }

    public Map<String, Object> runBenchmark(long size, int workerCount) {
        return benchmarkService.runBenchmark(size, workerCount);
    }

    // ==========================================
    // NEW: EXPERIMENT SERVICES
    // ==========================================

    public Map<String, Object> runConcurrencyExperiment(int size, int workers) {
        return experimentService.runConcurrency(size, workers);
    }

    public Map<String, Object> runCacheExperiment(int capacity, int operations) {
        return experimentService.runCache(capacity, operations);
    }

    public Map<String, Object> runLocalityExperiment(int size) {
        return experimentService.runMemoryLocality(size);
    }

    public Map<String, Object> getCudaResults() {
        return cudaExperimentService.getCudaResults();
    }

    // ==========================================
    // NEW: EXECUTION ANALYTICS
    // ==========================================

    public List<Map<String, Object>> getExecutionHistory() {
        return analyticsService.getHistory();
    }

    public Map<String, Object> getAnalyticsStatistics() {
        return analyticsService.getStatistics();
    }

    public String exportExecutionCSV() {
        return reportService.exportCSV(analyticsService.getHistory());
    }

    public String exportExecutionJSON() {
        return reportService.exportJSON(analyticsService.getHistory());
    }

    // ==========================================
    // NEW: PRIORITY QUEUE
    // ==========================================

    public void enqueuePriorityTask(
            Map<String, Object> task,
            String priority
    ) {
        priorityService.submit(task, priority);
    }

    public Map<String, Object> getNextPriorityTask() {
        return priorityService.getNextTask();
    }

    public int getPriorityQueueSize() {
        return priorityService.getQueueSize();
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
