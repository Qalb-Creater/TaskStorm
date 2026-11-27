
package com.taskstorm.events;

import java.time.LocalDateTime;

public class TaskEvent {

    private final String eventId;
    private final String taskId;
    private final String taskName;
    private final String eventType;
    private final String workerName;
    private final String message;
    private final LocalDateTime timestamp;

    public TaskEvent(
            String taskId,
            String taskName,
            String eventType,
            String workerName,
            String message) {

        this.eventId = java.util.UUID.randomUUID().toString();
        this.taskId = taskId;
        this.taskName = taskName;
        this.eventType = eventType;
        this.workerName = workerName;
        this.message = message;
        this.timestamp = LocalDateTime.now();
    }

    public String getEventId() {
        return eventId;
    }

    public String getTaskId() {
        return taskId;
    }

    public String getTaskName() {
        return taskName;
    }

    public String getEventType() {
        return eventType;
    }

    public String getWorkerName() {
        return workerName;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
