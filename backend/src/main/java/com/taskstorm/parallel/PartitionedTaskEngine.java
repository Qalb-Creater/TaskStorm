
package com.taskstorm.parallel;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.taskstorm.events.EventPublisher;
import com.taskstorm.events.TaskEvent;

public class PartitionedTaskEngine {

    private final EventPublisher eventPublisher;

    public PartitionedTaskEngine(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public long executeSum(
            String taskId,
            String taskName,
            long start,
            long end,
            int workerCount
    ) throws Exception {

        if (start < 1 || end < start || workerCount < 1) {
            throw new IllegalArgumentException("Invalid partition parameters");
        }

        int chunks = workerCount;
        long totalNumbers = end - start + 1;
        long chunkSize = (totalNumbers + chunks - 1) / chunks;

        ExecutorService pool = Executors.newFixedThreadPool(chunks);
        List<Future<Long>> results = new ArrayList<>();

        try {
            for (int i = 0; i < chunks; i++) {
                final int chunkNumber = i + 1;
                final long chunkStart = start + (i * chunkSize);
                final long chunkEnd = Math.min(end, chunkStart + chunkSize - 1);

                if (chunkStart > end) {
                    break;
                }

                String worker = "Chunk-Worker-" + chunkNumber;

                eventPublisher.publish(new TaskEvent(
                        taskId,
                        taskName,
                        "CHUNK_ASSIGNED",
                        worker,
                        "Chunk " + chunkNumber + " assigned: "
                                + chunkStart + " to " + chunkEnd
                ));

                Callable<Long> job = () -> {
                    eventPublisher.publish(new TaskEvent(
                            taskId,
                            taskName,
                            "CHUNK_STARTED",
                            worker,
                            "Processing chunk " + chunkNumber
                    ));

                    long partialSum = 0;
                    for (long n = chunkStart; n <= chunkEnd; n++) {
                        partialSum += n;
                    }

                    eventPublisher.publish(new TaskEvent(
                            taskId,
                            taskName,
                            "CHUNK_COMPLETED",
                            worker,
                            "Chunk " + chunkNumber
                                    + " completed. Partial sum: " + partialSum
                    ));

                    return partialSum;
                };

                results.add(pool.submit(job));
            }

            long finalSum = 0;

            for (Future<Long> result : results) {
                finalSum += result.get();
            }

            eventPublisher.publish(new TaskEvent(
                    taskId,
                    taskName,
                    "PARTITION_AGGREGATED",
                    "SYSTEM",
                    "All " + results.size()
                            + " chunks aggregated. Final sum: " + finalSum
            ));

            return finalSum;

        } finally {
            pool.shutdownNow();
        }
    }
}
