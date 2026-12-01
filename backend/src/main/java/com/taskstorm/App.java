
package com.taskstorm;

import com.taskstorm.api.TaskStormServer;
import com.taskstorm.core.TaskManager;
import com.taskstorm.models.Task;

public class App {

    public static void main(String[] args) throws Exception {

        System.out.println("======================================");
        System.out.println("       TASKSTORM COMPUTING ENGINE");
        System.out.println("======================================");

        // Detect available CPU processors
        int availableCores =
                Runtime.getRuntime().availableProcessors();

        int workerCount = Math.min(4, availableCores);

        // Default configuration
        String strategy = "ROUND_ROBIN";
        boolean demoMode = false;

        // Read command-line arguments
        for (String arg : args) {

            if ("--demo".equalsIgnoreCase(arg)) {

                demoMode = true;

            } else if ("ROUND_ROBIN".equalsIgnoreCase(arg)
                    || "LEAST_LOADED".equalsIgnoreCase(arg)
                    || "SJF".equalsIgnoreCase(arg)) {

                strategy = arg.toUpperCase();

            } else {

                System.out.println("Invalid argument: " + arg);
                System.out.println(
                        "Supported strategies: ROUND_ROBIN, LEAST_LOADED, SJF"
                );
                System.out.println("Optional argument: --demo");
                return;
            }
        }

        // Display configuration
        System.out.println("Available CPU Cores: " + availableCores);
        System.out.println("Worker Threads: " + workerCount);
        System.out.println("Scheduling Strategy: " + strategy);
        System.out.println("Demo Mode: " + demoMode);

        // Initialize TaskManager
        TaskManager manager = new TaskManager();

        // Start REST API server with selected configuration
        TaskStormServer server = new TaskStormServer(
                manager,
                workerCount,
                strategy
        );

        try {

            server.start();

            // Run sample tasks only when demo mode is enabled
            if (demoMode) {

                System.out.println(
                        "\nLoading demonstration tasks..."
                );

                manager.submitTask(
                        "Calculate Large Sum",
                        "SUM"
                );

                manager.submitTask(
                        "Calculate Multiplication",
                        "MULTIPLICATION"
                );

                manager.submitTask(
                        "Counting Experiment",
                        "COUNT"
                );

                manager.submitTask(
                        "Second Sum Experiment",
                        "SUM"
                );

                manager.submitTask(
                        "Second Counting Experiment",
                        "COUNT"
                );

                // Execute demonstration tasks
                manager.executeAllParallel(
                        workerCount,
                        strategy
                );

                manager.displayEventHistory();

                // Display final results
                System.out.println(
                        "\n========== FINAL TASK SUMMARY =========="
                );

                for (Task task : manager.getAllTasks()) {

                    System.out.println(
                            "\nTask: " + task.getTaskName()
                    );

                    System.out.println(
                            "ID: " + task.getTaskId()
                    );

                    System.out.println(
                            "Status: " + task.getStatus()
                    );

                    System.out.println(
                            "Result: " + task.getResult()
                    );

                    System.out.println(
                            "Execution Time: "
                                    + task.getExecutionTime()
                                    + " ms"
                    );
                }
            }

            System.out.println("\n======================================");
            System.out.println("         TASKSTORM IS READY");
            System.out.println("======================================");

            System.out.println(
                    "API: http://localhost:8080"
            );

            System.out.println(
                    "Health: http://localhost:8080/api/health"
            );

            System.out.println(
                    "Waiting for requests..."
            );

        } catch (Exception e) {

            manager.shutdown();
            throw e;

        }

        // Graceful shutdown
        Runtime.getRuntime().addShutdownHook(
                new Thread(() -> {
                    System.out.println(
                            "\nShutting down TaskStorm..."
                    );

                    server.stop();
                    manager.shutdown();

                    System.out.println(
                            "TaskStorm stopped successfully."
                    );
                })
        );
    }
}
