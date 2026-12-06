
package com.taskstorm.core;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

public class TaskPriorityService {

    private static class QueuedTask implements Comparable<QueuedTask> {
        private final Map<String, Object> task;
        private final int priority;
        private final long sequence;

        QueuedTask(Map<String, Object> task, int priority, long sequence) {
            this.task = task;
            this.priority = priority;
            this.sequence = sequence;
        }

        @Override
        public int compareTo(QueuedTask other) {
            int result = Integer.compare(other.priority, this.priority);

            if (result == 0) {
                return Long.compare(this.sequence, other.sequence);
            }

            return result;
        }
    }

    private final PriorityBlockingQueue<QueuedTask> queue =
            new PriorityBlockingQueue<>();

    private final AtomicLong sequence = new AtomicLong();

    public void submit(Map<String, Object> task, String priority) {
        if (task == null || priority == null) {
            throw new IllegalArgumentException("Task and priority are required");
        }

        int value;

        switch (priority.trim().toUpperCase()) {
            case "HIGH":
                value = 3;
                break;
            case "MEDIUM":
                value = 2;
                break;
            case "LOW":
                value = 1;
                break;
            default:
                throw new IllegalArgumentException("Priority must be HIGH, MEDIUM, or LOW");
        }

        Map<String, Object> copy = new HashMap<>(task);
        copy.put("priority", priority.toUpperCase());

        queue.add(new QueuedTask(copy, value, sequence.getAndIncrement()));
    }

    public Map<String, Object> getNextTask() {
        QueuedTask next = queue.poll();
        return next == null ? null : new HashMap<>(next.task);
    }

    public int getQueueSize() {
        return queue.size();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }

    public void clearQueue() {
        queue.clear();
    }
}
