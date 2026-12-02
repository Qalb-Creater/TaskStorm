package com.taskstorm.parallel;

import com.taskstorm.core.TaskExecutor;
import com.taskstorm.events.EventPublisher;
import com.taskstorm.events.TaskEvent;
import com.taskstorm.models.Task;
import com.taskstorm.monitoring.WorkerRegistry;
import com.taskstorm.scheduler.SchedulingStats;
import com.taskstorm.scheduler.TaskScheduler;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class ParallelEngine {

    private final int workerCount;
    private final EventPublisher eventPublisher;
    private final WorkerRegistry workerRegistry;

    private final TaskScheduler scheduler = new TaskScheduler();

    public ParallelEngine(
            int workerCount,
            EventPublisher eventPublisher,
            WorkerRegistry workerRegistry
    ) {
        this.workerCount = workerCount;
        this.eventPublisher = eventPublisher;
        this.workerRegistry = workerRegistry;
    }

    public void executeParallel(
            List<Task> tasks,
            String strategy
    ) {
        if (tasks == null) {
            throw new IllegalArgumentException("Task list cannot be null");
        }

        List<List<Task>> assignments =
                scheduler.scheduleTasks(tasks, workerCount, strategy);

        List<ExecutorService> executors = new ArrayList<>();
        List<Future<?>> futures = new ArrayList<>();

        TaskExecutor taskExecutor = new TaskExecutor(eventPublisher);

        for (int i = 0; i < workerCount; i++) {

            String workerId = "Worker-" + (i + 1);

            ExecutorService executor =
                    Executors.newSingleThreadExecutor(runnable ->
                            new Thread(runnable, workerId)
                    );

            executors.add(executor);

            workerRegistry.registerWorker(
                    workerId,
                    workerId
            );

            List<Task> workerTasks = assignments.get(i);

            for (Task task : workerTasks) {

                workerRegistry.incrementAssigned(workerId);

                eventPublisher.publish(new TaskEvent(
                        task.getTaskId(),
                        task.getTaskName(),
                        "TASK_ASSIGNED",
                        workerId,
                        "Task assigned to " + workerId
                ));
            }

            Future<?> future = executor.submit(() -> {

                for (Task task : workerTasks) {

                    workerRegistry.markBusy(
                            workerId,
                            task.getTaskId(),
                            task.getTaskName()
                    );

                    try {

                        taskExecutor.execute(task, workerId);

                        if ("COMPLETED".equals(task.getStatus())) {
                            workerRegistry.incrementCompleted(workerId);
                        } else {
                            workerRegistry.incrementFailed(workerId);
                        }

                    } catch (Exception e) {

                        task.setStatus("FAILED");
                        task.setResult(
                                e.getMessage() == null
                                        ? "Task execution failed"
                                        : e.getMessage()
                        );

                        workerRegistry.incrementFailed(workerId);

                    } finally {
                        workerRegistry.markIdle(workerId);
                    }
                }
            });

            futures.add(future);
        }

        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (Exception e) {
                System.err.println(
                        "Worker execution error: " + e.getMessage()
                );
            }
        }

        for (ExecutorService executor : executors) {
            executor.shutdown();

            try {
                if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        System.out.println("\nParallel execution completed.");
    }

    public SchedulingStats getSchedulingStats() {
        return scheduler.getLastStats();
    }
}