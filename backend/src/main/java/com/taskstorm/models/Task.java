
package com.taskstorm.models;

import java.time.LocalDateTime;
import java.util.UUID;

public class Task {

    private final String taskId;
    private final String taskName;
    private final String taskType;
    private String status;
    private String result;
    private long executionTime;
    private final LocalDateTime createdAt;

    // Source code for custom Java tasks
    private String javaCode;

    // Existing constructor preserved
    public Task(String taskName, String taskType) {
        this(taskName, taskType, null);
    }

    // Constructor for custom Java tasks
    public Task(String taskName, String taskType, String javaCode) {
        this.taskId = UUID.randomUUID().toString();
        this.taskName = taskName;
        this.taskType = taskType;
        this.javaCode = javaCode;
        this.status = "PENDING";
        this.result = "";
        this.executionTime = 0;
        this.createdAt = LocalDateTime.now();
    }

    public String getTaskId() {
        return taskId;
    }

    public String getTaskName() {
        return taskName;
    }

    public String getTaskType() {
        return taskType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public long getExecutionTime() {
        return executionTime;
    }

    public void setExecutionTime(long executionTime) {
        this.executionTime = executionTime;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getJavaCode() {
        return javaCode;
    }

    public void setJavaCode(String javaCode) {
        this.javaCode = javaCode;
    }
}
