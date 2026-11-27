
package com.taskstorm.core;

import com.taskstorm.models.Task;

public class TaskExecutor {

    public void execute(Task task) {

        long startTime = System.currentTimeMillis();

        try {
            task.setStatus("RUNNING");

            System.out.println("\nExecuting Task: " + task.getTaskName());
            System.out.println("Task ID: " + task.getTaskId());

            String result = performTask(task);

            task.setResult(result);
            task.setStatus("COMPLETED");

        } catch (Exception e) {

            task.setStatus("FAILED");
            task.setResult(e.getMessage());

        } finally {

            long endTime = System.currentTimeMillis();

            task.setExecutionTime(endTime - startTime);

            System.out.println("Status: " + task.getStatus());
            System.out.println("Result: " + task.getResult());
            System.out.println("Execution Time: "
                    + task.getExecutionTime() + " ms");
        }
    }

    private String performTask(Task task) {

        switch (task.getTaskType().toUpperCase()) {

            case "SUM":
                long sum = 0;

                for (int i = 1; i <= 1000000; i++) {
                    sum += i;
                }

                return "Sum calculated: " + sum;

            case "MULTIPLICATION":
                long product = 1;

                for (int i = 1; i <= 10; i++) {
                    product *= i;
                }

                return "Multiplication result: " + product;

            case "COUNT":
                int count = 0;

                for (int i = 1; i <= 1000000; i++) {
                    count++;
                }

                return "Count completed: " + count;

            default:
                throw new IllegalArgumentException(
                        "Unsupported task type: " + task.getTaskType()
                );
        }
    }
}
