
import { useState, useEffect, useCallback } from 'react'
import {
  Activity, BarChart3, Cpu, Gauge, LayoutDashboard,
  ListTodo, Network, Radio, Server, Settings, Shield,
  Terminal, Bell, Search, RefreshCw, ChevronDown,
  Zap, CheckCircle2, Clock3, AlertTriangle, Menu, X,
  Layers
} from 'lucide-react'
import { api } from './services/api'
import './App.css'

const navigation = [
  { section: 'MAIN' },
  { name: 'Overview', icon: LayoutDashboard },
  { name: 'Live Execution', icon: Radio },
  { name: 'Task Console', icon: ListTodo },
  { name: 'Worker Nodes', icon: Server },
  { name: 'Execution Timeline', icon: Activity },
  { name: 'Event Logs', icon: Terminal },
  { section: 'MONITORING' },
  { name: 'System Monitor', icon: Cpu },
  { name: 'Performance Lab', icon: BarChart3 },
  { section: 'PROJECT' },
  { name: 'About TaskStorm', icon: Shield },
]

function App() {
  const [activePage, setActivePage] = useState('Overview')
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const [health, setHealth] = useState(null)
  const [system, setSystem] = useState(null)
  const [workers, setWorkers] = useState([])
  const [tasks, setTasks] = useState([])
  const [events, setEvents] = useState([])
  const [execution, setExecution] = useState(null)
  const [scheduler, setScheduler] = useState(null)
  const [connected, setConnected] = useState(false)
  const [lastUpdated, setLastUpdated] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const loadDashboard = useCallback(async () => {
    const results = await Promise.allSettled([
      api.getHealth(),
      api.getSystem(),
      api.getWorkers(),
      api.getTasks(),
      api.getEvents(),
      api.getExecutionMetrics(),
      api.getSchedulerStats(),
    ])

    const [
      healthResult,
      systemResult,
      workersResult,
      tasksResult,
      eventsResult,
      executionResult,
      schedulerResult,
    ] = results

    if (healthResult.status === 'fulfilled') {
      setHealth(healthResult.value)
      setConnected(healthResult.value.status === 'RUNNING')
      setError('')
    } else {
      setConnected(false)
      setError('Cannot connect to the TaskStorm backend.')
    }

    if (systemResult.status === 'fulfilled') {
      setSystem(systemResult.value)
    }

    if (workersResult.status === 'fulfilled') {
      setWorkers(Array.isArray(workersResult.value) ? workersResult.value : [])
    }

    if (tasksResult.status === 'fulfilled') {
      setTasks(Array.isArray(tasksResult.value) ? tasksResult.value : [])
    }

    if (eventsResult.status === 'fulfilled') {
      setEvents(Array.isArray(eventsResult.value) ? eventsResult.value : [])
    }

    if (executionResult.status === 'fulfilled') {
      setExecution(executionResult.value)
    }

    if (schedulerResult.status === 'fulfilled') {
      setScheduler(schedulerResult.value)
    }

    setLastUpdated(new Date())
    setLoading(false)
  }, [])

  useEffect(() => {
    loadDashboard()
    const interval = setInterval(loadDashboard, 5000)
    return () => clearInterval(interval)
  }, [loadDashboard])

  const pageDescriptions = {
    'Live Execution': 'Monitor task scheduling and parallel worker execution.',
    'Task Console': 'Submit and manage computational tasks.',
    'Worker Nodes': 'Monitor worker availability and workload distribution.',
    'Execution Timeline': 'Explore task execution and concurrency over time.',
    'Event Logs': 'Inspect task lifecycle events and system activity.',
    'System Monitor': 'Monitor real system resources and process metrics.',
    'Performance Lab': 'Explore CUDA, cache and memory locality experiments.',
    'About TaskStorm': 'Project architecture, objectives and technology stack.',
  }

  return (
    <div className="app-shell">
      {sidebarOpen && (
        <div className="mobile-overlay" onClick={() => setSidebarOpen(false)} />
      )}

      <aside className={`sidebar ${sidebarOpen ? 'sidebar-open' : ''}`}>
        <div className="brand">
          <div className="brand-icon">
            <Zap size={23} fill="currentColor" />
          </div>
          <div>
            <div className="brand-name">TASKSTORM</div>
            <div className="brand-subtitle">DISTRIBUTED ENGINE</div>
          </div>
          <button className="mobile-close" onClick={() => setSidebarOpen(false)}>
            <X size={19} />
          </button>
        </div>

        <div className="nav-container">
          {navigation.map((item, index) =>
            item.section ? (
              <div className="nav-section" key={`${item.section}-${index}`}>
                {item.section}
              </div>
            ) : (
              <button
                key={item.name}
                className={`nav-item ${activePage === item.name ? 'active' : ''}`}
                onClick={() => {
                  setActivePage(item.name)
                  setSidebarOpen(false)
                }}
              >
                <item.icon size={18} />
                <span>{item.name}</span>
                {item.name === 'Live Execution' && <span className="live-dot" />}
              </button>
            )
          )}
        </div>

        <div className="sidebar-bottom">
          <div className="connection-card">
            <span
              className="connection-dot"
              style={{ background: connected ? '#22c55e' : '#ef4444' }}
            />
            <div>
              <div className="connection-title">Backend status</div>
              <div className="connection-subtitle">
                {connected ? 'Connected · Port 8080' : 'Disconnected'}
              </div>
            </div>
          </div>

          <div className="profile">
            <div className="avatar">TS</div>
            <div className="profile-info">
              <strong>TaskStorm Admin</strong>
              <span>Project workspace</span>
            </div>
            <Settings size={17} />
          </div>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <button className="menu-button" onClick={() => setSidebarOpen(true)}>
            <Menu size={21} />
          </button>

          <div className="breadcrumb">
            TaskStorm <span>/</span> <strong>{activePage}</strong>
          </div>

          <div className="topbar-actions">
            <div className="search-box">
              <Search size={16} />
              <input placeholder="Search anything..." />
            </div>

            <div className="top-status">
              <span
                className="connection-dot"
                style={{ background: connected ? '#22c55e' : '#ef4444' }}
              />
              {connected ? 'API Connected' : 'API Disconnected'}
            </div>

            <button className="icon-button" title="Notifications">
              <Bell size={19} />
            </button>

            <button className="user-menu">
              AS <ChevronDown size={14} />
            </button>
          </div>
        </header>
<div className="page-content">
       {activePage === 'Overview' ? (
  <Overview
    health={health}
    system={system}
    workers={workers}
    tasks={tasks}
    events={events}
    execution={execution}
    scheduler={scheduler}
    connected={connected}
    loading={loading}
    error={error}
    lastUpdated={lastUpdated}
    onRefresh={loadDashboard}
  />
) : (
  <TaskStormPages
    page={activePage}
    health={health}
    system={system}
    workers={workers}
    tasks={tasks}
    events={events}
    execution={execution}
    onRefresh={loadDashboard}
  />
)}

          <footer className="footer">
            <span>
              TASKSTORM ENGINE <span className="footer-version">v1.0.0</span>
            </span>
            <span>Intelligent Distributed Computing Platform</span>
          </footer>
        </div>
      </main>
    </div>
  )
}

function Overview({
  health,
  system,
  workers,
  tasks,
  events,
  execution,
  scheduler,
  connected,
  loading,
  error,
  lastUpdated,
  onRefresh,
}) {
  const metrics = [
    {
      title: 'Total Tasks',
      value: execution?.totalTasks ?? tasks.length,
      detail: 'Actual submitted tasks',
      icon: Layers,
      color: 'purple',
    },
    {
      title: 'Completed Tasks',
      value: execution?.completedTasks ?? 0,
      detail: 'Successfully completed',
      icon: CheckCircle2,
      color: 'green',
    },
    {
      title: 'Active Workers',
      value: workers.length,
      detail: 'Registered worker records',
      icon: Server,
      color: 'cyan',
    },
    {
      title: 'Process CPU',
      value: system ? `${Number(system.processCpuUsagePercent).toFixed(1)}%` : '—',
      detail: 'TaskStorm process usage',
      icon: Cpu,
      color: 'blue',
    },
    {
      title: 'Avg Execution Time',
      value: execution
        ? `${Number(execution.averageTaskExecutionTimeMs).toFixed(2)} ms`
        : '—',
      detail: 'Average task duration',
      icon: Clock3,
      color: 'purple',
    },
    {
      title: 'Failed Tasks',
      value: execution?.failedTasks ?? 0,
      detail: 'Failed executions',
      icon: AlertTriangle,
      color: 'red',
    },
  ]

  return (
    <>
      <div className="page-heading">
        <div>
          <div className="eyebrow">CONTROL CENTER / OVERVIEW</div>
          <h1>System Overview</h1>
          <p>
            Live information from the TaskStorm distributed computing backend.
          </p>
        </div>

        <button className="secondary-button" onClick={onRefresh}>
          <RefreshCw size={15} /> Refresh
        </button>
      </div>

      {error && (
        <div className="demo-notice">
          <AlertTriangle size={16} />
          <span>{error} Check that the Java server is running on port 8080.</span>
        </div>
      )}

      <div className="demo-notice">
        <Activity size={16} />
        <span>
          <strong>{connected ? 'Live backend data:' : 'Waiting for backend:'}</strong>
          {' '}Dashboard data refreshes automatically every 5 seconds.
          {lastUpdated && ` Last updated: ${lastUpdated.toLocaleTimeString()}`}
        </span>
      </div>

      <div className="metrics-grid">
        {metrics.map((metric) => (
          <div className="metric-card" key={metric.title}>
            <div className="metric-top">
              <span>{metric.title}</span>
              <div className={`metric-icon ${metric.color}`}>
                <metric.icon size={19} />
              </div>
            </div>
            <div className="metric-value">{metric.value}</div>
            <div className="metric-detail">{metric.detail}</div>
          </div>
        ))}
      </div>

      <div className="dashboard-grid">
        <section className="panel activity-panel">
          <div className="panel-header">
            <div>
              <h2>Task Execution Activity</h2>
              <p>Live execution statistics</p>
            </div>
            <span className="small-select">Live API</span>
          </div>

          <div className="chart-area">
            {execution?.totalTasks > 0 ? (
              <div className="activity-summary">
                <div>
                  <strong>{execution.completedTasks}</strong>
                  <span>Completed</span>
                </div>
                <div>
                  <strong>{execution.runningTasks}</strong>
                  <span>Running</span>
                </div>
                <div>
                  <strong>{execution.pendingTasks}</strong>
                  <span>Pending</span>
                </div>
                <div>
                  <strong>{execution.failedTasks}</strong>
                  <span>Failed</span>
                </div>
              </div>
            ) : (
              <div className="empty-state">
                <Activity size={28} />
                <strong>No execution history yet</strong>
                <span>Submit and execute tasks to populate these statistics.</span>
              </div>
            )}
          </div>
        </section>

        <section className="panel scheduler-panel">
          <div className="panel-header">
            <div>
              <h2>Scheduler Engine</h2>
              <p>Backend scheduling configuration</p>
            </div>
            <div className={`status-pill ${connected ? 'success' : ''}`}>
              {connected ? 'ACTIVE' : 'OFFLINE'}
            </div>
          </div>

          <div className="scheduler-icon">
            <Network size={26} />
          </div>
          <h3>{health?.schedulingStrategy ?? '—'}</h3>
          <p className="scheduler-description">
            Current task assignment strategy reported by the backend.
          </p>

          <div className="scheduler-stats">
            <div>
              <span>Configured workers</span>
              <strong>{health?.workerCount ?? 0}</strong>
            </div>
            <div>
              <span>Assigned tasks</span>
              <strong>
                {workers.reduce(
                  (sum, worker) => sum + (Number(worker.tasksAssigned) || 0),
                  0
                )}
              </strong>
            </div>
          </div>

          <div className="strategy-tags">
            <span>Round Robin</span>
            <span>Least Loaded</span>
          </div>
        </section>

        <section className="panel workers-panel">
          <div className="panel-header">
            <div>
              <h2>Worker Distribution</h2>
              <p>Actual registered worker records</p>
            </div>
            <span className="status-pill">
              {workers.length} WORKERS
            </span>
          </div>

          <div className="worker-list">
            {workers.length > 0 ? (
              workers.map((worker, index) => (
                <div className="worker-row" key={worker.workerId || index}>
                  <div className="worker-symbol">
                    <Server size={17} />
                  </div>

                  <div className="worker-main">
                    <strong>{worker.workerId || `Worker ${index + 1}`}</strong>
                    <span>
                      {worker.tasksAssigned ?? 0} assigned ·{' '}
                      {worker.tasksCompleted ?? 0} completed
                    </span>
                  </div>

                  <span className={`worker-status ${
                    String(worker.status || 'idle').toLowerCase()
                  }`}>
                    {worker.status || 'UNKNOWN'}
                  </span>
                </div>
              ))
            ) : (
              <div className="empty-state">
                <Server size={25} />
                <strong>No worker records</strong>
                <span>Workers will appear here when registered by the backend.</span>
              </div>
            )}
          </div>
        </section>

        <section className="panel pipeline-panel">
          <div className="panel-header">
            <div>
              <h2>Execution Pipeline</h2>
              <p>Task processing workflow</p>
            </div>
          </div>

          <div className="pipeline">
            {[
              ['SUBMIT', 'Task submission'],
              ['ENGINE', 'Task management'],
              ['SCHEDULER', 'Worker assignment'],
              ['EXECUTE', 'Parallel execution'],
              ['COMPLETE', 'Task completed'],
            ].map((step, index) => (
              <div className="pipeline-step" key={step[0]}>
                <div className={`pipeline-node node-${index}`}>
                  <span>{index + 1}</span>
                </div>
                <strong>{step[0]}</strong>
                <small>{step[1]}</small>
                {index !== 4 && <div className="pipeline-line" />}
              </div>
            ))}
          </div>
        </section>

        <section className="panel events-panel">
          <div className="panel-header">
            <div>
              <h2>Recent Events</h2>
              <p>Backend task lifecycle activity</p>
            </div>
            <span className="text-link">{events.length} events</span>
          </div>

          
<div className="event-list">
  {events.length > 0 ? (
    events.slice(-5).reverse().map((event) => (
      <div className="event-row" key={event.eventId}>
        <span
          className={`event-indicator ${
            event.eventType === 'TASK_COMPLETED'
              ? 'green'
              : event.eventType === 'TASK_STARTED'
              ? 'purple'
              : event.eventType === 'TASK_ASSIGNED'
              ? 'blue'
              : 'orange'
          }`}
        />

        <div className="event-content">
          <strong>
            {(event.eventType || 'TASK_EVENT').replaceAll('_', ' ')}
          </strong>

          <span>
            {event.taskName || 'Unknown task'} — {event.message || 'No details available'}
          </span>

          <small>
            {event.workerName || 'Scheduler'} ·{' '}
            {event.timestamp
              ? new Date(event.timestamp).toLocaleTimeString()
              : 'Time unavailable'}
          </small>
        </div>
      </div>
    ))
  ) : (
    <div className="empty-state">
      No events yet. Submit and execute tasks to see live activity.
    </div>
  )}
</div>

        </section>

        <section className="panel">
          <div className="panel-header">
            <div>
              <h2>System Resources</h2>
              <p>Live laptop monitoring</p>
            </div>
            <Cpu size={20} />
          </div>

          {system ? (
            <div className="resource-details">
              <div>
                <span>Operating system</span>
                <strong>{system.operatingSystem}</strong>
              </div>
              <div>
                <span>Logical processors</span>
                <strong>{system.logicalProcessors}</strong>
              </div>
              <div>
                <span>Memory usage</span>
                <strong>{Number(system.memoryUsagePercent).toFixed(1)}%</strong>
              </div>
              <div>
                <span>Used memory</span>
                <strong>{Number(system.usedMemoryMB).toFixed(0)} MB</strong>
              </div>
            </div>
          ) : (
            <p>{loading ? 'Loading system information...' : 'System data unavailable.'}</p>
          )}
        </section>
      </div>
    </>
  )
}


function TaskStormPages({
  page,
  health,
  system,
  workers,
  tasks,
  events,
  execution,
  onRefresh,
}) {
  const [taskName, setTaskName] = useState('')
  const [taskType, setTaskType] = useState('SUM')
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState('')
  const [taskError, setTaskError] = useState('')
  const [concurrency, setConcurrency] = useState(null)
  const [cacheResult, setCacheResult] = useState(null)
  const [locality, setLocality] = useState(null)
  const [cuda, setCuda] = useState(null)
  const [analytics, setAnalytics] = useState(null)
  const [history, setHistory] = useState([])

  const [priorityTaskName, setPriorityTaskName] = useState('')
  const [priorityTaskType, setPriorityTaskType] = useState('SUM')
  const [priority, setPriority] = useState('MEDIUM')
  const [priorityResult, setPriorityResult] = useState(null)
  const [priorityStatus, setPriorityStatus] = useState(null)

  const [distributedWorkers, setDistributedWorkers] = useState([])
  const [nodeId, setNodeId] = useState('Node-1')
  const [nodeHost, setNodeHost] = useState('127.0.0.1')
  const [nodePort, setNodePort] = useState(9091)

    const runConcurrencyExperiment = async () => {
    try {
      setBusy(true)
      setTaskError('')
      const result = await api.runConcurrency(500000, 4)
      setConcurrency(result)
    } catch (error) {
      setTaskError(error.message)
    } finally {
      setBusy(false)
    }
  }

  const runCacheExperiment = async () => {
    try {
      setBusy(true)
      setTaskError('')
      const result = await api.runCache(50, 10000)
      setCacheResult(result)
    } catch (error) {
      setTaskError(error.message)
    } finally {
      setBusy(false)
    }
  }

  const runLocalityExperiment = async () => {
    try {
      setBusy(true)
      setTaskError('')
      const result = await api.runLocality(500000)
      setLocality(result)
    } catch (error) {
      setTaskError(error.message)
    } finally {
      setBusy(false)
    }
  }

  const loadPerformanceData = async () => {
    const results = await Promise.allSettled([
      api.getCudaResults(),
      api.getAnalyticsStats(),
      api.getAnalyticsHistory(),
      api.getPriorityStatus(),
      api.getDistributedWorkers(),
    ])

    if (results[0].status === 'fulfilled') setCuda(results[0].value)
    if (results[1].status === 'fulfilled') setAnalytics(results[1].value)
    if (results[2].status === 'fulfilled') {
      const data = results[2].value
      setHistory(Array.isArray(data) ? data : data.history || [])
    }
    if (results[3].status === 'fulfilled') setPriorityStatus(results[3].value)
    if (results[4].status === 'fulfilled') {
      const data = results[4].value
      setDistributedWorkers(Array.isArray(data) ? data : data.workers || [])
    }
  }

  const submitPriorityTask = async () => {
    try {
      setTaskError('')
      const task = {
        taskName: priorityTaskName,
        taskType: priorityTaskType,
      }
      const result = await api.submitPriorityTask(task, priority)
      setPriorityResult(result)
      setPriorityTaskName('')
      const status = await api.getPriorityStatus()
      setPriorityStatus(status)
    } catch (error) {
      setTaskError(error.message)
    }
  }

  const retrievePriorityTask = async () => {
    try {
      setTaskError('')
      const result = await api.getNextPriorityTask()
      setPriorityResult(result)
      const status = await api.getPriorityStatus()
      setPriorityStatus(status)
    } catch (error) {
      setPriorityResult({ message: 'Queue is empty or no task is available.' })
    }
  }

  const registerDistributedNode = async () => {
    try {
      setTaskError('')
      await api.registerDistributedWorker(nodeId, nodeHost, Number(nodePort))
      const data = await api.getDistributedWorkers()
      setDistributedWorkers(Array.isArray(data) ? data : data.workers || [])
    } catch (error) {
      setTaskError(error.message)
    }
  }

  const sendNodeHeartbeat = async () => {
    try {
      setTaskError('')
      await api.sendHeartbeat(nodeId)
      const data = await api.getDistributedWorkers()
      setDistributedWorkers(Array.isArray(data) ? data : data.workers || [])
    } catch (error) {
      setTaskError(error.message)
    }
  }
    useEffect(() => {
    if (
      page === 'Performance Lab' ||
      page === 'Worker Nodes' ||
      page === 'Task Console'
    ) {
      loadPerformanceData()
    }
  }, [page])

  const panelStyle = {
    background: 'var(--panel, #171a2b)',
    border: '1px solid var(--border, #292d43)',
    borderRadius: '12px',
    padding: '20px',
    marginBottom: '18px',
  }

  const headingStyle = {
    display: 'flex',
    justifyContent: 'space-between',
    alignItems: 'center',
    flexWrap: 'wrap',
    gap: '12px',
    marginBottom: '20px',
  }

  const buttonStyle = {
    padding: '10px 17px',
    borderRadius: '8px',
    border: 'none',
    background: '#7657e8',
    color: 'white',
    cursor: 'pointer',
    fontWeight: 600,
  }

  const cellStyle = {
    padding: '12px',
    textAlign: 'left',
    borderBottom: '1px solid #303348',
    fontSize: '13px',
  }

  async function submitTask(e) {
    e.preventDefault()
    setBusy(true)
    setMessage('')
    setTaskError('')

    try {
      const response = await fetch('http://localhost:8080/api/tasks', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ taskName, taskType }),
      })

      if (!response.ok) throw new Error('Task submission failed')

      const result = await response.json()
      setMessage(`Task submitted successfully: ${result.taskName || taskName}`)
      setTaskName('')
      await onRefresh()
    } catch (err) {
      setTaskError(err.message)
    } finally {
      setBusy(false)
    }
  }

  async function executeTasks() {
    setBusy(true)
    setMessage('')
    setTaskError('')

    try {
      const response = await fetch('http://localhost:8080/api/tasks/execute', {
        method: 'POST',
      })

      if (!response.ok) throw new Error('Task execution failed')

      const result = await response.json()
      setMessage(result.message || 'Parallel execution started')
      setTimeout(onRefresh, 1200)
      setTimeout(onRefresh, 3500)
    } catch (err) {
      setTaskError(err.message)
    } finally {
      setBusy(false)
    }
  }

  const heading = {
    'Live Execution': 'Live Task Execution',
    'Task Console': 'Task Management Console',
    'Worker Nodes': 'Distributed Worker Nodes',
    'Execution Timeline': 'Execution Timeline',
    'Event Logs': 'System Event Logs',
    'System Monitor': 'System Resource Monitor',
    'Performance Lab': 'Performance Laboratory',
    'About TaskStorm': 'About TaskStorm',
  }[page]

  const descriptions = {
    'Live Execution': 'Monitor actual task execution and worker distribution.',
    'Task Console': 'Submit computational tasks and start parallel execution.',
    'Worker Nodes': 'Inspect the four configured backend worker threads.',
    'Execution Timeline': 'Review task lifecycle events from the backend.',
    'Event Logs': 'Inspect recorded scheduler and worker events.',
    'System Monitor': 'Live system and TaskStorm process information.',
    'Performance Lab': 'Recorded CUDA, cache and memory locality experiments.',
    'About TaskStorm': 'Architecture, objectives and technologies.',
  }

  const completed = tasks.filter(t => t.status === 'COMPLETED').length
  const running = tasks.filter(t => t.status === 'RUNNING').length
  const pending = tasks.filter(t => t.status === 'PENDING').length

  return (
    <>
      <div className="page-heading">
        <div>
          <div className="eyebrow">TASKSTORM / WORKSPACE</div>
          <h1>{heading}</h1>
          <p>{descriptions[page]}</p>
        </div>
        <button style={buttonStyle} onClick={onRefresh}>
          <RefreshCw size={15} /> Refresh Data
        </button>
      </div>

      {message && <div className="demo-notice">{message}</div>}
      {taskError && <div className="demo-notice">{taskError}</div>}

      
      
{page === 'Task Console' && (
  <>
    <section style={panelStyle}>
      <h2>Submit New Computational Task</h2>
      <form onSubmit={submitTask}>
        <div style={{ display: 'grid', gap: '15px', maxWidth: '550px' }}>
          <label>
            Task Name
            <input
              value={taskName}
              onChange={e => setTaskName(e.target.value)}
              placeholder="Example: Matrix-Test-01"
              required
              style={{ display: 'block', width: '100%', padding: '12px', marginTop: '7px', borderRadius: '7px' }}
            />
          </label>
          <label>
            Task Type
            <select
              value={taskType}
              onChange={e => setTaskType(e.target.value)}
              style={{ display: 'block', width: '100%', padding: '12px', marginTop: '7px', borderRadius: '7px' }}
            >
              <option value="SUM">SUM</option>
              <option value="MULTIPLICATION">MULTIPLICATION</option>
              <option value="COUNT">COUNT</option>
            </select>
          </label>
          <button disabled={busy} style={buttonStyle}>
            {busy ? 'Please wait...' : 'Submit Task'}
          </button>
        </div>
      </form>
    </section>

    <section style={panelStyle}>
      <h2>Parallel Execution Control</h2>
      <p>Start execution of all pending tasks using the configured backend workers.</p>
      <button disabled={busy || pending === 0} onClick={executeTasks} style={buttonStyle}>
        <Zap size={16} /> Execute Pending Tasks ({pending})
      </button>
    </section>

    <section style={panelStyle}>
      <h2>Priority Task Queue</h2>
      <p>Submit tasks with HIGH, MEDIUM or LOW priority. The queue retrieves the highest-priority available task first.</p>

      <div style={{ display: 'grid', gap: '15px', maxWidth: '550px' }}>
        <label>
          Task Name
          <input
            value={priorityTaskName}
            onChange={e => setPriorityTaskName(e.target.value)}
            placeholder="Enter priority task name"
            style={{ display: 'block', width: '100%', padding: '12px', marginTop: '7px', borderRadius: '7px' }}
          />
        </label>

        <label>
          Task Type
          <select
            value={priorityTaskType}
            onChange={e => setPriorityTaskType(e.target.value)}
            style={{ display: 'block', width: '100%', padding: '12px', marginTop: '7px', borderRadius: '7px' }}
          >
            <option value="SUM">SUM</option>
            <option value="MULTIPLICATION">MULTIPLICATION</option>
            <option value="COUNT">COUNT</option>
          </select>
        </label>

        <label>
          Priority Level
          <select
            value={priority}
            onChange={e => setPriority(e.target.value)}
            style={{ display: 'block', width: '100%', padding: '12px', marginTop: '7px', borderRadius: '7px' }}
          >
            <option value="HIGH">HIGH</option>
            <option value="MEDIUM">MEDIUM</option>
            <option value="LOW">LOW</option>
          </select>
        </label>

        <button
          disabled={!priorityTaskName.trim()}
          onClick={submitPriorityTask}
          style={buttonStyle}
        >
          Add to Priority Queue
        </button>

        <button onClick={retrievePriorityTask} style={buttonStyle}>
          Retrieve Next Priority Task
        </button>
      </div>

      {priorityStatus && (
        <div style={{ marginTop: '20px' }}>
          <h3>Queue Status</h3>
          <pre style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>
            {JSON.stringify(priorityStatus, null, 2)}
          </pre>
        </div>
      )}

      {priorityResult && (
        <div style={{ marginTop: '20px' }}>
          <h3>Latest Queue Result</h3>
          <pre style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>
            {JSON.stringify(priorityResult, null, 2)}
          </pre>
        </div>
      )}
    </section>

    {taskError && (
      <section style={panelStyle}>
        <p style={{ color: '#dc2626' }}>{taskError}</p>
      </section>
    )}

    <TaskTable tasks={tasks} cellStyle={cellStyle} />
  </>
)}

      {page === 'Live Execution' && (
        <>
          <div className="metrics-grid">
            <Metric title="Total Tasks" value={tasks.length} />
            <Metric title="Completed" value={completed} />
            <Metric title="Running" value={running} />
            <Metric title="Pending" value={pending} />
          </div>

          
<section style={panelStyle}>
  <style>{`
    @keyframes flowPulse {
      0%, 100% { opacity: .35; transform: scaleX(.7); }
      50% { opacity: 1; transform: scaleX(1); }
    }
    @keyframes nodePulse {
      0%, 100% { box-shadow: 0 0 0 0 rgba(129, 100, 255, 0); }
      50% { box-shadow: 0 0 18px 4px rgba(129, 100, 255, .35); }
    }
    .ts-flow-line {
      height: 3px;
      flex: 1;
      min-width: 15px;
      background: #51418c;
      transform-origin: left;
    }
    .ts-flow-line.active {
      background: linear-gradient(90deg, #8062ed, #35d5bd);
      animation: flowPulse 1.2s infinite;
    }
    .ts-flow-node {
      border: 1px solid #51418c;
      border-radius: 12px;
      padding: 15px 10px;
      text-align: center;
      background: #202039;
      min-width: 0;
      flex: 1;
    }
    .ts-flow-node.running {
      border-color: #987cff;
      animation: nodePulse 1.5s infinite;
    }
    .ts-worker-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(145px, 1fr));
      gap: 12px;
      margin-top: 20px;
    }
  `}</style>

  <div className="panel-header">
    <div>
      <h2>Live Distributed Execution Flow</h2>
      <p>Real-time scheduler and worker activity from the backend</p>
    </div>
    <span className="status-pill">
      {execution?.executionInProgress ? 'EXECUTING' : 'MONITORING'}
    </span>
  </div>

  <div style={{
    display: 'flex',
    alignItems: 'center',
    gap: '8px',
    marginTop: '25px',
    flexWrap: 'nowrap'
  }}>
    <div className="ts-flow-node">
      <div style={{fontSize: '25px'}}>📥</div>
      <strong>Task Queue</strong>
      <p style={{fontSize: '12px', opacity: .7}}>
        {pending} pending
      </p>
    </div>

    <div className={`ts-flow-line ${execution?.executionInProgress ? 'active' : ''}`} />

    <div className="ts-flow-node">
      <div style={{fontSize: '25px'}}>⚙️</div>
      <strong>Scheduler</strong>
      <p style={{fontSize: '12px', opacity: .7}}>
        {health?.schedulingStrategy || 'ROUND_ROBIN'}
      </p>
    </div>

    <div className={`ts-flow-line ${execution?.executionInProgress ? 'active' : ''}`} />

    <div className="ts-flow-node">
      <div style={{fontSize: '25px'}}>📊</div>
      <strong>Results</strong>
      <p style={{fontSize: '12px', opacity: .7}}>
        {completed} completed
      </p>
    </div>
  </div>

  <h3 style={{marginTop: '28px'}}>Worker Execution Nodes</h3>
  <p style={{fontSize: '12px', opacity: .7}}>
    Tasks are assigned independently to available worker threads.
  </p>

  <div className="ts-worker-grid">
    {workers.map((worker, i) => {
      const status = String(worker.status || 'IDLE').toUpperCase()
      const isRunning = status.includes('RUNNING') || status.includes('BUSY')
      const isFailed = status.includes('FAILED')
      const isCompleted = Number(worker.tasksCompleted) > 0

      const nodeColor = isRunning
        ? '#a78bfa'
        : isFailed
          ? '#f87171'
          : isCompleted
            ? '#34d399'
            : '#94a3b8'

      return (
        <div
          key={worker.workerId || i}
          className={`ts-flow-node ${isRunning ? 'running' : ''}`}
          style={{borderColor: nodeColor}}
        >
          <div style={{fontSize: '27px', marginBottom: '8px'}}>🖥️</div>
          <strong>{worker.workerId || `Worker ${i + 1}`}</strong>

          <div style={{
            color: nodeColor,
            fontWeight: 700,
            fontSize: '12px',
            margin: '9px 0'
          }}>
            ● {status}
          </div>

          <div style={{fontSize: '12px', opacity: .8}}>
            Assigned: {worker.tasksAssigned || 0}
          </div>
          <div style={{fontSize: '12px', opacity: .8}}>
            Completed: {worker.tasksCompleted || 0}
          </div>
          <div style={{fontSize: '12px', opacity: .8}}>
            Failed: {worker.tasksFailed || 0}
          </div>

          <div style={{
            marginTop: '10px',
            fontSize: '11px',
            color: '#c4b5fd',
            overflowWrap: 'anywhere'
          }}>
            {worker.currentTaskName || 'No active task'}
          </div>
        </div>
      )
    })}
  </div>

  <div style={{
    marginTop: '22px',
    padding: '12px',
    borderRadius: '8px',
    background: '#202039',
    fontSize: '12px',
    display: 'flex',
    gap: '18px',
    flexWrap: 'wrap'
  }}>
    <span style={{color: '#a78bfa'}}>● Running</span>
    <span style={{color: '#34d399'}}>● Completed work</span>
    <span style={{color: '#94a3b8'}}>● Idle</span>
    <span style={{color: '#f87171'}}>● Failed</span>
  </div>
</section>


          <TaskTable tasks={tasks} cellStyle={cellStyle} />
        </>
      )}

      
{page === 'Worker Nodes' && (
  <>
    <div className="metrics-grid">
      {workers.map((worker, i) => (
        <section style={panelStyle} key={worker.workerId || i}>
          <Server size={24} />
          <h2>{worker.workerId || `Worker ${i + 1}`}</h2>
          <p>{worker.threadName || 'Backend worker thread'}</p>
          <h3>{worker.status || 'UNKNOWN'}</h3>
          <p>Assigned tasks: {worker.tasksAssigned || 0}</p>
          <p>Completed tasks: {worker.tasksCompleted || 0}</p>
          <p>Failed tasks: {worker.tasksFailed || 0}</p>
          <p>Current task: {worker.currentTaskName || 'None'}</p>
        </section>
      ))}
      {!workers.length && <p>No worker records available. Execute tasks first.</p>}
    </div>

    <section style={panelStyle}>
      <h2>Distributed Worker Registry</h2>
      <p>Register distributed worker nodes and send heartbeat signals to monitor their availability.</p>

      <div style={{ display: 'grid', gap: '15px', maxWidth: '550px' }}>
        <label>
          Node ID
          <input
            value={nodeId}
            onChange={e => setNodeId(e.target.value)}
            placeholder="Node-1"
            style={{ display: 'block', width: '100%', padding: '12px', marginTop: '7px', borderRadius: '7px' }}
          />
        </label>

        <label>
          Host Address
          <input
            value={nodeHost}
            onChange={e => setNodeHost(e.target.value)}
            placeholder="127.0.0.1"
            style={{ display: 'block', width: '100%', padding: '12px', marginTop: '7px', borderRadius: '7px' }}
          />
        </label>

        <label>
          Port
          <input
            type="number"
            value={nodePort}
            onChange={e => setNodePort(e.target.value)}
            placeholder="9091"
            style={{ display: 'block', width: '100%', padding: '12px', marginTop: '7px', borderRadius: '7px' }}
          />
        </label>

        <button
          disabled={!nodeId.trim() || !nodeHost.trim()}
          onClick={registerDistributedNode}
          style={buttonStyle}
        >
          Register Distributed Node
        </button>

        <button
          disabled={!nodeId.trim()}
          onClick={sendNodeHeartbeat}
          style={buttonStyle}
        >
          Send Node Heartbeat
        </button>

        <button onClick={loadPerformanceData} style={buttonStyle}>
          Refresh Distributed Nodes
        </button>
      </div>
    </section>

    <section style={panelStyle}>
      <h2>Registered Distributed Nodes</h2>

      {distributedWorkers.length > 0 ? (
        <div style={{ overflowX: 'auto' }}>
          <table style={{ width: '100%', borderCollapse: 'collapse' }}>
            <thead>
              <tr>
                <th style={cellStyle}>Node ID</th>
                <th style={cellStyle}>Host</th>
                <th style={cellStyle}>Port</th>
                <th style={cellStyle}>Status</th>
              </tr>
            </thead>
            <tbody>
              {distributedWorkers.map((node, i) => (
                <tr key={node.nodeId || node.workerId || i}>
                  <td style={cellStyle}>{node.nodeId || node.workerId || 'N/A'}</td>
                  <td style={cellStyle}>{node.host || 'N/A'}</td>
                  <td style={cellStyle}>{node.port || 'N/A'}</td>
                  <td style={cellStyle}>{node.status || 'UNKNOWN'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <p>No distributed nodes registered yet.</p>
      )}
    </section>

    {taskError && (
      <section style={panelStyle}>
        <p style={{ color: '#dc2626' }}>{taskError}</p>
      </section>
    )}
  </>
)}


      {(page === 'Execution Timeline' || page === 'Event Logs') && (
        <section style={panelStyle}>
          <h2>{page === 'Event Logs' ? 'Recorded Backend Events' : 'Task Lifecycle Timeline'}</h2>
          {events.length ? (
            [...events].reverse().map((event, i) => (
              <div key={event.eventId || i} style={{
                padding: '14px 8px',
                borderBottom: '1px solid #303348',
                display: 'grid',
                gridTemplateColumns: 'minmax(120px, 1fr) 2fr',
                gap: '12px',
              }}>
                <div>
                  <strong>{(event.eventType || 'EVENT').replaceAll('_', ' ')}</strong>
                  <small style={{ display: 'block', opacity: 0.7 }}>
                    {event.timestamp ? new Date(event.timestamp).toLocaleTimeString() : 'Time unavailable'}
                  </small>
                </div>
                <div>
                  <strong>{event.taskName || 'System event'}</strong>
                  <p>{event.message}</p>
                  <small>{event.workerName || 'Scheduler'}</small>
                </div>
              </div>
            ))
          ) : <p>No events recorded yet.</p>}
        </section>
      )}

      {page === 'System Monitor' && (
        <section style={panelStyle}>
          <h2>Live System Information</h2>
          {system ? (
            <div className="resource-details">
              {Object.entries({
                'Operating System': system.operatingSystem,
                Architecture: system.architecture,
                'Java Version': system.javaVersion,
                'Logical Processors': system.logicalProcessors,
                'CPU Usage': `${Number(system.processCpuUsagePercent).toFixed(2)}%`,
                'Memory Usage': `${Number(system.memoryUsagePercent).toFixed(2)}%`,
                'Used Memory': `${system.usedMemoryMB} MB`,
                'Free Memory': `${system.freeMemoryMB} MB`,
                'Total Memory': `${system.totalMemoryMB} MB`,
                'JVM Heap': `${system.jvmHeapUsedMB} MB`,
                'Process ID': system.processId,
                Uptime: `${system.uptimeSeconds} seconds`,
              }).map(([label, value]) => (
                <div key={label}>
                  <span>{label}</span>
                  <strong>{value ?? 'Unavailable'}</strong>
                </div>
              ))}
            </div>
          ) : <p>System information unavailable. Check backend connection.</p>}
        </section>
      )}

     
{page === 'Performance Lab' && (
  <>
    <section style={panelStyle}>
      <h2>Parallel Concurrency Experiment</h2>
      <p>Compare sequential and parallel task execution using multiple workers.</p>
      <button style={buttonStyle} onClick={runConcurrencyExperiment} disabled={busy}>
        Run Concurrency Experiment
      </button>

      {concurrency && (
        <div className="resource-details">
          <div><span>Sequential Time</span><strong>{concurrency.sequentialTimeMs ?? concurrency.sequentialTime ?? 'N/A'} ms</strong></div>
          <div><span>Parallel Time</span><strong>{concurrency.parallelTimeMs ?? concurrency.parallelTime ?? 'N/A'} ms</strong></div>
          <div><span>Workers</span><strong>{concurrency.workers ?? 'N/A'}</strong></div>
          <div><span>Results Match</span><strong>{String(concurrency.resultsMatch ?? 'N/A')}</strong></div>
        </div>
      )}
    </section>

    <section style={panelStyle}>
      <h2>Cache Replacement Algorithms</h2>
      <p>Run FIFO and LRU cache simulations and compare cache performance.</p>
      <button style={buttonStyle} onClick={runCacheExperiment} disabled={busy}>
        Run Cache Experiment
      </button>

      {cacheResult && (
        <pre style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>
          {JSON.stringify(cacheResult, null, 2)}
        </pre>
      )}
    </section>

    <section style={panelStyle}>
      <h2>Memory Locality Experiment</h2>
      <p>Compare sequential and randomized memory access performance.</p>
      <button style={buttonStyle} onClick={runLocalityExperiment} disabled={busy}>
        Run Memory Locality Experiment
      </button>

     {locality && (
  <div className="resource-details">
    <div>
      <span>Sequential Access</span>
      <strong>{locality.sequentialAccessMs} ms</strong>
    </div>
    <div>
      <span>Random Access</span>
      <strong>{locality.randomAccessMs} ms</strong>
    </div>
    <div>
      <span>Array Size</span>
      <strong>{locality.arraySize.toLocaleString()}</strong>
    </div>
    <div>
      <span>Results Match</span>
      <strong>{String(locality.resultsMatch)}</strong>
    </div>
    <div>
      <span>Sequential Checksum</span>
      <strong>{locality.sequentialChecksum.toLocaleString()}</strong>
    </div>
    <div>
      <span>Random Checksum</span>
      <strong>{locality.randomChecksum.toLocaleString()}</strong>
    </div>
  </div>
)}
    </section>

    <section style={panelStyle}>
      <h2>CUDA GPU vs CPU Experiments</h2>
      <p>Previously recorded Google Colab GPU experiment results. These are not live laptop GPU measurements.</p>
      <button style={buttonStyle} onClick={loadPerformanceData}>
        Refresh CUDA Results
      </button>
      {cuda && (
        <pre style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>
          {JSON.stringify(cuda, null, 2)}
        </pre>
      )}
    </section>

    <section style={panelStyle}>
      <h2>Execution Analytics</h2>
      <p>Statistics collected from completed and failed task executions.</p>

      {analytics && (
        <div className="resource-details">
          <div><span>Total Executions</span><strong>{analytics.totalExecutions ?? 'N/A'}</strong></div>
          <div><span>Failed Executions</span><strong>{analytics.failedExecutions ?? analytics.failed ?? 'N/A'}</strong></div>
          <div><span>Fastest Execution</span><strong>{analytics.fastestExecutionMs ?? analytics.fastest ?? 'N/A'} ms</strong></div>
          <div><span>Success Rate</span><strong>{analytics.successRate ?? 'N/A'}%</strong></div>
        </div>
      )}

      <h3>Execution History</h3>
      {history.length > 0 ? (
        <pre style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>
          {JSON.stringify(history, null, 2)}
        </pre>
      ) : (
        <p>No execution history available yet. Execute tasks to collect analytics.</p>
      )}

      <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap' }}>
        <a href="http://localhost:8080/api/reports/csv" target="_blank" rel="noreferrer">
          Download CSV Report
        </a>
        <a href="http://localhost:8080/api/reports/json" target="_blank" rel="noreferrer">
          Download JSON Report
        </a>
      </div>
    </section>

    {taskError && (
      <section style={panelStyle}>
        <p style={{ color: '#dc2626' }}>{taskError}</p>
      </section>
    )}
  </>
)}


      {page === 'About TaskStorm' && (
        <>
          <section style={panelStyle}>
            <h2>Intelligent Distributed Task Scheduling Platform</h2>
            <p>TaskStorm demonstrates computational task submission, scheduling, distribution across worker threads, parallel execution, event tracking and system monitoring.</p>
          </section>
          <section style={panelStyle}>
            <h2>System Architecture</h2>
            <div className="pipeline">
              {['React Dashboard', 'Java REST API', 'Task Manager', 'Round Robin Scheduler', 'Worker Threads', 'Execution Results'].map((item, i) => (
                <div className="pipeline-step" key={item}>
                  <div className={`pipeline-node node-${i % 5}`}><span>{i + 1}</span></div>
                  <strong>{item}</strong>
                </div>
              ))}
            </div>
          </section>
          <section style={panelStyle}>
            <h2>Technology Stack</h2>
            <div className="strategy-tags">
              {['Java', 'React', 'Vite', 'REST API', 'Multithreading', 'Round Robin', 'CUDA', 'C++', 'Python', 'GitHub'].map(x => <span key={x}>{x}</span>)}
            </div>
          </section>
        </>
      )}
    </>
  )
}

function Metric({ title, value }) {
  return (
    <div className="metric-card">
      <div className="metric-top"><span>{title}</span></div>
      <div className="metric-value">{value}</div>
    </div>
  )
}

function TaskTable({ tasks, cellStyle }) {
  return (
    <section style={{
      background: 'var(--panel, #171a2b)',
      border: '1px solid var(--border, #292d43)',
      borderRadius: '12px',
      padding: '20px',
      marginBottom: '18px',
      overflowX: 'auto',
    }}>
      <h2>Task Records</h2>
      <table style={{ width: '100%', borderCollapse: 'collapse' }}>
        <thead>
          <tr>
            {['Task Name', 'Task ID', 'Status', 'Result', 'Execution Time'].map(x => (
              <th key={x} style={cellStyle}>{x}</th>
            ))}
          </tr>
        </thead>
        <tbody>
          {tasks.map((task, i) => (
            <tr key={task.taskId || i}>
              <td style={cellStyle}>{task.taskName}</td>
              <td style={cellStyle}>{task.taskId || '—'}</td>
              <td style={cellStyle}>{task.status}</td>
              <td style={cellStyle}>{task.result || '—'}</td>
              <td style={cellStyle}>{task.executionTime ?? '—'} ms</td>
            </tr>
          ))}
          {!tasks.length && (
            <tr><td style={cellStyle} colSpan="5">No tasks submitted yet.</td></tr>
          )}
        </tbody>
      </table>
    </section>
  )
}

export default App
