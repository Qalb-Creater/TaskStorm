
package com.taskstorm.core;

import java.util.*;
import java.util.concurrent.*;

public class PerformanceExperimentService {

    // ==========================================
    // 1. CONCURRENCY EXPERIMENT
    // ==========================================

    public Map<String, Object> runConcurrency(
            long size, int workers) {

        if (size < 1 || size > 20_000_000L) {
            throw new IllegalArgumentException(
                    "Workload size must be between 1 and 20,000,000");
        }

        if (workers < 1 || workers > 16) {
            throw new IllegalArgumentException(
                    "Workers must be between 1 and 16");
        }

        long start = System.nanoTime();
        long sequentialResult = calculateSum(1, size);
        double sequentialTime = elapsedMs(start);

        ExecutorService pool = Executors.newFixedThreadPool(workers);
        long parallelResult = 0;
        start = System.nanoTime();

        try {
            List<Future<Long>> futures = new ArrayList<>();

            long chunk = (size + workers - 1) / workers;

            for (int i = 0; i < workers; i++) {
                final long from = i * chunk + 1;
                final long to = Math.min(size, from + chunk - 1);

                if (from <= to) {
                    futures.add(pool.submit(
                            () -> calculateSum(from, to)));
                }
            }

            for (Future<Long> future : futures) {
                parallelResult += future.get();
            }

        } catch (Exception e) {
            throw new RuntimeException(
                    "Concurrency experiment failed: " + e.getMessage(), e);
        } finally {
            pool.shutdown();
        }

        double parallelTime = elapsedMs(start);

        if (sequentialResult != parallelResult) {
            throw new IllegalStateException(
                    "Sequential and parallel results do not match");
        }

        double speedup = sequentialTime / parallelTime;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("experiment", "CONCURRENCY");
        result.put("workloadSize", size);
        result.put("workerCount", workers);
        result.put("sequentialResult", sequentialResult);
        result.put("parallelResult", parallelResult);
        result.put("resultsMatch", true);
        result.put("sequentialTimeMs", sequentialTime);
        result.put("parallelTimeMs", parallelTime);
        result.put("speedup", round(speedup));
        result.put("efficiencyPercent",
                round(speedup / workers * 100));
        result.put("status", "COMPLETED");

        return result;
    }

    private long calculateSum(long start, long end) {
        long sum = 0;

        for (long i = start; i <= end; i++) {
            sum += i;
        }

        return sum;
    }

    // ==========================================
    // 2. CACHE EXPERIMENT
    // ==========================================

    public Map<String, Object> runCache(
            int capacity, int operations) {

        if (capacity < 1 || capacity > 100_000) {
            throw new IllegalArgumentException(
                    "Cache capacity must be between 1 and 100,000");
        }

        if (operations < 1 || operations > 1_000_000) {
            throw new IllegalArgumentException(
                    "Operations must be between 1 and 1,000,000");
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("experiment", "CACHE PERFORMANCE");
        result.put("cacheCapacity", capacity);
        result.put("totalOperations", operations);

        result.put("FIFO", simulateCache(
                capacity, operations, false));

        result.put("LRU", simulateCache(
                capacity, operations, true));

        result.put("status", "COMPLETED");

        return result;
    }

    private Map<String, Object> simulateCache(
            int capacity, int operations, boolean lru) {

        LinkedHashMap<Integer, Integer> cache =
                new LinkedHashMap<>(capacity, 0.75f, lru);

        long hits = 0;
        long misses = 0;

        int hotSet = Math.max(1, capacity / 2);
        int broadSet = Math.max(capacity + 1, capacity * 3);

        for (int i = 0; i < operations; i++) {

            int key;

            // 80% frequently reused values, 20% wider access pattern
            if (i % 10 < 8) {
                key = i % hotSet;
            } else {
                key = (int) ((i * 17L) % broadSet);
            }

            if (cache.containsKey(key)) {
                hits++;
                cache.get(key);
            } else {
                misses++;
                cache.put(key, key);

                if (cache.size() > capacity) {
                    Integer oldest =
                            cache.keySet().iterator().next();
                    cache.remove(oldest);
                }
            }
        }

        double hitRate = hits * 100.0 / operations;
        double missRate = misses * 100.0 / operations;

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("policy", lru ? "LRU" : "FIFO");
        stats.put("hits", hits);
        stats.put("misses", misses);
        stats.put("hitRatePercent", round(hitRate));
        stats.put("missRatePercent", round(missRate));
        stats.put("finalCacheSize", cache.size());

        return stats;
    }

    // ==========================================
    // 3. MEMORY LOCALITY EXPERIMENT
    // ==========================================

    public Map<String, Object> runLocality(long size) {

        if (size < 1 || size > 2_000_000L) {
            throw new IllegalArgumentException(
                    "Array size must be between 1 and 2,000,000");
        }

        int length = (int) size;
        int[] data = new int[length];

        for (int i = 0; i < length; i++) {
            data[i] = i + 1;
        }

        // Sequential memory access
        long sequentialChecksum = 0;

        long start = System.nanoTime();

        for (int i = 0; i < length; i++) {
            sequentialChecksum += data[i];
        }

        double sequentialTime = elapsedMs(start);

        // Strided memory access using a coprime stride.
        // This visits every array element exactly once.
        int stride = Math.max(1, length / 2 + 1);

        while (gcd(stride, length) != 1) {
            stride++;
        }

        long stridedChecksum = 0;
        int index = 0;

        start = System.nanoTime();

        for (int i = 0; i < length; i++) {
            stridedChecksum += data[index];
            index = (int) (((long) index + stride) % length);
        }

        double stridedTime = elapsedMs(start);

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("experiment", "MEMORY LOCALITY");
        result.put("arraySize", length);
        result.put("arrayMemoryMB",
                round(length * 4.0 / (1024 * 1024)));
        result.put("sequentialChecksum", sequentialChecksum);
        result.put("stridedChecksum", stridedChecksum);
        result.put("resultsMatch",
                sequentialChecksum == stridedChecksum);
        result.put("sequentialAccessTimeMs", sequentialTime);
        result.put("stridedAccessTimeMs", stridedTime);
        result.put("stride", stride);
        result.put("status", "COMPLETED");

        return result;
    }

    private int gcd(int a, int b) {
        while (b != 0) {
            int temp = b;
            b = a % b;
            a = temp;
        }
        return Math.abs(a);
    }

    // ==========================================
    // COMMON UTILITIES
    // ==========================================

    private double elapsedMs(long start) {
        return Math.max(0.001,
                (System.nanoTime() - start) / 1_000_000.0);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
