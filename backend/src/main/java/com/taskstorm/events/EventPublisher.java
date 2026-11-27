
package com.taskstorm.events;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class EventPublisher {

    private final List<TaskEvent> events =
            new CopyOnWriteArrayList<>();

    public void publish(TaskEvent event) {

        events.add(event);

        System.out.println(
                "\n[EVENT] " + event.getEventType()
                + " | Task: " + event.getTaskName()
                + " | Worker: " + event.getWorkerName()
                + " | Time: " + event.getTimestamp()
        );
    }

    public List<TaskEvent> getAllEvents() {
        return List.copyOf(events);
    }

    public void displayEventHistory() {

        System.out.println("\n======================================");
        System.out.println("       TASKSTORM EVENT HISTORY");
        System.out.println("======================================");

        for (TaskEvent event : events) {

            System.out.println(
                    event.getTimestamp()
                    + " | " + event.getEventType()
                    + " | " + event.getTaskName()
                    + " | " + event.getWorkerName()
            );
        }

        System.out.println("\nTotal Events: " + events.size());
    }
}
