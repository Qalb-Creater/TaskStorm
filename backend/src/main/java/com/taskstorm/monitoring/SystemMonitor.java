
package com.taskstorm.monitoring;

import com.sun.management.OperatingSystemMXBean;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

public class SystemMonitor {

    private final OperatingSystemMXBean osBean;
    private final MemoryMXBean memoryBean;
    private final long startTime;

    public SystemMonitor() {
        this.osBean = (OperatingSystemMXBean)
                ManagementFactory.getOperatingSystemMXBean();

        this.memoryBean = ManagementFactory.getMemoryMXBean();
        this.startTime = System.currentTimeMillis();
    }

    public Map<String, Object> getSystemMetrics() {

        Map<String, Object> metrics = new LinkedHashMap<>();

        int processors = osBean.getAvailableProcessors();

        double cpuUsage = osBean.getCpuLoad();
        double processCpuUsage = osBean.getProcessCpuLoad();

        long totalMemory = osBean.getTotalMemorySize();
        long freeMemory = osBean.getFreeMemorySize();
        long usedMemory = totalMemory - freeMemory;

        MemoryUsage heap = memoryBean.getHeapMemoryUsage();
        MemoryUsage nonHeap = memoryBean.getNonHeapMemoryUsage();

        metrics.put("operatingSystem", System.getProperty("os.name"));
        metrics.put("architecture", System.getProperty("os.arch"));
        metrics.put("javaVersion", System.getProperty("java.version"));

        metrics.put("logicalProcessors", processors);

        metrics.put("cpuUsagePercent", toPercentage(cpuUsage));
        metrics.put("processCpuUsagePercent", toPercentage(processCpuUsage));

        metrics.put("totalMemoryMB", toMB(totalMemory));
        metrics.put("usedMemoryMB", toMB(usedMemory));
        metrics.put("freeMemoryMB", toMB(freeMemory));

        metrics.put("memoryUsagePercent",
                totalMemory > 0
                        ? round((double) usedMemory / totalMemory * 100)
                        : -1);

        metrics.put("jvmHeapUsedMB", toMB(heap.getUsed()));
        metrics.put("jvmHeapMaxMB", toMB(heap.getMax()));
        metrics.put("jvmNonHeapUsedMB", toMB(nonHeap.getUsed()));

        metrics.put("jvmUptimeSeconds",
                ManagementFactory.getRuntimeMXBean().getUptime() / 1000);

        metrics.put("taskStormMonitorUptimeSeconds",
                (System.currentTimeMillis() - startTime) / 1000);

        metrics.put("processId", ProcessHandle.current().pid());
        metrics.put("timestamp", Instant.now().toString());

        return metrics;
    }

    public Map<String, Object> getProcessInfo() {

        Map<String, Object> process = new LinkedHashMap<>();

        ProcessHandle currentProcess = ProcessHandle.current();

        process.put("processId", currentProcess.pid());
        process.put("isAlive", currentProcess.isAlive());
        process.put("command",
                currentProcess.info().command().orElse("Unknown"));

        process.put("startTime",
                currentProcess.info().startInstant()
                        .map(Instant::toString)
                        .orElse("Unknown"));

        process.put("totalCpuTime",
                currentProcess.info().totalCpuDuration()
                        .map(duration -> duration.toMillis())
                        .orElse(-1L));

        process.put("jvmUptimeSeconds",
                ManagementFactory.getRuntimeMXBean().getUptime() / 1000);

        process.put("timestamp", Instant.now().toString());

        return process;
    }

    private double toPercentage(double value) {
        if (value < 0) {
            return -1;
        }

        return round(value * 100);
    }

    private double toMB(long bytes) {
        if (bytes < 0) {
            return -1;
        }

        return round(bytes / (1024.0 * 1024.0));
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
