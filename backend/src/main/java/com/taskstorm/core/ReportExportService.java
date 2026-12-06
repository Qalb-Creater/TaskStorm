
package com.taskstorm.core;

import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import com.fasterxml.jackson.databind.ObjectMapper;

public class ReportExportService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public String exportCSV(List<Map<String, Object>> records) {

        String[] columns = {
                "taskId",
                "taskName",
                "taskType",
                "executionTimeMs",
                "status",
                "timestamp"
        };

        StringJoiner csv = new StringJoiner("\n");

        csv.add(String.join(",", columns));

        for (Map<String, Object> record : records) {
            StringJoiner row = new StringJoiner(",");

            for (String column : columns) {
                Object value = record.getOrDefault(column, "");
                row.add(escapeCSV(String.valueOf(value)));
            }

            csv.add(row.toString());
        }

        return csv.toString();
    }

    public String exportJSON(List<Map<String, Object>> records) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(records);
        } catch (Exception e) {
            throw new RuntimeException("Could not generate JSON report", e);
        }
    }

    private String escapeCSV(String value) {
        if (value.contains(",")
                || value.contains("\"")
                || value.contains("\n")) {

            return "\"" + value.replace("\"", "\"\"") + "\"";
        }

        return value;
    }
}
