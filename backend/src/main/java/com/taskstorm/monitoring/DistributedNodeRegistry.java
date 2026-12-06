
package com.taskstorm.monitoring;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class DistributedNodeRegistry {

    private static class Node {
        String nodeId;
        String host;
        int port;
        String status;
        long lastHeartbeat;

        Node(String nodeId, String host, int port) {
            this.nodeId = nodeId;
            this.host = host;
            this.port = port;
            this.status = "ONLINE";
            this.lastHeartbeat = System.currentTimeMillis();
        }
    }

    private final Map<String, Node> nodes = new ConcurrentHashMap<>();

    private final ScheduledExecutorService monitor =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread thread = new Thread(r, "Node-Heartbeat-Monitor");
                thread.setDaemon(true);
                return thread;
            });

    public DistributedNodeRegistry() {
        monitor.scheduleAtFixedRate(
                this::checkHeartbeats, 3, 3, TimeUnit.SECONDS
        );
    }

    public Map<String, Object> register(
            String nodeId, String host, int port
    ) {
        if (nodeId == null || nodeId.isBlank()
                || host == null || host.isBlank()
                || port < 1 || port > 65535) {
            throw new IllegalArgumentException("Invalid node details");
        }

        Node node = nodes.compute(nodeId, (id, existing) -> {
            if (existing == null) {
                return new Node(nodeId, host, port);
            }
            existing.host = host;
            existing.port = port;
            existing.status = "ONLINE";
            existing.lastHeartbeat = System.currentTimeMillis();
            return existing;
        });

        return toMap(node);
    }

    public boolean heartbeat(String nodeId) {
        Node node = nodes.get(nodeId);

        if (node == null) {
            return false;
        }

        node.lastHeartbeat = System.currentTimeMillis();
        node.status = "ONLINE";
        return true;
    }

    public List<Map<String, Object>> getAllNodes() {
        List<Map<String, Object>> result = new ArrayList<>();

        for (Node node : nodes.values()) {
            result.add(toMap(node));
        }

        return result;
    }

    private Map<String, Object> toMap(Node node) {
        return Map.of(
                "nodeId", node.nodeId,
                "host", node.host,
                "port", node.port,
                "status", node.status,
                "lastHeartbeat", node.lastHeartbeat
        );
    }

    private void checkHeartbeats() {
        long now = System.currentTimeMillis();

        for (Node node : nodes.values()) {
            if (now - node.lastHeartbeat > 10_000) {
                node.status = "OFFLINE";
            }
        }
    }

    public void shutdown() {
        monitor.shutdownNow();
    }
}
