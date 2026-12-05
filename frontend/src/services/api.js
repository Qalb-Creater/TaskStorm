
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
    throw new Error(`API error: ${response.status}`);
  }

  return response.json();
}

export const api = {
  getHealth: () => apiRequest('/health'),
  getSystem: () => apiRequest('/system'),
  getWorkers: () => apiRequest('/workers'),
  getTasks: () => apiRequest('/tasks'),
  getEvents: () => apiRequest('/events'),
  getExecutionMetrics: () => apiRequest('/metrics/execution'),
  getSchedulerStats: () => apiRequest('/scheduler/stats'),

  executeTasks: () =>
    apiRequest('/tasks/execute', {
      method: 'POST',
    }),

  submitTask: (taskName, taskType) =>
    apiRequest('/tasks', {
      method: 'POST',
      body: JSON.stringify({ taskName, taskType }),
    }),

  runBenchmark: (size, workerCount) =>
    apiRequest('/benchmark', {
      method: 'POST',
      body: JSON.stringify({ size, workerCount }),
    }),
};
