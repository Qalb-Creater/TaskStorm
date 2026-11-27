
package com.taskstorm.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskstorm.core.TaskManager;
import com.taskstorm.events.TaskEvent;
import com.taskstorm.models.Task;
import com.taskstorm.monitoring.WorkerInfo;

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

    private final TaskManager manager;
    private final ObjectMapper objectMapper;

    private HttpServer server;

    private static final int PORT = 8080;
    private static final int WORKER_COUNT = 4;
    private static final String SCHEDULING_STRATEGY = "ROUND_ROBIN";

    public TaskStormServer(TaskManager manager) {
        this.manager = manager;
        this.objectMapper = new ObjectMapper();
    }

    public void start() throws IOException {

        server = HttpServer.create(
                new InetSocketAddress(PORT),
                0
        );

        // Task APIs
        server.createContext("/api/tasks/execute", this::handleExecution);
        server.createContext("/api/tasks", this::handleTasks);

        // Event API
        server.createContext("/api/events", this::handleEvents);

        // Worker API
        server.createContext("/api/workers", this::handleWorkers);

        // System monitoring APIs
        server.createContext("/api/system/process", this::handleProcessInfo);
        server.createContext("/api/system", this::handleSystem);

        // Health API
        server.createContext("/api/health", this::handleHealth);

        server.setExecutor(null);
        server.start();

        System.out.println("\n======================================");
        System.out.println("       TASKSTORM REST API");
        System.out.println("======================================");

        System.out.println("Server running on port: " + PORT);

        System.out.println("\nAvailable Endpoints:");

        System.out.println("GET  /api/tasks");
        System.out.println("POST /api/tasks");
        System.out.println("POST /api/tasks/execute");

        System.out.println("GET  /api/events");
        System.out.println("GET  /api/workers");

        System.out.println("GET  /api/system");
        System.out.println("GET  /api/system/process");

        System.out.println("GET  /api/health");

        System.out.println("\n======================================");
    }

    // ==========================================
    // TASK ENDPOINTS
    // ==========================================

    private void handleTasks(HttpExchange exchange) throws IOException {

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

            sendResponse(
                    exchange,
                    405,
                    "{\"error\":\"Method not allowed\"}"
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

            if (request.getTaskName() == null
                    || request.getTaskName().isBlank()
                    || request.getTaskType() == null
                    || request.getTaskType().isBlank()) {

                sendResponse(
                        exchange,
                        400,
                        "{\"error\":\"Task name and type are required\"}"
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

            sendResponse(
                    exchange,
                    400,
                    objectMapper.writeValueAsString(
                            Map.of("error", e.getMessage() == null
                                    ? "Invalid task request"
                                    : e.getMessage())
                    )
            );
        }
    }

    // ==========================================
    // TASK EXECUTION ENDPOINT
    // ==========================================

    private void handleExecution(HttpExchange exchange)
            throws IOException {

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {

            sendResponse(
                    exchange,
                    405,
                    "{\"error\":\"Method not allowed\"}"
            );

            return;
        }

        manager.startParallelExecution(
                WORKER_COUNT,
                SCHEDULING_STRATEGY
        );

        sendResponse(
                exchange,
                202,
                "{\"message\":\"Parallel task execution started\"}"
        );
    }

    // ==========================================
    // EVENT ENDPOINT
    // ==========================================

    private void handleEvents(HttpExchange exchange)
            throws IOException {

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {

            sendResponse(
                    exchange,
                    405,
                    "{\"error\":\"Method not allowed\"}"
            );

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

    // ==========================================
    // WORKER MONITORING ENDPOINT
    // ==========================================

    private void handleWorkers(HttpExchange exchange)
            throws IOException {

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {

            sendResponse(
                    exchange,
                    405,
                    "{\"error\":\"Method not allowed\"}"
            );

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

    // ==========================================
    // SYSTEM MONITORING ENDPOINT
    // ==========================================

    private void handleSystem(HttpExchange exchange)
            throws IOException {

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {

            sendResponse(
                    exchange,
                    405,
                    "{\"error\":\"Method not allowed\"}"
            );

            return;
        }

        Map<String, Object> metrics = manager.getSystemMetrics();

        sendJson(exchange, 200, metrics);
    }

    // ==========================================
    // TASKSTORM PROCESS INFORMATION ENDPOINT
    // ==========================================

    private void handleProcessInfo(HttpExchange exchange)
            throws IOException {

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {

            sendResponse(
                    exchange,
                    405,
                    "{\"error\":\"Method not allowed\"}"
            );

            return;
        }

        Map<String, Object> processInfo = manager.getProcessInfo();

        sendJson(exchange, 200, processInfo);
    }

    // ==========================================
    // HEALTH CHECK ENDPOINT
    // ==========================================

    private void handleHealth(HttpExchange exchange)
            throws IOException {

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {

            sendResponse(
                    exchange,
                    405,
                    "{\"error\":\"Method not allowed\"}"
            );

            return;
        }

        Map<String, Object> health = new LinkedHashMap<>();

        health.put("application", "TaskStorm");
        health.put("status", "RUNNING");
        health.put("port", PORT);
        health.put("timestamp", System.currentTimeMillis());

        sendJson(exchange, 200, health);
    }

    // ==========================================
    // JSON RESPONSE HELPER
    // ==========================================

    private void sendJson(
            HttpExchange exchange,
            int statusCode,
            Object data
    ) throws IOException {

        String response = objectMapper.writeValueAsString(data);

        sendResponse(exchange, statusCode, response);
    }

    // ==========================================
    // HTTP RESPONSE HELPER
    // ==========================================

    private void sendResponse(
            HttpExchange exchange,
            int statusCode,
            String response
    ) throws IOException {

        byte[] responseBytes =
                response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=UTF-8"
        );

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

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        exchange.sendResponseHeaders(
                statusCode,
                responseBytes.length
        );

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(responseBytes);
        }
    }
}
