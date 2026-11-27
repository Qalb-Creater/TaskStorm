
package com.taskstorm.core;

import com.taskstorm.models.Task;
import com.taskstorm.parallel.ParallelEngine;
import com.taskstorm.events.EventPublisher;
import com.taskstorm.events.TaskEvent;
import com.taskstorm.monitoring.WorkerInfo;
import com.taskstorm.monitoring.WorkerRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class TaskManager {

    private final List<Task> tasks = new ArrayList<>();

    private final EventPublisher eventPublisher = new EventPublisher();

    private final TaskExecutor executor =
            new TaskExecutor(eventPublisher);

    private final WorkerRegistry workerRegistry =
            new WorkerRegistry();

    private final AtomicBoolean executionInProgress =
            new AtomicBoolean(false);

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

        String normalizedType = taskType.toUpperCase();

        if (!normalizedType.equals("SUM")
                && !normalizedType.equals("COUNT")
                && !normalizedType.equals("MULTIPLICATION")) {

            throw new IllegalArgumentException(
                    "Unsupported task type: " + taskType
            );
        }

        Task task = new Task(taskName.trim(), normalizedType);
        tasks.add(task);

        System.out.println("\nNew Task Submitted!");
        System.out.println("Task ID: " + task.getTaskId());
        System.out.println("Task Name: " + task.getTaskName());
        System.out.println("Task Type: " + task.getTaskType());

        eventPublisher.publish(new TaskEvent(
                task.getTaskId(),
                task.getTaskName(),
                "TASK_SUBMITTED",
                "TaskManager",
                "New task submitted"
        ));

        return task;
    }

    public void executeTask(String taskId) {

        Task task = getTask(taskId);

        if (task != null) {
            executor.execute(task, "Main-Thread");
        } else {
            System.out.println("Task not found: " + taskId);
        }
    }

    public void executeAllParallel(
            int workerCount,
            String strategy
    ) {

        List<Task> pendingTasks = new ArrayList<>();

        synchronized (this) {
            for (Task task : tasks) {
                if ("PENDING".equals(task.getStatus())) {
                    pendingTasks.add(task);
                }
            }
        }

        if (pendingTasks.isEmpty()) {
            System.out.println("No pending tasks available.");
            return;
        }

        ParallelEngine engine = new ParallelEngine(
                workerCount,
                eventPublisher,
                workerRegistry
        );

        engine.executeParallel(pendingTasks, strategy);
    }

    public boolean startParallelExecution(
            int workerCount,
            String strategy
    ) {

        if (!executionInProgress.compareAndSet(false, true)) {
            return false;
        }

        Thread executionThread = new Thread(() -> {
            try {
                executeAllParallel(workerCount, strategy);
            } finally {
                executionInProgress.set(false);
            }
        }, "TaskStorm-Execution");

        executionThread.start();

        return true;
    }

    public boolean isExecutionInProgress() {
        return executionInProgress.get();
    }

    public void displayEventHistory() {
        eventPublisher.displayEventHistory();
    }

    public List<TaskEvent> getAllEvents() {
        return eventPublisher.getAllEvents();
    }

    public List<WorkerInfo> getAllWorkers() {
        return workerRegistry.getAllWorkers();
    }

    public synchronized List<Task> getAllTasks() {
        return new ArrayList<>(tasks);
    }

    public synchronized Task getTask(String taskId) {

        for (Task task : tasks) {
            if (task.getTaskId().equals(taskId)) {
                return task;
            }
        }

        return null;
    }
}
