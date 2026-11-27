
package com.taskstorm;

import com.taskstorm.core.TaskManager;
import com.taskstorm.models.Task;
import com.taskstorm.api.TaskStormServer;

public class App {

    public static void main(String[] args) throws Exception {

        System.out.println("======================================");
        System.out.println("       TASKSTORM COMPUTING ENGINE");
        System.out.println("======================================");

        int availableCores = Runtime.getRuntime().availableProcessors();
        int workerCount = Math.min(4, availableCores);

        String strategy = "ROUND_ROBIN";

        if (args.length > 0) {
            strategy = args[0].toUpperCase();
        }

        if (!strategy.equals("ROUND_ROBIN")
                && !strategy.equals("LEAST_LOADED")) {

            System.out.println("Invalid scheduling strategy!");
            System.out.println("Use ROUND_ROBIN or LEAST_LOADED");
            return;
        }

        System.out.println("Available CPU Cores: " + availableCores);
        System.out.println("Worker Threads: " + workerCount);
        System.out.println("Scheduling Strategy: " + strategy);

        // Initialize Task Manager
        TaskManager manager = new TaskManager();

        // Start REST API Server
        TaskStormServer server = new TaskStormServer(manager);
        server.start();

        // Submit Tasks
        manager.submitTask("Calculate Large Sum", "SUM");
        manager.submitTask("Calculate Multiplication", "MULTIPLICATION");
        manager.submitTask("Counting Experiment", "COUNT");
        manager.submitTask("Second Sum Experiment", "SUM");
        manager.submitTask("Second Counting Experiment", "COUNT");

        // Execute Tasks in Parallel
        manager.executeAllParallel(workerCount, strategy);

        // Display Event History
        manager.displayEventHistory();

        // Display Final Task Summary
        System.out.println("\n========== FINAL TASK SUMMARY ==========");

        for (Task task : manager.getAllTasks()) {

            System.out.println("\nTask: " + task.getTaskName());
            System.out.println("ID: " + task.getTaskId());
            System.out.println("Status: " + task.getStatus());
            System.out.println("Result: " + task.getResult());
            System.out.println(
                    "Execution Time: " + task.getExecutionTime() + " ms");
        }

        System.out.println("\nTaskStorm execution completed!");
        System.out.println("REST API remains active at localhost:8080");
    }
}
