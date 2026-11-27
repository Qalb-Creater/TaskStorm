
package com.taskstorm.api;

import com.taskstorm.models.Task;

public class TaskJson {

    public static String convert(Task task) {

        return "{"
                + "\"taskId\":\"" + escape(task.getTaskId()) + "\","
                + "\"taskName\":\"" + escape(task.getTaskName()) + "\","
                + "\"taskType\":\"" + escape(task.getTaskType()) + "\","
                + "\"status\":\"" + escape(task.getStatus()) + "\","
                + "\"result\":\"" + escape(task.getResult()) + "\","
                + "\"executionTime\":" + task.getExecutionTime()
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
