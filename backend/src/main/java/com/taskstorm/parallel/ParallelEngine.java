
package com.taskstorm.parallel;

import com.taskstorm.models.Task;
import com.taskstorm.scheduler.TaskScheduler;
import com.taskstorm.core.TaskExecutor;
import com.taskstorm.events.EventPublisher;
import com.taskstorm.events.TaskEvent;
import com.taskstorm.monitoring.WorkerRegistry;

import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ParallelEngine {

    private final int workerCount;
    private final TaskScheduler scheduler = new TaskScheduler();
    private final EventPublisher eventPublisher;
    private final WorkerRegistry workerRegistry;

    public ParallelEngine(
            int workerCount,
            EventPublisher eventPublisher,
            WorkerRegistry workerRegistry
    ) {
        if (workerCount <= 0) {
            throw new IllegalArgumentException(
                    "Worker count must be greater than zero"
            );
        }

        this.workerCount = workerCount;
        this.eventPublisher = eventPublisher;
        this.workerRegistry = workerRegistry;
    }

    public void executeParallel(List<Task> tasks, String strategy) {

        List<List<Task>> assignments =
                scheduler.scheduleTasks(tasks, workerCount, strategy);

        ExecutorService[] workers = new ExecutorService[workerCount];

        List<Future<?>> futures = new ArrayList<>();

        long startTime = System.currentTimeMillis();

        System.out.println("\n==================================");
        System.out.println("     TASKSTORM SCHEDULER");
        System.out.println("==================================");
        System.out.println("Strategy: " + strategy);
        System.out.println("Workers: " + workerCount);

        try {

            for (int i = 0; i < workerCount; i++) {

                final int workerId = i + 1;
                final String workerName = "Worker-" + workerId;
                final String registryId = "worker-" + workerId;

                workerRegistry.registerWorker(
                        registryId,
                        workerName
                );

                workers[i] = Executors.newSingleThreadExecutor(
                        runnable -> new Thread(runnable, workerName)
                );

                for (Task task : assignments.get(i)) {

                    workerRegistry.incrementAssigned(registryId);

                    eventPublisher.publish(new TaskEvent(
                            task.getTaskId(),
                            task.getTaskName(),
                            "TASK_ASSIGNED",
                            workerName,
                            "Task assigned to " + workerName
                    ));

                    Future<?> future = workers[i].submit(() -> {

                        workerRegistry.markBusy(
                                registryId,
                                task.getTaskId(),
                                task.getTaskName()
                        );

                        try {

                            System.out.println(
                                    "\n[" + workerName + "] Starting: "
                                            + task.getTaskName()
                            );

                            new TaskExecutor(eventPublisher)
                                    .execute(task, workerName);

                            if ("COMPLETED".equals(task.getStatus())) {
                                workerRegistry.incrementCompleted(registryId);
                            } else {
                                workerRegistry.incrementFailed(registryId);
                            }

                            System.out.println(
                                    "[" + workerName + "] Finished: "
                                            + task.getTaskName()
                            );

                        } finally {
                            workerRegistry.markIdle(registryId);
                        }
                    });

                    futures.add(future);
                }
            }

            for (Future<?> future : futures) {
                future.get();
            }

        } catch (Exception e) {

            System.out.println(
                    "Execution error: " + e.getMessage()
            );

        } finally {

            for (ExecutorService worker : workers) {
                if (worker != null) {
                    worker.shutdown();
                }
            }

            long totalTime =
                    System.currentTimeMillis() - startTime;

            System.out.println("\n==================================");
            System.out.println("     EXECUTION COMPLETED");
            System.out.println("==================================");
            System.out.println(
                    "Total Execution Time: " + totalTime + " ms"
            );
        }
    }
}
