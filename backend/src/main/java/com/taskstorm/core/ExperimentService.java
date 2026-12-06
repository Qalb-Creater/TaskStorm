
package com.taskstorm.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ExperimentService {

    public Map<String, Object> runConcurrency(int size, int workers) {
        size = Math.max(10000, Math.min(size, 2000000));
        workers = Math.max(1, Math.min(workers, 16));

        final int workload = size;

        long sequentialStart = System.nanoTime();
        long sequentialResult = 0;

        for (int i = 1; i <= workload; i++) {
            sequentialResult += (long) i * (i % 100);
        }

        long sequentialTime =
                (System.nanoTime() - sequentialStart) / 1_000_000;

        ExecutorService pool = Executors.newFixedThreadPool(workers);
        long parallelStart = System.nanoTime();

        List<Future<Long>> futures = new ArrayList<>();

        for (int w = 0; w < workers; w++) {
            final int start = (workload * w / workers) + 1;
            final int end = workload * (w + 1) / workers;

            futures.add(pool.submit(() -> {
                long sum = 0;
                for (int i = start; i <= end; i++) {
                    sum += (long) i * (i % 100);
                }
                return sum;
            }));
        }

        long parallelResult = 0;

        try {
            for (Future<Long> future : futures) {
                parallelResult += future.get();
            }
        } catch (Exception e) {
            pool.shutdownNow();
            throw new RuntimeException("Concurrency experiment failed", e);
        }

        long parallelTime =
                (System.nanoTime() - parallelStart) / 1_000_000;

        pool.shutdown();

        return Map.of(
                "experiment", "Sequential vs Parallel Execution",
                "workload", workload,
                "workers", workers,
                "sequentialTimeMs", sequentialTime,
                "parallelTimeMs", parallelTime,
                "sequentialResult", sequentialResult,
                "parallelResult", parallelResult,
                "resultsMatch", sequentialResult == parallelResult
        );
    }

    public Map<String, Object> runCache(int capacity, int operations) {
        capacity = Math.max(1, Math.min(capacity, 1000));
        operations = Math.max(100, Math.min(operations, 100000));

        Random random = new Random(42);
        List<Integer> requests = new ArrayList<>();

        for (int i = 0; i < operations; i++) {
            requests.add(random.nextInt(Math.max(2, capacity * 3)));
        }

        int fifoHits = simulateFIFO(requests, capacity);
        int lruHits = simulateLRU(requests, capacity);

        return Map.of(
                "experiment", "FIFO vs LRU Cache",
                "capacity", capacity,
                "operations", operations,
                "FIFO", Map.of(
                        "hits", fifoHits,
                        "misses", operations - fifoHits,
                        "hitRate", fifoHits * 100.0 / operations
                ),
                "LRU", Map.of(
                        "hits", lruHits,
                        "misses", operations - lruHits,
                        "hitRate", lruHits * 100.0 / operations
                )
        );
    }

    private int simulateFIFO(List<Integer> requests, int capacity) {
        Set<Integer> cache = new HashSet<>();
        Queue<Integer> queue = new LinkedList<>();
        int hits = 0;

        for (int item : requests) {
            if (cache.contains(item)) {
                hits++;
            } else {
                if (cache.size() == capacity) {
                    cache.remove(queue.poll());
                }
                cache.add(item);
                queue.add(item);
            }
        }
        return hits;
    }

    private int simulateLRU(List<Integer> requests, int capacity) {
        LinkedHashMap<Integer, Boolean> cache =
                new LinkedHashMap<>(capacity, 0.75f, true);
        int hits = 0;

        for (int item : requests) {
            if (cache.containsKey(item)) {
                hits++;
                cache.get(item);
            } else {
                if (cache.size() == capacity) {
                    Integer oldest =
                            cache.keySet().iterator().next();
                    cache.remove(oldest);
                }
                cache.put(item, true);
            }
        }
        return hits;
    }

    public Map<String, Object> runMemoryLocality(int size) {
        size = Math.max(10000, Math.min(size, 2000000));

        int[] data = new int[size];

        for (int i = 0; i < size; i++) {
            data[i] = i + 1;
        }

        long sequentialStart = System.nanoTime();
        long sequentialSum = 0;

        for (int value : data) {
            sequentialSum += value;
        }

        long sequentialTime =
                (System.nanoTime() - sequentialStart) / 1_000_000;

        int[] indexes = new int[size];
        for (int i = 0; i < size; i++) {
            indexes[i] = i;
        }

        Random random = new Random(42);
        for (int i = size - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int temp = indexes[i];
            indexes[i] = indexes[j];
            indexes[j] = temp;
        }

        long randomStart = System.nanoTime();
        long randomSum = 0;

        for (int index : indexes) {
            randomSum += data[index];
        }

        long randomTime =
                (System.nanoTime() - randomStart) / 1_000_000;

        return Map.of(
                "experiment", "Memory Locality",
                "arraySize", size,
                "sequentialAccessMs", sequentialTime,
                "randomAccessMs", randomTime,
                "sequentialChecksum", sequentialSum,
                "randomChecksum", randomSum,
                "resultsMatch", sequentialSum == randomSum
        );
    }
}
