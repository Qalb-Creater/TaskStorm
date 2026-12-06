
const API_BASE_URL = 'http://localhost:8080/api';

async function apiRequest(endpoint, options = {}) {
  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    headers: {
      'Content-Type': 'application/json',
      ...options.headers,
    },
    ...options,
  });

  if (!response.ok) {
    const message = await response.text();
    throw new Error(message || `API error: ${response.status}`);
  }

  if (response.status === 204) return null;

  return response.json();
}

export const api = {
  // Dashboard
  getHealth: () => apiRequest('/health'),
  getSystem: () => apiRequest('/system'),
  getWorkers: () => apiRequest('/workers'),
  getTasks: () => apiRequest('/tasks'),
  getEvents: () => apiRequest('/events'),
  getExecutionMetrics: () => apiRequest('/metrics/execution'),
  getSchedulerStats: () => apiRequest('/scheduler/stats'),

  // Task execution
  executeTasks: () =>
    apiRequest('/tasks/execute', { method: 'POST' }),

  submitTask: (taskName, taskType) =>
    apiRequest('/tasks', {
      method: 'POST',
      body: JSON.stringify({ taskName, taskType }),
    }),

  // Custom Java execution
  executeCustomJava: (taskName, javaCode) =>
    apiRequest('/code/execute', {
      method: 'POST',
      body: JSON.stringify({ taskName, javaCode }),
    }),

  executePartitioned: (taskId, start, end, workerCount) =>
    apiRequest('/tasks/execute-partitioned', {
      method: 'POST',
      body: JSON.stringify({ taskId, start, end, workerCount }),
    }),

  runBenchmark: (size, workerCount) =>
    apiRequest('/benchmark', {
      method: 'POST',
      body: JSON.stringify({ size, workerCount }),
    }),

  // Performance experiments
  runConcurrency: (size, workers) =>
    apiRequest('/experiments/concurrency', {
      method: 'POST',
      body: JSON.stringify({ size, workers }),
    }),

  runCache: (capacity, operations) =>
    apiRequest('/experiments/cache', {
      method: 'POST',
      body: JSON.stringify({ capacity, operations }),
    }),

  runLocality: (size) =>
    apiRequest('/experiments/locality', {
      method: 'POST',
      body: JSON.stringify({ size }),
    }),

  getCudaResults: () => apiRequest('/experiments/cuda'),

  // Execution analytics
  getAnalyticsHistory: () => apiRequest('/analytics/history'),
  getAnalyticsStats: () => apiRequest('/analytics/stats'),

  // Reports
  getCSVReport: () => apiRequest('/reports/csv'),
  getJSONReport: () => apiRequest('/reports/json'),

  // Priority queue
  submitPriorityTask: (task, priority) =>
    apiRequest('/priority/submit', {
      method: 'POST',
      body: JSON.stringify({ task, priority }),
    }),

  getNextPriorityTask: () => apiRequest('/priority/next'),
  getPriorityStatus: () => apiRequest('/priority/status'),

  // Distributed nodes
  getDistributedWorkers: () =>
    apiRequest('/distributed/workers'),

  registerDistributedWorker: (nodeId, host, port) =>
    apiRequest('/distributed/workers', {
      method: 'POST',
      body: JSON.stringify({ nodeId, host, port }),
    }),

  sendHeartbeat: (nodeId) =>
    apiRequest('/distributed/heartbeat', {
      method: 'POST',
      body: JSON.stringify({ nodeId }),
    }),
};
