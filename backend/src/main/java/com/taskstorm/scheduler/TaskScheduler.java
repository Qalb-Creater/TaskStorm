
package com.taskstorm.scheduler;

import com.taskstorm.models.Task;

import java.util.ArrayList;
import java.util.List;

public class TaskScheduler {

    public List<List<Task>> scheduleTasks(
            List<Task> tasks,
            int workerCount,
            String strategy) {

        if (workerCount <= 0) {
            throw new IllegalArgumentException(
                    "Worker count must be greater than zero");
        }

        List<List<Task>> assignments = new ArrayList<>();

        long[] workerLoads = new long[workerCount];

        for (int i = 0; i < workerCount; i++) {
            assignments.add(new ArrayList<>());
        }

        for (int i = 0; i < tasks.size(); i++) {

            Task task = tasks.get(i);

            int selectedWorker;

            if ("ROUND_ROBIN".equalsIgnoreCase(strategy)) {

                selectedWorker = i % workerCount;

            } else if ("LEAST_LOADED".equalsIgnoreCase(strategy)) {

                selectedWorker = findLeastLoadedWorker(workerLoads);

            } else {

                throw new IllegalArgumentException(
                        "Unknown scheduling strategy: " + strategy);
            }

            assignments.get(selectedWorker).add(task);

            workerLoads[selectedWorker] += estimateWork(task);

            System.out.println(
                    task.getTaskName()
                    + " -> Worker " + (selectedWorker + 1)
                    + " | Estimated Load: "
                    + workerLoads[selectedWorker]);
        }

        return assignments;
    }

    private int findLeastLoadedWorker(long[] workerLoads) {

        int selectedWorker = 0;

        for (int i = 1; i < workerLoads.length; i++) {

            if (workerLoads[i] < workerLoads[selectedWorker]) {
                selectedWorker = i;
            }
        }

        return selectedWorker;
    }

    private long estimateWork(Task task) {

        switch (task.getTaskType().toUpperCase()) {

            case "SUM":
            case "COUNT":
                return 1_000_000L;

            case "MULTIPLICATION":
                return 10L;

            default:
                return 100_000L;
        }
    }
}
