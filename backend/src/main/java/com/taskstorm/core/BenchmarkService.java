package com.taskstorm.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

public class BenchmarkService {

    public Map<String, Object> runBenchmark(
            long size,
            int workerCount
    ) {
        if (size < 1 || size > 100_000_000L) {
            throw new IllegalArgumentException(
                    "Size must be between 1 and 100,000,000"
            );
        }

        if (workerCount < 1 || workerCount > 64) {
            throw new IllegalArgumentException(
                    "Worker count must be between 1 and 64"
            );
        }

        long sequentialStart = System.nanoTime();

        long sequentialResult = sequentialSum(size);

        long sequentialTime =
                Math.max(1, (System.nanoTime() - sequentialStart) / 1_000_000);

        ForkJoinPool pool = new ForkJoinPool(workerCount);

        long parallelStart = System.nanoTime();

        long parallelResult;

        try {
            parallelResult = pool.invoke(
                    new SumTask(1, size, Math.max(10_000L, size / (workerCount * 4L)))
            );
        } finally {
            pool.shutdown();
        }

        long parallelTime =
                Math.max(1, (System.nanoTime() - parallelStart) / 1_000_000);

        if (sequentialResult != parallelResult) {
            throw new IllegalStateException(
                    "Sequential and parallel results do not match"
            );
        }

        double speedup =
                (double) sequentialTime / parallelTime;

        double efficiency =
                speedup / workerCount * 100.0;

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("benchmark", "CPU SUM");
        result.put("inputSize", size);
        result.put("workerCount", workerCount);

        result.put("sequentialResult", sequentialResult);
        result.put("parallelResult", parallelResult);
        result.put("resultsMatch", true);

        result.put("sequentialTimeMs", sequentialTime);
        result.put("parallelTimeMs", parallelTime);

        result.put("speedup", round(speedup));
        result.put("efficiencyPercent", round(efficiency));

        result.put("processorCount",
                Runtime.getRuntime().availableProcessors());

        result.put("javaVersion", System.getProperty("java.version"));
        result.put("operatingSystem", System.getProperty("os.name"));

        return result;
    }

    private long sequentialSum(long size) {

        long sum = 0;

        for (long i = 1; i <= size; i++) {
            sum += i;
        }

        return sum;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static class SumTask extends RecursiveTask<Long> {

        private final long start;
        private final long end;
        private final long threshold;

        SumTask(long start, long end, long threshold) {
            this.start = start;
            this.end = end;
            this.threshold = threshold;
        }

        @Override
        protected Long compute() {

            if (end - start <= threshold) {

                long sum = 0;

                for (long i = start; i <= end; i++) {
                    sum += i;
                }

                return sum;
            }

            long middle = (start + end) / 2;

            SumTask left =
                    new SumTask(start, middle, threshold);

            SumTask right =
                    new SumTask(middle + 1, end, threshold);

            left.fork();

            long rightResult = right.compute();
            long leftResult = left.join();

            return leftResult + rightResult;
        }
    }
}