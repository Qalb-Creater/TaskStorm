
package com.taskstorm.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskstorm.core.TaskManager;
import com.taskstorm.models.Task;
import com.taskstorm.events.TaskEvent;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class TaskStormServer {

    private static final int MAX_REQUEST_SIZE = 16 * 1024;

    private static final int WORKER_COUNT =
            Math.min(4, Runtime.getRuntime().availableProcessors());

    private static final String SCHEDULING_STRATEGY = "ROUND_ROBIN";

    private final TaskManager manager;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private HttpServer server;

    public TaskStormServer(TaskManager manager) {
        this.manager = manager;
    }

    public void start() throws IOException {

        server = HttpServer.create(
                new InetSocketAddress("localhost", 8080), 0
        );

        server.createContext("/api/tasks/execute", this::handleExecution);
        server.createContext("/api/tasks", this::handleTasks);
        server.createContext("/api/events", this::handleEvents);
        server.createContext("/api/workers", this::handleWorkers);
        server.createContext("/api/health", this::handleHealth);

        server.setExecutor(null);
        server.start();

        System.out.println("\n==================================");
        System.out.println("       TASKSTORM REST API");
        System.out.println("==================================");

        System.out.println("Server running at http://localhost:8080");
        System.out.println("Tasks:   http://localhost:8080/api/tasks");
        System.out.println("Execute: http://localhost:8080/api/tasks/execute");
        System.out.println("Events:  http://localhost:8080/api/events");
        System.out.println("Workers: http://localhost:8080/api/workers");
        System.out.println("Health:  http://localhost:8080/api/health");
    }

    private void handleTasks(HttpExchange exchange) throws IOException {

        String method = exchange.getRequestMethod();

        if ("GET".equalsIgnoreCase(method)) {

            List<Task> tasks = manager.getAllTasks();
            StringBuilder json = new StringBuilder("[");

            for (int i = 0; i < tasks.size(); i++) {
                json.append(TaskJson.convert(tasks.get(i)));

                if (i < tasks.size() - 1) {
                    json.append(",");
                }
            }

            json.append("]");

            sendResponse(exchange, 200, json.toString());

        } else if ("POST".equalsIgnoreCase(method)) {

            handleTaskSubmission(exchange);

        } else {

            sendResponse(exchange, 405,
                    "{\"error\":\"Method not allowed\"}");
        }
    }

    private void handleTaskSubmission(HttpExchange exchange)
            throws IOException {

        String contentType = exchange.getRequestHeaders()
                .getFirst("Content-Type");

        if (contentType == null
                || !contentType.toLowerCase().startsWith("application/json")) {

            sendResponse(exchange, 415,
                    "{\"error\":\"Content-Type must be application/json\"}");
            return;
        }

        byte[] requestData = exchange.getRequestBody()
                .readNBytes(MAX_REQUEST_SIZE + 1);

        if (requestData.length > MAX_REQUEST_SIZE) {

            sendResponse(exchange, 413,
                    "{\"error\":\"Request body is too large\"}");
            return;
        }

        try {

            TaskRequest request = objectMapper.readValue(
                    requestData, TaskRequest.class
            );

            Task task = manager.submitTask(
                    request.getTaskName(),
                    request.getTaskType()
            );

            sendResponse(exchange, 201, TaskJson.convert(task));

        } catch (JsonProcessingException e) {

            sendResponse(exchange, 400,
                    "{\"error\":\"Invalid JSON request\"}");

        } catch (IllegalArgumentException e) {

            String error = objectMapper.writeValueAsString(
                    Map.of("error", e.getMessage())
            );

            sendResponse(exchange, 400, error);
        }
    }

    private void handleExecution(HttpExchange exchange) throws IOException {

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {

            sendResponse(exchange, 405,
                    "{\"error\":\"Method not allowed\"}");
            return;
        }

        boolean started = manager.startParallelExecution(
                WORKER_COUNT,
                SCHEDULING_STRATEGY
        );

        if (!started) {

            sendResponse(exchange, 409,
                    "{\"error\":\"Task execution is already in progress\"}");
            return;
        }

        String response = objectMapper.writeValueAsString(
                Map.of(
                        "status", "ACCEPTED",
                        "message", "Parallel task execution started",
                        "workerCount", WORKER_COUNT,
                        "strategy", SCHEDULING_STRATEGY
                )
        );

        sendResponse(exchange, 202, response);
    }

    private void handleEvents(HttpExchange exchange) throws IOException {

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {

            sendResponse(exchange, 405,
                    "{\"error\":\"Method not allowed\"}");
            return;
        }

        List<TaskEvent> events = manager.getAllEvents();

        StringBuilder json = new StringBuilder("[");

        for (int i = 0; i < events.size(); i++) {

            json.append(EventJson.convert(events.get(i)));

            if (i < events.size() - 1) {
                json.append(",");
            }
        }

        json.append("]");

        sendResponse(exchange, 200, json.toString());
    }

   
private void handleWorkers(HttpExchange exchange) throws IOException {

    if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
        sendResponse(exchange, 405,
                "{\"error\":\"Method not allowed\"}");
        return;
    }

    List<Map<String, Object>> workerData = new java.util.ArrayList<>();

    for (var worker : manager.getAllWorkers()) {

        Map<String, Object> workerMap = new java.util.LinkedHashMap<>();

        workerMap.put("workerId", worker.getWorkerId());
        workerMap.put("threadName", worker.getThreadName());
        workerMap.put("status", worker.getStatus());
        workerMap.put("currentTaskId", worker.getCurrentTaskId());
        workerMap.put("currentTaskName", worker.getCurrentTaskName());
        workerMap.put("tasksAssigned", worker.getTasksAssigned());
        workerMap.put("tasksCompleted", worker.getTasksCompleted());
        workerMap.put("tasksFailed", worker.getTasksFailed());
        workerMap.put("lastUpdated", worker.getLastUpdated().toString());

        workerData.add(workerMap);
    }

    String response = objectMapper.writeValueAsString(workerData);

    sendResponse(exchange, 200, response);
}


    private void handleHealth(HttpExchange exchange) throws IOException {

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {

            sendResponse(exchange, 405,
                    "{\"error\":\"Method not allowed\"}");
            return;
        }

        sendResponse(exchange, 200,
                "{\"status\":\"UP\",\"application\":\"TaskStorm\"}");
    }

    private void sendResponse(
            HttpExchange exchange,
            int statusCode,
            String response
    ) throws IOException {

        byte[] data = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type", "application/json; charset=UTF-8"
        );

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Origin", "*"
        );

        exchange.sendResponseHeaders(statusCode, data.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(data);
        }
    }
}
