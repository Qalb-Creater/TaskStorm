package com.taskstorm.monitoring;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

public class WorkerInfo {

    private final String workerId;
    private final String threadName;

    private volatile String status;
    private volatile String currentTaskId;
    private volatile String currentTaskName;
    private volatile LocalDateTime lastUpdated;

    private final AtomicInteger tasksAssigned = new AtomicInteger(0);
    private final AtomicInteger tasksCompleted = new AtomicInteger(0);
    private final AtomicInteger tasksFailed = new AtomicInteger(0);

    public WorkerInfo(String workerId, String threadName) {
        this.workerId = workerId;
        this.threadName = threadName;
        this.status = "IDLE";
        this.currentTaskId = "";
        this.currentTaskName = "";
        this.lastUpdated = LocalDateTime.now();
    }

    public void markBusy(String taskId, String taskName) {
        this.status = "BUSY";
        this.currentTaskId = taskId;
        this.currentTaskName = taskName;
        this.lastUpdated = LocalDateTime.now();
    }

    public void markIdle() {
        this.status = "IDLE";
        this.currentTaskId = "";
        this.currentTaskName = "";
        this.lastUpdated = LocalDateTime.now();
    }

    public void incrementAssigned() {
        tasksAssigned.incrementAndGet();
        lastUpdated = LocalDateTime.now();
    }

    public void incrementCompleted() {
        tasksCompleted.incrementAndGet();
        lastUpdated = LocalDateTime.now();
    }

    public void incrementFailed() {
        tasksFailed.incrementAndGet();
        lastUpdated = LocalDateTime.now();
    }

    public String getWorkerId() {
        return workerId;
    }

    public String getThreadName() {
        return threadName;
    }

    public String getStatus() {
        return status;
    }

    public String getCurrentTaskId() {
        return currentTaskId;
    }

    public String getCurrentTaskName() {
        return currentTaskName;
    }

    public int getTasksAssigned() {
        return tasksAssigned.get();
    }

    public int getTasksCompleted() {
        return tasksCompleted.get();
    }

    public int getTasksFailed() {
        return tasksFailed.get();
    }

    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }
}