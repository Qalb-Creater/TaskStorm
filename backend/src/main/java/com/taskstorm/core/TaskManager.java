
package com.taskstorm.core;

import com.taskstorm.events.EventPublisher;
import com.taskstorm.events.TaskEvent;
import com.taskstorm.models.Task;
import com.taskstorm.monitoring.SystemMonitor;
import com.taskstorm.monitoring.WorkerInfo;
import com.taskstorm.monitoring.WorkerRegistry;
import com.taskstorm.parallel.ParallelEngine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TaskManager {

    private final List<Task> tasks = new ArrayList<>();

    private final EventPublisher eventPublisher = new EventPublisher();

    private final WorkerRegistry workerRegistry = new WorkerRegistry();

    private final SystemMonitor systemMonitor = new SystemMonitor();

    private final ExecutorService executionService =
            Executors.newSingleThreadExecutor();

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

    public void executeAllParallel(int workerCount, String strategy) {

        ParallelEngine engine = new ParallelEngine(
                workerCount,
                eventPublisher,
                workerRegistry
        );

        engine.executeParallel(getAllTasks(), strategy);
    }

    public void startParallelExecution(int workerCount, String strategy) {

        executionService.submit(() ->
                executeAllParallel(workerCount, strategy)
        );
    }

    public void displayEventHistory() {
        eventPublisher.displayEventHistory();
    }

    public void shutdown() {
        executionService.shutdown();
    }
}
