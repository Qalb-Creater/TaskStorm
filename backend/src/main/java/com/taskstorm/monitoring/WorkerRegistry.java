package com.taskstorm.monitoring;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class WorkerRegistry {

    private final ConcurrentHashMap<String, WorkerInfo> workers =
            new ConcurrentHashMap<>();

    public WorkerInfo registerWorker(
            String workerId,
            String threadName
    ) {
        return workers.computeIfAbsent(
                workerId,
                id -> new WorkerInfo(id, threadName)
        );
    }

    public void markBusy(
            String workerId,
            String taskId,
            String taskName
    ) {
        WorkerInfo worker = workers.get(workerId);

        if (worker != null) {
            worker.markBusy(taskId, taskName);
        }
    }

    public void markIdle(String workerId) {
        WorkerInfo worker = workers.get(workerId);

        if (worker != null) {
            worker.markIdle();
        }
    }

    public void incrementAssigned(String workerId) {
        WorkerInfo worker = workers.get(workerId);

        if (worker != null) {
            worker.incrementAssigned();
        }
    }

    public void incrementCompleted(String workerId) {
        WorkerInfo worker = workers.get(workerId);

        if (worker != null) {
            worker.incrementCompleted();
        }
    }

    public void incrementFailed(String workerId) {
        WorkerInfo worker = workers.get(workerId);

        if (worker != null) {
            worker.incrementFailed();
        }
    }

    public List<WorkerInfo> getAllWorkers() {
        return new ArrayList<>(workers.values());
    }

    public WorkerInfo getWorker(String workerId) {
        return workers.get(workerId);
    }
}