
package com.taskstorm.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.taskstorm.core.TaskManager;
import com.taskstorm.events.TaskEvent;
import com.taskstorm.models.Task;
import com.taskstorm.monitoring.WorkerInfo;
import com.taskstorm.core.PerformanceExperimentService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TaskStormServer {

    private static final int PORT = 8080;

    private final TaskManager manager;
    private final PerformanceExperimentService experimentService =
        new PerformanceExperimentService();
    private final ObjectMapper objectMapper;
    private final int workerCount;
    private final String schedulingStrategy;

    private HttpServer server;

    public TaskStormServer(
            TaskManager manager,
            int workerCount,
            String schedulingStrategy
    ) {
        if (manager == null) {
            throw new IllegalArgumentException("TaskManager cannot be null");
        }

        if (workerCount <= 0) {
            throw new IllegalArgumentException(
                    "Worker count must be greater than zero"
            );
        }

        if (schedulingStrategy == null
                || !List.of("ROUND_ROBIN", "LEAST_LOADED", "SJF")
                .contains(schedulingStrategy.toUpperCase())) {
            throw new IllegalArgumentException(
                    "Invalid scheduling strategy"
            );
        }

        this.manager = manager;
        this.objectMapper = new ObjectMapper();
        this.workerCount = workerCount;
        this.schedulingStrategy = schedulingStrategy.toUpperCase();
    }

    // =====================================================
    // SERVER STARTUP
    // =====================================================

private void registerContext(String path, com.sun.net.httpserver.HttpHandler handler) {
    var context = server.createContext(path, handler);

    context.getFilters().add(new com.sun.net.httpserver.Filter() {
        @Override
        public String description() {
            return "CORS filter";
        }

        @Override
        public void doFilter(
                com.sun.net.httpserver.HttpExchange exchange,
                Chain chain
        ) throws IOException {

            var headers = exchange.getResponseHeaders();

            headers.set(
                "Access-Control-Allow-Origin",
                "http://localhost:5173"
            );

            headers.set(
                "Access-Control-Allow-Methods",
                "GET, POST, PUT, DELETE, OPTIONS"
            );

            headers.set(
                "Access-Control-Allow-Headers",
                "Content-Type, Authorization"
            );

            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            chain.doFilter(exchange);
        }
    });
}

    public void start() throws IOException {

        server = HttpServer.create(
                new InetSocketAddress(PORT),
                0
        );

        // Task APIs
        registerContext("/api/tasks/execute", this::handleExecution);
        registerContext("/api/tasks", this::handleTasks);
        registerContext("/api/code/execute", this::handleCustomJavaExecution);

        // Event and worker APIs
        registerContext("/api/events", this::handleEvents);
        registerContext("/api/workers", this::handleWorkers);

        // System monitoring APIs
        registerContext("/api/system/process", this::handleProcessInfo);
        registerContext("/api/system", this::handleSystem);

        // Execution and scheduling APIs
        registerContext(
                "/api/metrics/execution",
                this::handleExecutionMetrics
        );

        registerContext(
                "/api/scheduler/stats",
                this::handleSchedulerStats
        );

        // Benchmark API
        registerContext("/api/benchmark", this::handleBenchmark);
// Performance Experiment APIs
registerContext("/api/experiments/concurrency",
        this::handleConcurrencyExperiment);

registerContext("/api/experiments/cache",
        this::handleCacheExperiment);

registerContext("/api/experiments/locality",
        this::handleLocalityExperiment);
        // Health API
        registerContext("/api/health", this::handleHealth);

        server.setExecutor(null);
        server.start();

        System.out.println("\n======================================");
        System.out.println("          TASKSTORM REST API");
        System.out.println("======================================");

        System.out.println("Server running at http://localhost:" + PORT);

        System.out.println("\nTASK APIs");
        System.out.println("GET  /api/tasks");
        System.out.println("POST /api/tasks");
        System.out.println("POST /api/tasks/execute");

        System.out.println("\nMONITORING APIs");
        System.out.println("GET  /api/events");
        System.out.println("GET  /api/workers");
        System.out.println("GET  /api/system");
        System.out.println("GET  /api/system/process");
        System.out.println("GET  /api/metrics/execution");

        System.out.println("\nSCHEDULING APIs");
        System.out.println("GET  /api/scheduler/stats");

        System.out.println("\nBENCHMARK API");
        System.out.println("POST /api/benchmark");

        System.out.println("\nHEALTH API");
        System.out.println("GET  /api/health");

        System.out.println("\nWorker Count: " + workerCount);
        System.out.println("Scheduling Strategy: " + schedulingStrategy);

        System.out.println("======================================");
    }

    // =====================================================
    // CORS AND REQUEST HELPERS
    // =====================================================

    private void addCorsHeaders(HttpExchange exchange) {

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Origin",
                "*"
        );

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Methods",
                "GET, POST, OPTIONS"
        );

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Headers",
                "Content-Type"
        );
    }

    private boolean handlePreflight(HttpExchange exchange)
            throws IOException {

        if (!"OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            return false;
        }

        addCorsHeaders(exchange);
        exchange.sendResponseHeaders(204, -1);
        exchange.close();

        return true;
    }

    private boolean requireMethod(
            HttpExchange exchange,
            String expectedMethod
    ) throws IOException {

        if (handlePreflight(exchange)) {
            return false;
        }

        if (!expectedMethod.equalsIgnoreCase(
                exchange.getRequestMethod())) {

            sendJson(
                    exchange,
                    405,
                    Map.of("error", "Method not allowed")
            );

            return false;
        }

        return true;
    }

    private void sendJson(
            HttpExchange exchange,
            int statusCode,
            Object data
    ) throws IOException {

        String response = objectMapper.writeValueAsString(data);

        sendResponse(exchange, statusCode, response);
    }

    private void sendResponse(
            HttpExchange exchange,
            int statusCode,
            String response
    ) throws IOException {

        addCorsHeaders(exchange);

        byte[] responseBytes =
                response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(
                statusCode,
                responseBytes.length
        );

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(responseBytes);
        }
    }

    // =====================================================
    // TASK APIs
    // =====================================================

    private void handleTasks(HttpExchange exchange)
            throws IOException {

        if (handlePreflight(exchange)) {
            return;
        }

        String method = exchange.getRequestMethod();

        if ("GET".equalsIgnoreCase(method)) {

            List<String> taskJson = new ArrayList<>();

            for (Task task : manager.getAllTasks()) {
                taskJson.add(TaskJson.convert(task));
            }

            sendResponse(
                    exchange,
                    200,
                    "[" + String.join(",", taskJson) + "]"
            );

        } else if ("POST".equalsIgnoreCase(method)) {

            handleTaskSubmission(exchange);

        } else {

            sendJson(
                    exchange,
                    405,
                    Map.of("error", "Method not allowed")
            );
        }
    }

    private void handleTaskSubmission(HttpExchange exchange)
            throws IOException {

        try {

            TaskRequest request = objectMapper.readValue(
                    exchange.getRequestBody(),
                    TaskRequest.class
            );

            if (request == null
                    || request.getTaskName() == null
                    || request.getTaskName().isBlank()
                    || request.getTaskType() == null
                    || request.getTaskType().isBlank()) {

                sendJson(
                        exchange,
                        400,
                        Map.of(
                                "error",
                                "Task name and type are required"
                        )
                );

                return;
            }

            Task task = manager.submitTask(
                    request.getTaskName(),
                    request.getTaskType()
            );

            sendResponse(
                    exchange,
                    201,
                    TaskJson.convert(task)
            );

        } catch (Exception e) {

            sendJson(
                    exchange,
                    400,
                    Map.of(
                            "error",
                            e.getMessage() == null
                                    ? "Invalid task request"
                                    : e.getMessage()
                    )
            );
        }
    }

    private void handleExecution(HttpExchange exchange)
            throws IOException {

        if (!requireMethod(exchange, "POST")) {
            return;
        }

        manager.startParallelExecution(
                workerCount,
                schedulingStrategy
        );

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("message", "Parallel execution started");
        response.put("workerCount", workerCount);
        response.put("strategy", schedulingStrategy);

        sendJson(exchange, 202, response);
    }

    // =====================================================
    // EVENT API
    // =====================================================

    private void handleEvents(HttpExchange exchange)
            throws IOException {

        if (!requireMethod(exchange, "GET")) {
            return;
        }

        List<String> eventJson = new ArrayList<>();

        for (TaskEvent event : manager.getAllEvents()) {
            eventJson.add(EventJson.convert(event));
        }

        sendResponse(
                exchange,
                200,
                "[" + String.join(",", eventJson) + "]"
        );
    }

    // =====================================================
    // WORKER API
    // =====================================================

    private void handleWorkers(HttpExchange exchange)
            throws IOException {

        if (!requireMethod(exchange, "GET")) {
            return;
        }

        List<Map<String, Object>> workerData = new ArrayList<>();

        for (WorkerInfo worker : manager.getAllWorkers()) {

            Map<String, Object> workerMap = new LinkedHashMap<>();

            workerMap.put("workerId", worker.getWorkerId());
            workerMap.put("threadName", worker.getThreadName());
            workerMap.put("status", worker.getStatus());

            workerMap.put("currentTaskId", worker.getCurrentTaskId());
            workerMap.put("currentTaskName", worker.getCurrentTaskName());

            workerMap.put("tasksAssigned", worker.getTasksAssigned());
            workerMap.put("tasksCompleted", worker.getTasksCompleted());
            workerMap.put("tasksFailed", worker.getTasksFailed());

            workerMap.put(
                    "lastUpdated",
                    worker.getLastUpdated().toString()
            );

            workerData.add(workerMap);
        }

        sendJson(exchange, 200, workerData);
    }

    // =====================================================
    // SYSTEM MONITORING APIs
    // =====================================================

    private void handleSystem(HttpExchange exchange)
            throws IOException {

        if (!requireMethod(exchange, "GET")) {
            return;
        }

        sendJson(
                exchange,
                200,
                manager.getSystemMetrics()
        );
    }

    private void handleProcessInfo(HttpExchange exchange)
            throws IOException {

        if (!requireMethod(exchange, "GET")) {
            return;
        }

        sendJson(
                exchange,
                200,
                manager.getProcessInfo()
        );
    }

    // =====================================================
    // EXECUTION METRICS API
    // =====================================================

    private void handleExecutionMetrics(HttpExchange exchange)
            throws IOException {

        if (!requireMethod(exchange, "GET")) {
            return;
        }

        sendJson(
                exchange,
                200,
                manager.getExecutionMetrics()
        );
    }

    // =====================================================
    // SCHEDULER STATISTICS API
    // =====================================================

    private void handleSchedulerStats(HttpExchange exchange)
            throws IOException {

        if (!requireMethod(exchange, "GET")) {
            return;
        }

        sendJson(
                exchange,
                200,
                manager.getSchedulingStats()
        );
    }

    // =====================================================
    // CPU BENCHMARK API
    // =====================================================

    private void handleBenchmark(HttpExchange exchange)
            throws IOException {

        if (!requireMethod(exchange, "POST")) {
            return;
        }

        try {

            Map<String, Object> request = objectMapper.readValue(
                    exchange.getRequestBody(),
                    new TypeReference<Map<String, Object>>() {}
            );

            if (request == null) {
                request = Map.of();
            }

            long size = request.get("size") instanceof Number
                    ? ((Number) request.get("size")).longValue()
                    : 10_000_000L;

            int workers = request.get("workerCount") instanceof Number
                    ? ((Number) request.get("workerCount")).intValue()
                    : workerCount;

            Map<String, Object> result = manager.runBenchmark(
                    size,
                    workers
            );

            sendJson(exchange, 200, result);

        } catch (Exception e) {

            sendJson(
                    exchange,
                    400,
                    Map.of(
                            "error",
                            e.getMessage() == null
                                    ? "Benchmark failed"
                                    : e.getMessage()
                    )
            );
        }
    }
private void handleConcurrencyExperiment(HttpExchange exchange)
        throws IOException {
    if (!requireMethod(exchange, "POST")) return;

    try {
        Map<String, Object> request = objectMapper.readValue(
                exchange.getRequestBody(),
                new TypeReference<Map<String, Object>>() {}
        );

        long size = ((Number) request.get("size")).longValue();
        int workers = ((Number) request.get("workers")).intValue();

        sendJson(exchange, 200,
                experimentService.runConcurrency(size, workers));

    } catch (Exception e) {
        sendJson(exchange, 400,
                Map.of("error", errorMessage(e)));
    }
}

private void handleCacheExperiment(HttpExchange exchange)
        throws IOException {
    if (!requireMethod(exchange, "POST")) return;

    try {
        Map<String, Object> request = objectMapper.readValue(
                exchange.getRequestBody(),
                new TypeReference<Map<String, Object>>() {}
        );

        int capacity = ((Number) request.get("capacity")).intValue();
        int operations = ((Number) request.get("operations")).intValue();

        sendJson(exchange, 200,
                experimentService.runCache(capacity, operations));

    } catch (Exception e) {
        sendJson(exchange, 400,
                Map.of("error", errorMessage(e)));
    }
}

private void handleLocalityExperiment(HttpExchange exchange)
        throws IOException {
    if (!requireMethod(exchange, "POST")) return;

    try {
        Map<String, Object> request = objectMapper.readValue(
                exchange.getRequestBody(),
                new TypeReference<Map<String, Object>>() {}
        );

        long size = ((Number) request.get("size")).longValue();

        sendJson(exchange, 200,
                experimentService.runLocality(size));

    } catch (Exception e) {
        sendJson(exchange, 400,
                Map.of("error", errorMessage(e)));
    }
}
    // =====================================================
    // HEALTH API
    // =====================================================

    private void handleHealth(HttpExchange exchange)
            throws IOException {

        if (!requireMethod(exchange, "GET")) {
            return;
        }

        Map<String, Object> health = new LinkedHashMap<>();

        health.put("application", "TaskStorm");
        health.put("status", "RUNNING");
        health.put("port", PORT);
        health.put("workerCount", workerCount);
        health.put("schedulingStrategy", schedulingStrategy);
        health.put("timestamp", System.currentTimeMillis());

        sendJson(exchange, 200, health);
    }
public void stop() {
    if (server != null) {
        server.stop(1);
    }
}

}