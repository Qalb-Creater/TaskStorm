
package com.taskstorm.parallel;

import com.taskstorm.models.Task;
import com.taskstorm.core.TaskExecutor;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.ArrayList;

public class ParallelEngine {

    private final int workerCount;

    public ParallelEngine(int workerCount) {

        if (workerCount <= 0) {
            throw new IllegalArgumentException(
                    "Worker count must be greater than zero");
        }

        this.workerCount = workerCount;
    }

    public void executeParallel(List<Task> tasks) {

        ExecutorService executor =
                Executors.newFixedThreadPool(workerCount);

        List<Future<?>> futures = new ArrayList<>();

        long startTime = System.currentTimeMillis();

        System.out.println("\n==================================");
        System.out.println("     PARALLEL EXECUTION STARTED");
        System.out.println("==================================");
        System.out.println("Worker Threads: " + workerCount);

        try {

            for (Task task : tasks) {

                Future<?> future = executor.submit(() -> {

                    String threadName =
                            Thread.currentThread().getName();

                    System.out.println("\n[" + threadName
                            + "] Executing: " + task.getTaskName());

                    new TaskExecutor().execute(task);
                });

                futures.add(future);
            }

            for (Future<?> future : futures) {
                future.get();
            }

        } catch (Exception e) {

            System.out.println("Parallel execution error: "
                    + e.getMessage());

        } finally {

            executor.shutdown();

            long endTime = System.currentTimeMillis();

            System.out.println("\n==================================");
            System.out.println("     PARALLEL EXECUTION FINISHED");
            System.out.println("==================================");
            System.out.println("Total Execution Time: "
                    + (endTime - startTime) + " ms");
        }
    }
}
