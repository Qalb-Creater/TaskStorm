
package com.taskstorm.api;

import com.taskstorm.events.TaskEvent;

public class EventJson {

    public static String convert(TaskEvent event) {

        return "{"
                + "\"eventId\":\"" + escape(event.getEventId()) + "\","
                + "\"taskId\":\"" + escape(event.getTaskId()) + "\","
                + "\"taskName\":\"" + escape(event.getTaskName()) + "\","
                + "\"eventType\":\"" + escape(event.getEventType()) + "\","
                + "\"workerName\":\"" + escape(event.getWorkerName()) + "\","
                + "\"message\":\"" + escape(event.getMessage()) + "\","
                + "\"timestamp\":\"" + event.getTimestamp() + "\""
                + "}";
    }

    private static String escape(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
