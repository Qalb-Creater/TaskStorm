
package com.taskstorm.parallel;

import com.taskstorm.models.Task;
import com.taskstorm.scheduler.TaskScheduler;
import com.taskstorm.core.TaskExecutor;

import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ParallelEngine {

    private final int workerCount;

    private final TaskScheduler scheduler = new TaskScheduler();

    public ParallelEngine(int workerCount) {

        if (workerCount <= 0) {
            throw new IllegalArgumentException(
                    "Worker count must be greater than zero");
        }

        this.workerCount = workerCount;
    }

    public void executeParallel(List<Task> tasks, String strategy) {

        List<List<Task>> assignments =
                scheduler.scheduleTasks(tasks, workerCount, strategy);

        ExecutorService[] workers =
                new ExecutorService[workerCount];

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

                workers[i] = Executors.newSingleThreadExecutor(
                        runnable -> new Thread(
                                runnable,
                                "Worker-" + workerId
                        )
                );

                for (Task task : assignments.get(i)) {

                    Future<?> future = workers[i].submit(() -> {

                        System.out.println("\n[Worker "
                                + workerId + "] Starting: "
                                + task.getTaskName());

                        new TaskExecutor().execute(task);

                        System.out.println("[Worker "
                                + workerId + "] Finished: "
                                + task.getTaskName());
                    });

                    futures.add(future);
                }
            }

            for (Future<?> future : futures) {
                future.get();
            }

        } catch (Exception e) {

            System.out.println("Execution error: "
                    + e.getMessage());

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
            System.out.println("Total Execution Time: "
                    + totalTime + " ms");
        }
    }
}
