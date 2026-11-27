
package com.taskstorm.core;

import com.taskstorm.models.Task;
import com.taskstorm.scheduler.TaskScheduler;
import com.taskstorm.parallel.ParallelEngine;

import java.util.ArrayList;
import java.util.List;

public class TaskManager {

    private final List<Task> tasks = new ArrayList<>();

    private final TaskExecutor executor = new TaskExecutor();

    private final TaskScheduler scheduler = new TaskScheduler();

    // Submit a new task
    public synchronized Task submitTask(String taskName, String taskType) {

        Task task = new Task(taskName, taskType);

        tasks.add(task);

        System.out.println("\nNew Task Submitted!");
        System.out.println("Task ID: " + task.getTaskId());
        System.out.println("Task Name: " + task.getTaskName());
        System.out.println("Task Type: " + task.getTaskType());

        return task;
    }

    // Sequential execution
    public void executeTask(String taskId) {

        Task task = getTask(taskId);

        if (task != null) {
            executor.execute(task);
        } else {
            System.out.println("Task not found: " + taskId);
        }
    }

    // Parallel execution
    public void executeAllParallel(int workerCount) {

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

        ParallelEngine engine = new ParallelEngine(workerCount);

        engine.executeParallel(pendingTasks);
    }

    // Round Robin assignment preview
    public void showRoundRobinAssignments(int workerCount) {

        System.out.println("\nROUND ROBIN ASSIGNMENTS");

        for (Task task : getAllTasks()) {

            if ("PENDING".equals(task.getStatus())) {

                int worker = scheduler.roundRobin(tasks, workerCount);

                System.out.println(task.getTaskName()
                        + " -> Worker " + (worker + 1));
            }
        }
    }

    // Least Loaded assignment preview
    public void showLeastLoadedAssignments(int workerCount) {

        System.out.println("\nLEAST LOADED ASSIGNMENTS");

        int[] workerLoads = new int[workerCount];

        for (Task task : getAllTasks()) {

            if ("PENDING".equals(task.getStatus())) {

                int worker = scheduler.leastLoaded(workerLoads);

                workerLoads[worker]++;

                System.out.println(task.getTaskName()
                        + " -> Worker " + (worker + 1));
            }
        }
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
