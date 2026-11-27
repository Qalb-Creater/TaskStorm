
package com.taskstorm;

import com.taskstorm.core.TaskManager;
import com.taskstorm.models.Task;

public class App {

    public static void main(String[] args) {

        System.out.println("======================================");
        System.out.println("       TASKSTORM COMPUTING ENGINE");
        System.out.println("======================================");

        int availableCores =
                Runtime.getRuntime().availableProcessors();

        int workerCount = Math.min(4, availableCores);

        System.out.println("Available CPU Cores: " + availableCores);
        System.out.println("Worker Threads: " + workerCount);

        TaskManager manager = new TaskManager();

        // Submit tasks
        manager.submitTask("Calculate Large Sum", "SUM");
        manager.submitTask("Calculate Multiplication", "MULTIPLICATION");
        manager.submitTask("Counting Experiment", "COUNT");
        manager.submitTask("Second Sum Experiment", "SUM");
        manager.submitTask("Second Counting Experiment", "COUNT");

        // Display scheduling assignments
        manager.showRoundRobinAssignments(workerCount);

        manager.showLeastLoadedAssignments(workerCount);

        // Execute all pending tasks in parallel
        manager.executeAllParallel(workerCount);

        // Display results
        System.out.println("\n========== FINAL TASK SUMMARY ==========");

        for (Task task : manager.getAllTasks()) {

            System.out.println("\nTask: " + task.getTaskName());
            System.out.println("ID: " + task.getTaskId());
            System.out.println("Status: " + task.getStatus());
            System.out.println("Result: " + task.getResult());
            System.out.println("Execution Time: "
                    + task.getExecutionTime() + " ms");
        }

        System.out.println("\nTaskStorm execution completed!");
    }
}
