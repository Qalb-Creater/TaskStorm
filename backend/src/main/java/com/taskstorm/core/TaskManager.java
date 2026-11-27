
package com.taskstorm.core;

import com.taskstorm.models.Task;
import com.taskstorm.parallel.ParallelEngine;
import com.taskstorm.events.EventPublisher;
import com.taskstorm.events.TaskEvent;

import java.util.ArrayList;
import java.util.List;

public class TaskManager {

    private final List<Task> tasks = new ArrayList<>();

    private final EventPublisher eventPublisher = new EventPublisher();

    private final TaskExecutor executor =
            new TaskExecutor(eventPublisher);

    public synchronized Task submitTask(
            String taskName, String taskType) {

        Task task = new Task(taskName, taskType);
        tasks.add(task);

        System.out.println("\nNew Task Submitted!");
        System.out.println("Task ID: " + task.getTaskId());
        System.out.println("Task Name: " + task.getTaskName());
        System.out.println("Task Type: " + task.getTaskType());

        eventPublisher.publish(new TaskEvent(
                task.getTaskId(),
                task.getTaskName(),
                "TASK_SUBMITTED",
                "TaskManager",
                "New task submitted"
        ));

        return task;
    }

    public void executeTask(String taskId) {

        Task task = getTask(taskId);

        if (task != null) {
            executor.execute(task, "Main-Thread");
        } else {
            System.out.println("Task not found: " + taskId);
        }
    }

    public void executeAllParallel(int workerCount, String strategy) {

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

        ParallelEngine engine =
                new ParallelEngine(workerCount, eventPublisher);

        engine.executeParallel(pendingTasks, strategy);
    }

    public void displayEventHistory() {
        eventPublisher.displayEventHistory();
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
