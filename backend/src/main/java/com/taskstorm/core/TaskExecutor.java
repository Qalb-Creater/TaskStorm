package com.taskstorm.core;

import java.util.Arrays;
import java.util.Random;

import com.taskstorm.events.EventPublisher;
import com.taskstorm.events.TaskEvent;
import com.taskstorm.models.Task;

public class TaskExecutor {

    private final EventPublisher eventPublisher;

    public TaskExecutor(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void execute(Task task, String workerName) {

        long startTime = System.currentTimeMillis();

        try {
            task.setStatus("RUNNING");

            eventPublisher.publish(new TaskEvent(
                    task.getTaskId(),
                    task.getTaskName(),
                    "TASK_STARTED",
                    workerName,
                    "Task execution started"
            ));

            System.out.println("\nExecuting Task: " + task.getTaskName());

            String result = performTask(task);

            task.setResult(result);
            task.setStatus("COMPLETED");

            eventPublisher.publish(new TaskEvent(
                    task.getTaskId(),
                    task.getTaskName(),
                    "TASK_COMPLETED",
                    workerName,
                    "Task execution completed successfully"
            ));

        } catch (Exception e) {
            task.setStatus("FAILED");
            task.setResult(
                    e.getMessage() == null ? "Task execution failed" : e.getMessage()
            );

            eventPublisher.publish(new TaskEvent(
                    task.getTaskId(),
                    task.getTaskName(),
                    "TASK_FAILED",
                    workerName,
                    task.getResult()
            ));

        } finally {
            long endTime = System.currentTimeMillis();
            task.setExecutionTime(endTime - startTime);

            System.out.println("Status: " + task.getStatus());
            System.out.println("Result: " + task.getResult());
            System.out.println("Execution Time: " + task.getExecutionTime() + " ms");
        }
    }

    private String performTask(Task task) throws Exception {

        switch (task.getTaskType().toUpperCase()) {

            case "SUM": {
                long sum = 0;
                for (int i = 1; i <= 1000000; i++) {
                    sum += i;
                }
                return "Sum calculated: " + sum;
            }

            case "MULTIPLICATION": {
                long product = 1;
                for (int i = 1; i <= 10; i++) {
                    product *= i;
                }
                return "Multiplication result: " + product;
            }

            case "COUNT": {
                long count = 0;
                for (int i = 1; i <= 1000000; i++) {
                    count++;
                }
                return "Count completed: " + count;
            }

            case "MATRIX_MULTIPLICATION": {
                int size = 120;
                long[][] a = new long[size][size];
                long[][] b = new long[size][size];
                long[][] c = new long[size][size];

                for (int i = 0; i < size; i++) {
                    for (int j = 0; j < size; j++) {
                        a[i][j] = i + j + 1;
                        b[i][j] = i * 2L + j + 1;
                    }
                }

                for (int i = 0; i < size; i++) {
                    for (int k = 0; k < size; k++) {
                        for (int j = 0; j < size; j++) {
                            c[i][j] += a[i][k] * b[k][j];
                        }
                    }
                }

                return "120x120 matrix multiplication completed. Checksum: "
                        + c[119][119];
            }

            case "PRIME_COUNT": {
                int limit = 200000;
                boolean[] composite = new boolean[limit + 1];

                for (int i = 2; i * i <= limit; i++) {
                    if (!composite[i]) {
                        for (int j = i * i; j <= limit; j += i) {
                            composite[j] = true;
                        }
                    }
                }

                int primes = 0;
                for (int i = 2; i <= limit; i++) {
                    if (!composite[i]) {
                        primes++;
                    }
                }

                return "Prime numbers found up to " + limit + ": " + primes;
            }

            case "ARRAY_SORT": {
                int size = 500000;
                int[] values = new int[size];
                Random random = new Random(42);

                for (int i = 0; i < size; i++) {
                    values[i] = random.nextInt(1000000);
                }

                Arrays.sort(values);

                return "Sorted " + size + " integers. Minimum: "
                        + values[0] + ", Maximum: " + values[size - 1];
            }

            case "FIBONACCI": {
                int terms = 90;
                java.math.BigInteger first = java.math.BigInteger.ZERO;
                java.math.BigInteger second = java.math.BigInteger.ONE;

                for (int i = 2; i < terms; i++) {
                    java.math.BigInteger next = first.add(second);
                    first = second;
                    second = next;
                }

                return "Fibonacci calculated for " + terms
                        + " terms. Final value: " + second;
            }

 case "CUSTOM_JAVA": {
                return new CustomJavaExecutor().compileAndRun(task.getJavaCode());
            }
            default:
                throw new IllegalArgumentException(
                        "Unsupported task type: " + task.getTaskType()
                );
        }
    }
}
