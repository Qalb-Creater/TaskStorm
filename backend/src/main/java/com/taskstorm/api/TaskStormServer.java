
package com.taskstorm.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskstorm.core.TaskManager;
import com.taskstorm.events.TaskEvent;
import com.taskstorm.models.Task;
import com.taskstorm.monitoring.DistributedNodeRegistry;
import com.taskstorm.monitoring.WorkerInfo;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class TaskStormServer {

    private static final int PORT = 8080;

    private final TaskManager manager;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final int workerCount;
    private final String schedulingStrategy;

    private final DistributedNodeRegistry distributedNodes =
            new DistributedNodeRegistry();

    private HttpServer server;

    public TaskStormServer(
            TaskManager manager,
            int workerCount,
            String schedulingStrategy
    ) {
        if (manager == null || workerCount <= 0) {
            throw new IllegalArgumentException("Invalid server configuration");
        }

        if (schedulingStrategy == null ||
                !List.of("ROUND_ROBIN", "LEAST_LOADED", "SJF")
                        .contains(schedulingStrategy.toUpperCase())) {
            throw new IllegalArgumentException("Invalid scheduling strategy");
        }

        this.manager = manager;
        this.workerCount = workerCount;
        this.schedulingStrategy = schedulingStrategy.toUpperCase();
    }

    public void start() throws IOException {

        server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // Existing task APIs
        server.createContext("/api/tasks/execute-partitioned", this::handlePartitionedExecution);
        server.createContext("/api/tasks/execute", this::handleExecution);
        server.createContext("/api/tasks", this::handleTasks);

        // Existing monitoring APIs
        server.createContext("/api/events", this::handleEvents);
        server.createContext("/api/workers", this::handleWorkers);
        server.createContext("/api/system/process", this::handleProcessInfo);
        server.createContext("/api/system", this::handleSystem);
        server.createContext("/api/metrics/execution", this::handleExecutionMetrics);
        server.createContext("/api/scheduler/stats", this::handleSchedulerStats);
        server.createContext("/api/benchmark", this::handleBenchmark);
        server.createContext("/api/health", this::handleHealth);

        // Distributed nodes
        server.createContext("/api/distributed/workers", this::handleDistributedWorkers);
        server.createContext("/api/distributed/heartbeat", this::handleDistributedHeartbeat);

        // New experiment APIs
        server.createContext("/api/experiments/concurrency", this::handleConcurrency);
        server.createContext("/api/experiments/cache", this::handleCache);
        server.createContext("/api/experiments/locality", this::handleLocality);
        server.createContext("/api/experiments/cuda", this::handleCuda);

        // New analytics and reports
        server.createContext("/api/analytics/history", this::handleAnalyticsHistory);
        server.createContext("/api/analytics/stats", this::handleAnalyticsStats);
        server.createContext("/api/reports/csv", this::handleCSVReport);
        server.createContext("/api/reports/json", this::handleJSONReport);

        // Priority queue
        server.createContext("/api/priority/submit", this::handlePrioritySubmit);
        server.createContext("/api/priority/next", this::handlePriorityNext);
        server.createContext("/api/priority/status", this::handlePriorityStatus);

        server.setExecutor(null);
        server.start();

        System.out.println("======================================");
        System.out.println("       TASKSTORM REST API");
        System.out.println("======================================");
        System.out.println("Server: http://localhost:" + PORT);
        System.out.println("Workers: " + workerCount);
        System.out.println("Strategy: " + schedulingStrategy);
        System.out.println("======================================");
    }

    // ==========================================
    // COMMON HELPERS
    // ==========================================

    private void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private boolean handlePreflight(HttpExchange exchange) throws IOException {
        if (!"OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            return false;
        }

        addCorsHeaders(exchange);
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
        return true;
    }

    private boolean requireMethod(HttpExchange exchange, String method)
            throws IOException {

        if (handlePreflight(exchange)) return false;

        if (!method.equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, Map.of("error", "Method not allowed"));
            return false;
        }

        return true;
    }

    private Map<String, Object> readBody(HttpExchange exchange)
            throws IOException {
        return objectMapper.readValue(
                exchange.getRequestBody(),
                new TypeReference<Map<String, Object>>() {}
        );
    }

    private void sendJson(
            HttpExchange exchange,
            int status,
            Object data
    ) throws IOException {
        sendResponse(
                exchange,
                status,
                objectMapper.writeValueAsString(data),
                "application/json; charset=UTF-8"
        );
    }

    private void sendText(
            HttpExchange exchange,
            int status,
            String data,
            String contentType
    ) throws IOException {
        sendResponse(exchange, status, data, contentType);
    }

    private void sendResponse(
            HttpExchange exchange,
            int status,
            String response,
            String contentType
    ) throws IOException {

        addCorsHeaders(exchange);

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    // ==========================================
    // TASK APIs
    // ==========================================

    private void handleTasks(HttpExchange exchange) throws IOException {

        if (handlePreflight(exchange)) return;

        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            List<String> result = new ArrayList<>();

            for (Task task : manager.getAllTasks()) {
                result.add(TaskJson.convert(task));
            }

            sendText(exchange, 200,
                    "[" + String.join(",", result) + "]",
                    "application/json; charset=UTF-8");
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, Map.of("error", "Method not allowed"));
            return;
        }

        try {
            TaskRequest request = objectMapper.readValue(
                    exchange.getRequestBody(), TaskRequest.class);

            if (request == null ||
                    request.getTaskName() == null ||
                    request.getTaskName().isBlank() ||
                    request.getTaskType() == null ||
                    request.getTaskType().isBlank()) {
                sendJson(exchange, 400, Map.of(
                        "error", "Task name and type are required"));
                return;
            }

            Task task = manager.submitTask(
                    request.getTaskName(), request.getTaskType());

            sendText(exchange, 201, TaskJson.convert(task),
                    "application/json; charset=UTF-8");

        } catch (Exception e) {
            sendJson(exchange, 400, Map.of(
                    "error", errorMessage(e)));
        }
    }

    private void handleExecution(HttpExchange exchange) throws IOException {
        if (!requireMethod(exchange, "POST")) return;

        manager.startParallelExecution(workerCount, schedulingStrategy);

        sendJson(exchange, 202, Map.of(
                "message", "Parallel execution started",
                "workerCount", workerCount,
                "strategy", schedulingStrategy
        ));
    }

    private void handlePartitionedExecution(HttpExchange exchange)
            throws IOException {

        if (!requireMethod(exchange, "POST")) return;

        try {
            Map<String, Object> body = readBody(exchange);

            Map<String, Object> result = manager.executePartitionedSum(
                    String.valueOf(body.get("taskId")),
                    number(body, "start", -1).longValue(),
                    number(body, "end", -1).longValue(),
                    number(body, "workerCount", workerCount).intValue()
            );

            sendJson(exchange, 200, result);

        } catch (Exception e) {
            sendJson(exchange, 400, Map.of("error", errorMessage(e)));
        }
    }

    // ==========================================
    // EXISTING MONITORING APIs
    // ==========================================

    private void handleEvents(HttpExchange exchange) throws IOException {
        if (!requireMethod(exchange, "GET")) return;

        List<String> result = new ArrayList<>();

        for (TaskEvent event : manager.getAllEvents()) {
            result.add(EventJson.convert(event));
        }

        sendText(exchange, 200, "[" + String.join(",", result) + "]",
                "application/json; charset=UTF-8");
    }

    private void handleWorkers(HttpExchange exchange) throws IOException {
        if (!requireMethod(exchange, "GET")) return;

        List<Map<String, Object>> result = new ArrayList<>();

        for (WorkerInfo worker : manager.getAllWorkers()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("workerId", worker.getWorkerId());
            item.put("threadName", worker.getThreadName());
            item.put("status", worker.getStatus());
            item.put("currentTaskId", worker.getCurrentTaskId());
            item.put("currentTaskName", worker.getCurrentTaskName());
            item.put("tasksAssigned", worker.getTasksAssigned());
            item.put("tasksCompleted", worker.getTasksCompleted());
            item.put("tasksFailed", worker.getTasksFailed());
            item.put("lastUpdated", worker.getLastUpdated().toString());
            result.add(item);
        }

        sendJson(exchange, 200, result);
    }

    private void handleSystem(HttpExchange exchange) throws IOException {
        if (!requireMethod(exchange, "GET")) return;
        sendJson(exchange, 200, manager.getSystemMetrics());
    }

    private void handleProcessInfo(HttpExchange exchange) throws IOException {
        if (!requireMethod(exchange, "GET")) return;
        sendJson(exchange, 200, manager.getProcessInfo());
    }

    private void handleExecutionMetrics(HttpExchange exchange)
            throws IOException {
        if (!requireMethod(exchange, "GET")) return;
        sendJson(exchange, 200, manager.getExecutionMetrics());
    }

    private void handleSchedulerStats(HttpExchange exchange)
            throws IOException {
        if (!requireMethod(exchange, "GET")) return;
        sendJson(exchange, 200, manager.getSchedulingStats());
    }

    private void handleBenchmark(HttpExchange exchange) throws IOException {
        if (!requireMethod(exchange, "POST")) return;

        try {
            Map<String, Object> body = readBody(exchange);

            long size = number(body, "size", 10_000_000L).longValue();
            int workers = number(body, "workerCount", workerCount).intValue();

            sendJson(exchange, 200, manager.runBenchmark(size, workers));

        } catch (Exception e) {
            sendJson(exchange, 400, Map.of("error", errorMessage(e)));
        }
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        if (!requireMethod(exchange, "GET")) return;

        sendJson(exchange, 200, Map.of(
                "application", "TaskStorm",
                "status", "RUNNING",
                "port", PORT,
                "workerCount", workerCount,
                "schedulingStrategy", schedulingStrategy,
                "timestamp", System.currentTimeMillis()
        ));
    }

    // ==========================================
    // DISTRIBUTED NODE APIs
    // ==========================================

    private void handleDistributedWorkers(HttpExchange exchange)
            throws IOException {

        if (handlePreflight(exchange)) return;

        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 200, distributedNodes.getAllNodes());
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, Map.of("error", "Method not allowed"));
            return;
        }

        try {
            Map<String, Object> body = readBody(exchange);

            String nodeId = String.valueOf(body.get("nodeId"));
            String host = String.valueOf(body.get("host"));
            int port = number(body, "port", -1).intValue();

            sendJson(exchange, 201,
                    distributedNodes.register(nodeId, host, port));

        } catch (Exception e) {
            sendJson(exchange, 400, Map.of("error", errorMessage(e)));
        }
    }

    private void handleDistributedHeartbeat(HttpExchange exchange)
            throws IOException {

        if (!requireMethod(exchange, "POST")) return;

        try {
            String nodeId = String.valueOf(readBody(exchange).get("nodeId"));

            if (!distributedNodes.heartbeat(nodeId)) {
                sendJson(exchange, 404,
                        Map.of("error", "Node not registered"));
                return;
            }

            sendJson(exchange, 200, Map.of(
                    "nodeId", nodeId,
                    "status", "ONLINE",
                    "message", "Heartbeat received"
            ));

        } catch (Exception e) {
            sendJson(exchange, 400, Map.of("error", errorMessage(e)));
        }
    }

    // ==========================================
    // EXPERIMENT APIs
    // ==========================================

    private void handleConcurrency(HttpExchange exchange)
            throws IOException {
        if (!requireMethod(exchange, "POST")) return;

        try {
            Map<String, Object> body = readBody(exchange);

            sendJson(exchange, 200, manager.runConcurrencyExperiment(
                    number(body, "size", 500000).intValue(),
                    number(body, "workers", workerCount).intValue()
            ));

        } catch (Exception e) {
            sendJson(exchange, 400, Map.of("error", errorMessage(e)));
        }
    }

    private void handleCache(HttpExchange exchange) throws IOException {
        if (!requireMethod(exchange, "POST")) return;

        try {
            Map<String, Object> body = readBody(exchange);

            sendJson(exchange, 200, manager.runCacheExperiment(
                    number(body, "capacity", 50).intValue(),
                    number(body, "operations", 10000).intValue()
            ));

        } catch (Exception e) {
            sendJson(exchange, 400, Map.of("error", errorMessage(e)));
        }
    }

    private void handleLocality(HttpExchange exchange) throws IOException {
        if (!requireMethod(exchange, "POST")) return;

        try {
            Map<String, Object> body = readBody(exchange);

            sendJson(exchange, 200,
                    manager.runLocalityExperiment(
                            number(body, "size", 500000).intValue()));

        } catch (Exception e) {
            sendJson(exchange, 400, Map.of("error", errorMessage(e)));
        }
    }

    private void handleCuda(HttpExchange exchange) throws IOException {
        if (!requireMethod(exchange, "GET")) return;
        sendJson(exchange, 200, manager.getCudaResults());
    }

    // ==========================================
    // ANALYTICS AND REPORT APIs
    // ==========================================

    private void handleAnalyticsHistory(HttpExchange exchange)
            throws IOException {
        if (!requireMethod(exchange, "GET")) return;
        sendJson(exchange, 200, manager.getExecutionHistory());
    }

    private void handleAnalyticsStats(HttpExchange exchange)
            throws IOException {
        if (!requireMethod(exchange, "GET")) return;
        sendJson(exchange, 200, manager.getAnalyticsStatistics());
    }

    private void handleCSVReport(HttpExchange exchange)
            throws IOException {
        if (!requireMethod(exchange, "GET")) return;

        String csv = manager.exportExecutionCSV();

        sendText(exchange, 200, csv, "text/csv; charset=UTF-8");
    }

    private void handleJSONReport(HttpExchange exchange)
            throws IOException {
        if (!requireMethod(exchange, "GET")) return;

        sendText(exchange, 200, manager.exportExecutionJSON(),
                "application/json; charset=UTF-8");
    }

    // ==========================================
    // PRIORITY QUEUE APIs
    // ==========================================

    private void handlePrioritySubmit(HttpExchange exchange)
            throws IOException {
        if (!requireMethod(exchange, "POST")) return;

        try {
            Map<String, Object> body = readBody(exchange);

            Object taskValue = body.get("task");
            Object priorityValue = body.get("priority");

            if (!(taskValue instanceof Map) || priorityValue == null) {
                sendJson(exchange, 400, Map.of(
                        "error", "Task object and priority are required"));
                return;
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> task =
                    (Map<String, Object>) taskValue;

            manager.enqueuePriorityTask(
                    task, String.valueOf(priorityValue));

            sendJson(exchange, 201, Map.of(
                    "message", "Task added to priority queue",
                    "priority", String.valueOf(priorityValue).toUpperCase(),
                    "queueSize", manager.getPriorityQueueSize()
            ));

        } catch (Exception e) {
            sendJson(exchange, 400, Map.of("error", errorMessage(e)));
        }
    }

    private void handlePriorityNext(HttpExchange exchange)
            throws IOException {
        if (!requireMethod(exchange, "GET")) return;

        Map<String, Object> task = manager.getNextPriorityTask();

        if (task == null) {
            sendJson(exchange, 404, Map.of("message", "Priority queue is empty"));
        } else {
            sendJson(exchange, 200, task);
        }
    }

    private void handlePriorityStatus(HttpExchange exchange)
            throws IOException {
        if (!requireMethod(exchange, "GET")) return;

        sendJson(exchange, 200, Map.of(
                "queueSize", manager.getPriorityQueueSize()
        ));
    }

    // ==========================================
    // UTILITIES
    // ==========================================

    private Number number(
            Map<String, Object> body,
            String key,
            Number defaultValue
    ) {
        Object value = body.get(key);
        return value instanceof Number ? (Number) value : defaultValue;
    }

    private String errorMessage(Exception e) {
        return e.getMessage() == null
                ? "Request failed"
                : e.getMessage();
    }

    public void stop() {
        if (server != null) server.stop(1);
        distributedNodes.shutdown();
        manager.shutdown();
    }
}
