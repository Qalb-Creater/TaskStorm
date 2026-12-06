import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  Activity, BarChart3, Cpu, LayoutDashboard, ListTodo, Network,
  Radio, Server, Shield, Terminal, Bell, Search, RefreshCw,
  Zap, CheckCircle2, Clock3, AlertTriangle, Menu, X, Layers,
  Play, Plus, ArrowUpRight, ArrowDownRight, Gauge, GitBranch,
  Database, Download, Settings, Monitor, ChevronRight, FlaskConical,
  FileText, CircleHelp, Command, Timer, HardDrive, Workflow, MemoryStick
} from 'lucide-react'
import { api } from './services/api'
import LiveExecutionModal from './components/LiveExecutionModal'
import './App.css'

const navigation = [
  { section: 'WORKSPACE', items: [
    { id: 'overview', label: 'Overview', icon: LayoutDashboard },
    { id: 'execution', label: 'Live execution', icon: Activity },
    { id: 'tasks', label: 'Task console', icon: ListTodo },
    { id: 'workers', label: 'Worker nodes', icon: Server },
  ]},
  { section: 'OBSERVABILITY', items: [
    { id: 'timeline', label: 'Execution timeline', icon: Workflow },
    { id: 'events', label: 'Event logs', icon: Radio },
    { id: 'system', label: 'System monitor', icon: Monitor },
  ]},
  { section: 'ENGINEERING', items: [
    { id: 'performance', label: 'Performance lab', icon: FlaskConical },
    { id: 'about', label: 'About TaskStorm', icon: Shield },
  ]},
]

const pageInfo = {
  overview: ['Workspace overview', 'A live operational view of your distributed task scheduler.'],
  execution: ['Live execution', 'Inspect task progress, worker activity and execution flow.'],
  tasks: ['Task console', 'Submit workloads and inspect task lifecycle records.'],
  workers: ['Worker nodes', 'Review worker availability and task distribution.'],
  timeline: ['Execution timeline', 'Follow the lifecycle of submitted tasks and scheduler events.'],
  events: ['Event logs', 'Review execution events reported by the Java backend.'],
  system: ['System monitor', 'Inspect system metrics exposed by the backend.'],
  performance: ['Performance lab', 'Run experiments for concurrency, cache behaviour and workload locality.'],
  about: ['About TaskStorm', 'An intelligent distributed task scheduling and parallel computing platform.'],
}

const safeArray = value => Array.isArray(value) ? value : []
const statusOf = value => String(value || 'UNKNOWN').toUpperCase()
const formatNumber = value => Number.isFinite(Number(value)) ? Number(value).toLocaleString() : '—'
const formatTime = value => value ? new Date(value).toLocaleTimeString() : '—'
const formatDate = value => value ? new Date(value).toLocaleString() : '—'

function getErrorMessage(error) {
  return error?.message || 'The requested data is currently unavailable.'
}

function MetricCard({ label, value, detail, icon: Icon, tone = 'blue', trend }) {
  return (
    <article className={`metric-card tone-${tone}`}>
      <div className="metric-card-top">
        <span>{label}</span>
        <span className="metric-icon"><Icon size={18} /></span>
      </div>
      <div className="metric-value">{value}</div>
      <div className="metric-card-bottom">
        <span>{detail}</span>
        {trend && <span className="metric-trend">{trend}</span>}
      </div>
    </article>
  )
}

function SectionHeading({ eyebrow, title, description, action }) {
  return (
    <div className="section-heading">
      <div>
        {eyebrow && <div className="eyebrow">{eyebrow}</div>}
        <h2>{title}</h2>
        {description && <p>{description}</p>}
      </div>
      {action}
    </div>
  )
}

function StatusPill({ status }) {
  const value = statusOf(status)
  const tone = ['UP', 'ONLINE', 'COMPLETED', 'ACTIVE', 'SUCCESS'].includes(value)
    ? 'success'
    : ['RUNNING', 'BUSY', 'PROCESSING', 'IN_PROGRESS'].includes(value)
      ? 'info'
      : ['FAILED', 'ERROR', 'OFFLINE'].includes(value)
        ? 'danger'
        : ['PENDING', 'QUEUED', 'WAITING', 'IDLE'].includes(value)
          ? 'warning'
          : 'neutral'

  return <span className={`status-pill status-${tone}`}><i />{value.replaceAll('_', ' ')}</span>
}

function EmptyState({ icon: Icon = Database, title, description }) {
  return (
    <div className="empty-state">
      <span className="empty-state-icon"><Icon size={22} /></span>
      <strong>{title}</strong>
      <p>{description}</p>
    </div>
  )
}

function DataNotice({ children, type = 'info' }) {
  return <div className={`data-notice notice-${type}`}>
    {type === 'error' ? <AlertTriangle size={16} /> : <CircleHelp size={16} />}
    <span>{children}</span>
  </div>
}

function Panel({ title, subtitle, action, children, className = '' }) {
  return (
    <section className={`panel ${className}`}>
      <div className="panel-heading">
        <div>
          <h3>{title}</h3>
          {subtitle && <p>{subtitle}</p>}
        </div>
        {action}
      </div>
      {children}
    </section>
  )
}

function SimpleBar({ value, max = 100, tone = 'blue' }) {
  const width = Math.max(0, Math.min(100, max > 0 ? (Number(value) / max) * 100 : 0))
  return <div className="simple-bar"><span className={`bar-${tone}`} style={{ width: `${width}%` }} /></div>
}

export default function App() {
  const [activePage, setActivePage] = useState('overview')
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const [modalOpen, setModalOpen] = useState(false)
  const [searchTerm, setSearchTerm] = useState('')
  const [refreshing, setRefreshing] = useState(false)

  const [health, setHealth] = useState(null)
  const [system, setSystem] = useState(null)
  const [workers, setWorkers] = useState([])
  const [tasks, setTasks] = useState([])
  const [events, setEvents] = useState([])
  const [executionMetrics, setExecutionMetrics] = useState(null)
  const [schedulerStats, setSchedulerStats] = useState(null)

  const [dataErrors, setDataErrors] = useState({})
  const [lastUpdated, setLastUpdated] = useState(null)

  const [taskName, setTaskName] = useState('')
  const [taskType, setTaskType] = useState('SUM')
  const [submittingTask, setSubmittingTask] = useState(false)
  const [taskMessage, setTaskMessage] = useState('')

  const [experiment, setExperiment] = useState('benchmark')
  const [benchmarkSize, setBenchmarkSize] = useState('100000')
  const [workerCount, setWorkerCount] = useState('4')
  const [cacheCapacity, setCacheCapacity] = useState('1000')
  const [cacheOperations, setCacheOperations] = useState('5000')
  const [experimentResult, setExperimentResult] = useState(null)
  const [experimentError, setExperimentError] = useState('')
  const [runningExperiment, setRunningExperiment] = useState(false)
  const [cudaResults, setCudaResults] = useState(null)

  const loadDashboard = useCallback(async (showSpinner = false) => {
    if (showSpinner) setRefreshing(true)

    const requests = await Promise.allSettled([
      api.getHealth(),
      api.getSystem(),
      api.getWorkers(),
      api.getTasks(),
      api.getEvents(),
      api.getExecutionMetrics(),
      api.getSchedulerStats(),
    ])

    const read = index => requests[index].status === 'fulfilled'
      ? requests[index].value
      : null

    const errors = {}
    const keys = ['health', 'system', 'workers', 'tasks', 'events', 'metrics', 'scheduler']
    requests.forEach((result, index) => {
      if (result.status === 'rejected') {
        errors[keys[index]] = getErrorMessage(result.reason)
      }
    })

    setHealth(read(0))
    setSystem(read(1))
    setWorkers(safeArray(read(2)))
    setTasks(safeArray(read(3)))
    setEvents(safeArray(read(4)))
    setExecutionMetrics(read(5))
    setSchedulerStats(read(6))
    setDataErrors(errors)
    setLastUpdated(new Date())
    setRefreshing(false)
  }, [])

  useEffect(() => {
    loadDashboard()
    const timer = setInterval(() => loadDashboard(), 5000)
    return () => clearInterval(timer)
  }, [loadDashboard])

  useEffect(() => {
    if (activePage !== 'performance') return
    let active = true
    api.getCudaResults()
      .then(result => { if (active) setCudaResults(result) })
      .catch(() => { if (active) setCudaResults(null) })
    return () => { active = false }
  }, [activePage])

  const completedTasks = tasks.filter(task => statusOf(task.status) === 'COMPLETED').length
  const runningTasks = tasks.filter(task => statusOf(task.status) === 'RUNNING').length
  const pendingTasks = tasks.filter(task => ['PENDING', 'QUEUED'].includes(statusOf(task.status))).length
  const failedTasks = tasks.filter(task => statusOf(task.status) === 'FAILED').length
  const activeWorkers = workers.filter(worker => /RUNNING|BUSY|ACTIVE/i.test(worker.status || '')).length

  const filteredTasks = useMemo(() => {
    const term = searchTerm.trim().toLowerCase()
    if (!term) return tasks
    return tasks.filter(task =>
      `${task.taskName || ''} ${task.taskType || ''} ${task.taskId || ''} ${task.status || ''}`
        .toLowerCase().includes(term)
    )
  }, [tasks, searchTerm])

  const selectPage = page => {
    setActivePage(page)
    setSidebarOpen(false)
  }

  const submitTask = async event => {
    event.preventDefault()
    if (!taskName.trim()) {
      setTaskMessage('Enter a task name before submitting.')
      return
    }

    setSubmittingTask(true)
    setTaskMessage('')
    try {
      await api.submitTask(taskName.trim(), taskType)
      setTaskName('')
      setTaskMessage('Task submitted successfully.')
      await loadDashboard()
    } catch (error) {
      setTaskMessage(`Unable to submit task: ${getErrorMessage(error)}`)
    } finally {
      setSubmittingTask(false)
    }
  }


const executeTasks = async () => {
  setSubmittingTask(true);
  setTaskMessage('');

  try {
    await api.executeTasks();

    setTaskMessage(
      'Execution started successfully. Monitor task distribution and worker activity in the Live Execution window.'
    );

    setModalOpen(true);
    await loadDashboard();
  } catch (error) {
    setTaskMessage(
      `Execution request failed: ${getErrorMessage(error)}`
    );
  } finally {
    setSubmittingTask(false);
  }
};


  const runExperiment = async event => {
    event.preventDefault()
    setRunningExperiment(true)
    setExperimentError('')
    setExperimentResult(null)

    try {
      let result
      if (experiment === 'benchmark') {
        result = await api.runBenchmark(Number(benchmarkSize), Number(workerCount))
      } else if (experiment === 'concurrency') {
        result = await api.runConcurrency(Number(benchmarkSize), Number(workerCount))
      } else if (experiment === 'cache') {
        result = await api.runCache(Number(cacheCapacity), Number(cacheOperations))
      } else {
        result = await api.runLocality(Number(benchmarkSize))
      }
      setExperimentResult(result)
      await loadDashboard()
    } catch (error) {
      setExperimentError(getErrorMessage(error))
    } finally {
      setRunningExperiment(false)
    }
  }

  const downloadReport = async format => {
    try {
      const result = format === 'csv' ? await api.getCSVReport() : await api.getJSONReport()
      const content = typeof result === 'string' ? result : JSON.stringify(result, null, 2)
      const blob = new Blob([content], { type: format === 'csv' ? 'text/csv' : 'application/json' })
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = `taskstorm-report.${format}`
      link.click()
      URL.revokeObjectURL(url)
    } catch (error) {
      setTaskMessage(`Report unavailable: ${getErrorMessage(error)}`)
    }
  }

  const currentPage = pageInfo[activePage]

  return (
    <div className="taskstorm-app">
      {sidebarOpen && <button className="mobile-scrim" onClick={() => setSidebarOpen(false)} aria-label="Close navigation" />}

      <aside className={`app-sidebar ${sidebarOpen ? 'sidebar-open' : ''}`}>
        <div className="brand-lockup">
          <div className="brand-mark"><Zap size={21} fill="currentColor" /></div>
          <div className="brand-name">taskstorm<span>.</span><small>COMPUTE OPERATIONS</small></div>
          <button className="sidebar-close" onClick={() => setSidebarOpen(false)} aria-label="Close menu"><X size={18} /></button>
        </div>

        <div className="workspace-switcher">
          <div className="workspace-avatar">TS</div>
          <div><strong>TaskStorm Engine</strong><small>Local environment</small></div>
          <ChevronRight size={15} />
        </div>

        <nav className="sidebar-navigation">
          {navigation.map(group => (
            <div className="nav-group" key={group.section}>
              <div className="nav-section-label">{group.section}</div>
              {group.items.map(item => {
                const Icon = item.icon
                return (
                  <button
                    key={item.id}
                    className={`nav-link ${activePage === item.id ? 'active' : ''}`}
                    onClick={() => selectPage(item.id)}
                  >
                    <Icon size={17} strokeWidth={1.9} />
                    <span>{item.label}</span>
                    {item.id === 'events' && events.length > 0 && <small>{events.length}</small>}
                  </button>
                )
              })}
            </div>
          ))}
        </nav>

        <div className="sidebar-bottom">
          <div className="sidebar-status">
            <span className={`connection-indicator ${health ? 'connected' : 'disconnected'}`} />
            <div><strong>{health ? 'Backend reachable' : 'Backend unavailable'}</strong><small>localhost:8080</small></div>
          </div>
          <div className="sidebar-user">
            <div className="user-avatar">PD</div>
            <div><strong>PDC Project</strong><small>Development workspace</small></div>
            <Settings size={16} />
          </div>
        </div>
      </aside>

      <main className="app-main">
        <header className="topbar">
          <div className="topbar-left">
            <button className="mobile-menu" onClick={() => setSidebarOpen(true)} aria-label="Open menu"><Menu size={20} /></button>
            <div className="breadcrumb"><span>TaskStorm</span><ChevronRight size={14} /><strong>{currentPage[0]}</strong></div>
          </div>
          <div className="topbar-actions">
            <div className="backend-status">
              <span className={`connection-indicator ${health ? 'connected' : 'disconnected'}`} />
              {health ? 'Backend connected' : 'Backend disconnected'}
            </div>
            <button className="icon-button" onClick={() => loadDashboard(true)} title="Refresh data" disabled={refreshing}>
              <RefreshCw size={17} className={refreshing ? 'spin' : ''} />
            </button>
            <button className="topbar-live-button" onClick={() => setModalOpen(true)}><span /> Live monitor</button>
          </div>
        </header>

        <div className="page-content">
          <div className="page-title-row">
            <div>
              <div className="page-kicker">TASKSTORM / CONTROL CENTER</div>
              <h1>{currentPage[0]}</h1>
              <p>{currentPage[1]}</p>
            </div>
            <div className="page-title-meta">
              <span className="environment-tag"><span /> LOCAL INSTANCE</span>
              <small>Updated {lastUpdated ? formatTime(lastUpdated) : '—'}</small>
            </div>
          </div>

          {activePage === 'overview' && (
            <OverviewPage
              health={health}
              workers={workers}
              tasks={tasks}
              events={events}
              system={system}
              completed={completedTasks}
              running={runningTasks}
              pending={pendingTasks}
              failed={failedTasks}
              activeWorkers={activeWorkers}
              errors={dataErrors}
              onNavigate={selectPage}
              onOpenMonitor={() => setModalOpen(true)}
            />
          )}

          {activePage === 'execution' && (
            <ExecutionPage
              tasks={tasks}
              workers={workers}
              onOpenMonitor={() => setModalOpen(true)}
              onRefresh={() => loadDashboard(true)}
            />
          )}

          {activePage === 'tasks' && (
            <TasksPage
              tasks={filteredTasks}
              searchTerm={searchTerm}
              setSearchTerm={setSearchTerm}
              taskName={taskName}
              setTaskName={setTaskName}
              taskType={taskType}
              setTaskType={setTaskType}
              submitTask={submitTask}
              executeTasks={executeTasks}
              submitting={submittingTask}
              message={taskMessage}
              onDownload={downloadReport}
            />
          )}

          {activePage === 'workers' && <WorkersPage workers={workers} errors={dataErrors} />}

          {activePage === 'timeline' && <TimelinePage events={events} tasks={tasks} />}

          {activePage === 'events' && <EventsPage events={events} />}

          {activePage === 'system' && <SystemPage system={system} errors={dataErrors} />}

          {activePage === 'performance' && (
            <PerformancePage
              experiment={experiment}
              setExperiment={setExperiment}
              benchmarkSize={benchmarkSize}
              setBenchmarkSize={setBenchmarkSize}
              workerCount={workerCount}
              setWorkerCount={setWorkerCount}
              cacheCapacity={cacheCapacity}
              setCacheCapacity={setCacheCapacity}
              cacheOperations={cacheOperations}
              setCacheOperations={setCacheOperations}
              runExperiment={runExperiment}
              running={runningExperiment}
              result={experimentResult}
              error={experimentError}
              cudaResults={cudaResults}
            />
          )}

          {activePage === 'about' && <AboutPage />}
        </div>

        <footer className="app-footer">
          <span><span className="footer-dot" /> TaskStorm Compute Engine</span>
          <span>Parallel processing · Distributed scheduling · Observability</span>
          <span>Air University · PDC Project</span>
        </footer>
      </main>

      <LiveExecutionModal open={modalOpen} onClose={() => setModalOpen(false)} />
    </div>
  )
}

function OverviewPage({
  health, workers, tasks, events, system, completed, running, pending,
  failed, activeWorkers, errors, onNavigate, onOpenMonitor
}) {
  const recentTasks = [...tasks].slice(-5).reverse()
  const recentEvents = [...events].slice(-6).reverse()
  const total = tasks.length
  const completionRate = total ? Math.round((completed / total) * 100) : 0

  return (
    <div className="page-stack">
      {!health && <DataNotice type="error">Backend health could not be confirmed. Some dashboard sections may be unavailable.</DataNotice>}

      <div className="welcome-banner">
        <div className="welcome-copy">
          <div className="welcome-label"><span /> COMPUTE ENVIRONMENT</div>
          <h2>Good to see you in the control room.</h2>
          <p>Monitor distributed workloads, inspect worker activity and run parallel computing experiments.</p>
          <div className="welcome-actions">
            <button className="button-primary" onClick={() => onNavigate('tasks')}><Plus size={16} /> Submit a task</button>
            <button className="button-secondary" onClick={onOpenMonitor}><Activity size={16} /> Open live monitor</button>
          </div>
        </div>
        <div className="welcome-graphic" aria-hidden="true">
          <div className="orbit orbit-one" /><div className="orbit orbit-two" />
          <div className="orbit-core"><Zap size={34} fill="currentColor" /></div>
          <span className="orbit-node node-one"><Cpu size={17} /></span>
          <span className="orbit-node node-two"><Network size={17} /></span>
          <span className="orbit-node node-three"><Layers size={17} /></span>
        </div>
      </div>

      <div className="metric-grid">
        <MetricCard label="Total tasks" value={formatNumber(total)} detail="Recorded task entries" icon={ListTodo} tone="blue" />
        <MetricCard label="Completed" value={formatNumber(completed)} detail="Successfully completed" icon={CheckCircle2} tone="green" />
        <MetricCard label="Currently running" value={formatNumber(running)} detail="Reported as running" icon={Activity} tone="violet" />
        <MetricCard label="Worker nodes" value={formatNumber(workers.length)} detail={`${activeWorkers} reported active`} icon={Server} tone="orange" />
      </div>

      <div className="overview-grid">
        <Panel title="Task execution" subtitle="Current task states reported by the backend" action={<button className="text-button" onClick={() => onNavigate('tasks')}>View tasks <ArrowUpRight size={14} /></button>}>
          <div className="execution-summary">
            <div className="execution-rate">
              <div className="rate-number">{completionRate}<small>%</small></div>
              <span>Completion rate</span>
            </div>
            <div className="execution-breakdown">
              <div><span className="legend-dot green" />Completed <strong>{completed}</strong></div>
              <div><span className="legend-dot violet" />Running <strong>{running}</strong></div>
              <div><span className="legend-dot orange" />Pending <strong>{pending}</strong></div>
              <div><span className="legend-dot red" />Failed <strong>{failed}</strong></div>
            </div>
          </div>
          <div className="completion-track"><span style={{ width: `${completionRate}%` }} /></div>
          <div className="panel-footnote">{completed} completed out of {total} recorded tasks</div>
        </Panel>

        <Panel title="Backend availability" subtitle="Connection and system metrics">
          <div className="backend-overview">
            <div className="backend-overview-icon"><Server size={22} /></div>
            <div><strong>{health ? 'Service responding' : 'Service unavailable'}</strong><small>Java REST API · localhost:8080</small></div>
            <StatusPill status={health ? 'UP' : 'OFFLINE'} />
          </div>
          <div className="backend-detail-row"><span>Worker records</span><strong>{workers.length}</strong></div>
          <div className="backend-detail-row"><span>Event records</span><strong>{events.length}</strong></div>
          <div className="backend-detail-row"><span>System metrics</span><strong>{system ? 'Available' : 'Not available'}</strong></div>
          {errors.system && <div className="inline-muted">System metrics endpoint did not return data.</div>}
        </Panel>

        <Panel title="Worker distribution" subtitle="Worker status from the Java backend" action={<button className="text-button" onClick={() => onNavigate('workers')}>All workers <ArrowUpRight size={14} /></button>} className="panel-span-two">
          {workers.length ? (
            <div className="worker-overview-grid">
              {workers.slice(0, 4).map((worker, index) => {
                const assigned = Number(worker.tasksAssigned) || 0
                const done = Number(worker.tasksCompleted) || 0
                return (
                  <div className="worker-overview-card" key={worker.workerId || index}>
                    <div className="worker-card-heading"><span className="worker-symbol"><Server size={17} /></span><StatusPill status={worker.status} /></div>
                    <strong>{worker.workerId || `Worker ${index + 1}`}</strong>
                    <div className="worker-mini-stats"><span>Assigned <b>{assigned}</b></span><span>Completed <b>{done}</b></span></div>
                    <SimpleBar value={done} max={Math.max(assigned, 1)} tone="green" />
                  </div>
                )
              })}
            </div>
          ) : <EmptyState icon={Server} title="No worker records" description="Worker information will appear when the backend returns worker records." />}
        </Panel>

        <Panel title="Recent task activity" subtitle="Latest task records" action={<button className="text-button" onClick={() => onNavigate('tasks')}>Open console <ArrowUpRight size={14} /></button>}>
          {recentTasks.length ? (
            <div className="compact-list">
              {recentTasks.map((task, index) => (
                <div className="compact-row" key={task.taskId || index}>
                  <span className="compact-icon"><Command size={15} /></span>
                  <div className="compact-main"><strong>{task.taskName || task.taskType || 'Unnamed task'}</strong><small>{task.taskType || 'Task'} · {String(task.taskId || '').slice(0, 14)}</small></div>
                  <StatusPill status={task.status} />
                </div>
              ))}
            </div>
          ) : <EmptyState icon={ListTodo} title="No tasks yet" description="Submitted task records will be shown here." />}
        </Panel>

        <Panel title="Latest events" subtitle="Recent scheduler and worker events" action={<button className="text-button" onClick={() => onNavigate('events')}>Event log <ArrowUpRight size={14} /></button>}>
          {recentEvents.length ? (
            <div className="event-compact-list">
              {recentEvents.map((event, index) => (
                <div className="event-compact-row" key={event.eventId || index}>
                  <span className="event-marker" />
                  <div><strong>{String(event.eventType || 'EVENT').replaceAll('_', ' ')}</strong><small>{event.message || 'No event description'}</small></div>
                  <time>{formatTime(event.timestamp)}</time>
                </div>
              ))}
            </div>
          ) : <EmptyState icon={Radio} title="No events received" description="Backend event snapshots will appear here." />}
        </Panel>
      </div>
    </div>
  )
}

function ExecutionPage({ tasks, workers, onOpenMonitor, onRefresh }) {
  const completed = tasks.filter(task => statusOf(task.status) === 'COMPLETED').length
  const running = tasks.filter(task => statusOf(task.status) === 'RUNNING').length
  return (
    <div className="page-stack">
      <div className="action-banner">
        <div className="action-banner-icon"><Activity size={22} /></div>
        <div><strong>Execution control room</strong><p>Open the live monitor for auto-refreshing backend snapshots and the execution playback visualizer.</p></div>
        <button className="button-primary" onClick={onOpenMonitor}><Play size={15} /> Open control room</button>
      </div>
      <div className="metric-grid three-columns">
        <MetricCard label="Tasks recorded" value={formatNumber(tasks.length)} detail="Backend task records" icon={ListTodo} />
        <MetricCard label="Completed tasks" value={formatNumber(completed)} detail="Reported completed" icon={CheckCircle2} tone="green" />
        <MetricCard label="Running tasks" value={formatNumber(running)} detail="Reported running" icon={Activity} tone="violet" />
      </div>
      <Panel title="Execution overview" subtitle="Current task and worker snapshots" action={<button className="button-secondary button-small" onClick={onRefresh}><RefreshCw size={14} /> Refresh data</button>}>
        <div className="execution-overview-grid">
          <div><span>Worker records</span><strong>{workers.length}</strong><small>Reported by backend</small></div>
          <div><span>Task records</span><strong>{tasks.length}</strong><small>Current task collection</small></div>
          <div><span>Active workers</span><strong>{workers.filter(worker => /RUNNING|BUSY|ACTIVE/i.test(worker.status || '')).length}</strong><small>Status-based count</small></div>
        </div>
      </Panel>
      <DataNotice>Execution playback illustrates the scheduling lifecycle. Actual worker status and task events are shown separately from backend responses.</DataNotice>
    </div>
  )
}



function TasksPage({
  tasks = [],
  searchTerm,
  setSearchTerm,
  taskName,
  setTaskName,
  taskType,
  setTaskType,
  submitTask,
  executeTasks,
  submitting,
  message,
  onDownload
}) {
  const [javaName, setJavaName] = useState('My Custom Java Program');

  const [javaCode, setJavaCode] = useState(`public class Main {
    public static void main(String[] args) {
        System.out.println("Hello from TaskStorm!");

        int sum = 0;

        for (int i = 1; i <= 100; i++) {
            sum += i;
        }

        System.out.println("Sum = " + sum);
    }
}`);

  const [running, setRunning] = useState(false);
  const [javaTask, setJavaTask] = useState(null);
  const [javaError, setJavaError] = useState('');

  const [javaOutput, setJavaOutput] = useState('');
  const [javaExecutionTime, setJavaExecutionTime] = useState(null);

  async function runCustomJava() {
    if (!javaName.trim() || !javaCode.trim()) {
      setJavaError('Task name and Java code are required.');
      return;
    }

    setRunning(true);
    setJavaError('');
    setJavaOutput('');
    setJavaExecutionTime(null);
    setJavaTask(null);

    try {
      const response = await fetch(
        'http://localhost:8080/api/code/execute',
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json'
          },
          body: JSON.stringify({
            taskName: javaName,
            javaCode: javaCode
          })
        }
      );

      const data = await response.json();

      if (!response.ok) {
        throw new Error(data.error || 'Java submission failed.');
      }

      setJavaTask(data);

      const taskId = data.taskId;
      let attempts = 0;

      const pollTask = async () => {
        try {
          const taskResponse = await fetch(
            'http://localhost:8080/api/tasks'
          );

          if (!taskResponse.ok) {
            throw new Error('Could not retrieve task status.');
          }

          const allTasks = await taskResponse.json();

          const currentTask = allTasks.find(
            task => task.taskId === taskId
          );

          if (currentTask) {
            setJavaTask(currentTask);

            if (
              currentTask.status === 'COMPLETED' ||
              currentTask.status === 'FAILED'
            ) {
              setJavaOutput(currentTask.result || '');

              setJavaExecutionTime(
                currentTask.executionTime ?? 0
              );

              setRunning(false);
              return true;
            }
          }

          return false;
        } catch (error) {
          setJavaError(error.message);
          setRunning(false);
          return true;
        }
      };

      while (attempts < 60) {
        const finished = await pollTask();

        if (finished) return;

        attempts++;

        await new Promise(resolve =>
          setTimeout(resolve, 500)
        );
      }

      setJavaError(
        'Execution is taking longer than expected. Check the task registry.'
      );

      setRunning(false);

    } catch (error) {
      setJavaError(error.message);
      setRunning(false);
    }
  }

  const filteredTasks = tasks.filter(task => {
    const query = (searchTerm || '').toLowerCase();

    return (
      (task.taskName || '').toLowerCase().includes(query) ||
      (task.taskType || '').toLowerCase().includes(query) ||
      (task.taskId || '').toLowerCase().includes(query)
    );
  });

  const inputStyle = {
  width: "100%",
  padding: "12px 14px",
  backgroundColor: "#ffffff",
  color: "#111827",
  border: "1px solid #cbd5e1",
  borderRadius: "8px",
  outline: "none",
  fontSize: "14px",
  boxSizing: "border-box"
};

  const buttonStyle = {
    padding: '10px 17px',
    borderRadius: '8px',
    border: 'none',
    cursor: 'pointer',
    fontWeight: 600,
    fontSize: '13px'
  };

  const panelStyle = {
    background: 'var(--panel, #111827)',
    border: '1px solid var(--border, #334155)',
    borderRadius: '12px',
    padding: '20px',
    marginBottom: '20px',
    color: 'var(--text, #f8fafc)'
  };

  return (
    <div style={{ display: 'grid', gap: '20px' }}>

      {/* EXISTING TASK SUBMISSION */}
      <section style={panelStyle}>
        <h2>Submit a Workload</h2>

        <div style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
          gap: '12px'
        }}>
          <input
            style={inputStyle}
            value={taskName}
            onChange={e => setTaskName(e.target.value)}
            placeholder="Task name"
          />

          <select
            style={inputStyle}
            value={taskType}
            onChange={e => setTaskType(e.target.value)}
          >
            {[
              'SUM',
              'MULTIPLICATION',
              'COUNT',
              'MATRIX_MULTIPLICATION',
              'PRIME_COUNT',
              'ARRAY_SORT',
              'FIBONACCI'
            ].map(type => (
              <option key={type} value={type}>{type}</option>
            ))}
          </select>

          <button
            style={{
              ...buttonStyle,
              background: '#2563eb',
              color: 'white'
            }}
            onClick={submitTask}
            disabled={submitting}
          >
            {submitting ? 'Submitting...' : 'Submit Task'}
          </button>
        </div>

        {message && (
          <p style={{ marginTop: '12px' }}>{message}</p>
        )}
      </section>

      {/* CUSTOM JAVA EDITOR */}
      <section style={{
        ...panelStyle,
        borderColor: '#2563eb'
      }}>
        <div style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          flexWrap: 'wrap',
          gap: '10px'
        }}>
          <div>
            <h2 style={{ margin: 0 }}>Java Code Studio</h2>
            <p style={{ color: '#94a3b8', fontSize: '13px' }}>
              Write, compile and execute Java programs through TaskStorm workers.
            </p>
          </div>

          <span style={{
            background: '#1e3a8a',
            color: '#bfdbfe',
            padding: '6px 10px',
            borderRadius: '6px',
            fontSize: '12px'
          }}>
            CUSTOM_JAVA
          </span>
        </div>

        <label style={{
          display: 'block',
          margin: '16px 0 7px',
          fontSize: '13px'
        }}>
          Program name
        </label>

        <input
          style={inputStyle}
          value={javaName}
          onChange={e => setJavaName(e.target.value)}
          placeholder="Enter program name"
          disabled={running}
        />

        <label style={{
          display: 'block',
          margin: '16px 0 7px',
          fontSize: '13px'
        }}>
          Main.java
        </label>

        <textarea
          value={javaCode}
          onChange={e => setJavaCode(e.target.value)}
          spellCheck={false}
          disabled={running}
          style={{
            ...inputStyle,
            minHeight: '300px',
            resize: 'vertical',
            fontFamily: 'Consolas, monospace',
            fontSize: '13px',
            lineHeight: 1.7,
            background: '#080d18',
            color: '#d1fae5',
            tabSize: 4
          }}
        />

        <div style={{
          display: 'flex',
          gap: '12px',
          marginTop: '14px',
          flexWrap: 'wrap'
        }}>
          <button
            onClick={runCustomJava}
            disabled={running}
            style={{
              ...buttonStyle,
              background: running ? '#475569' : '#2563eb',
              color: 'white',
              opacity: running ? 0.7 : 1
            }}
          >
            {running ? 'Executing...' : '▶ Compile & Run'}
          </button>

          <button
            onClick={() => {
              setJavaCode(`public class Main {
    public static void main(String[] args) {
        System.out.println("Hello from TaskStorm!");
    }
}`);
              setJavaError('');
              setJavaOutput('');
              setJavaTask(null);
              setJavaExecutionTime(null);
            }}
            disabled={running}
            style={{
              ...buttonStyle,
              background: '#334155',
              color: 'white'
            }}
          >
            Reset Code
          </button>
        </div>

        {/* EXECUTION STATUS */}
        {javaTask && (
          <div style={{
            marginTop: '20px',
            padding: '14px',
            background: '#0b1220',
            borderRadius: '8px',
            border: '1px solid #334155'
          }}>
            <h3 style={{ marginTop: 0 }}>Execution Status</h3>

            <p>
              Status: <strong>{javaTask.status}</strong>
            </p>

            <p style={{
              fontSize: '12px',
              color: '#94a3b8',
              overflowWrap: 'anywhere'
            }}>
              Task ID: {javaTask.taskId}
            </p>

            {javaExecutionTime !== null && (
              <p>
                Execution time: <strong>{javaExecutionTime} ms</strong>
              </p>
            )}
          </div>
        )}

        {/* OUTPUT */}
        {javaOutput && (
          <div style={{ marginTop: '18px' }}>
            <h3>Program Output / Execution Result</h3>

            <pre style={{
              background: '#020617',
              color: '#86efac',
              padding: '16px',
              borderRadius: '8px',
              whiteSpace: 'pre-wrap',
              overflowWrap: 'anywhere',
              fontSize: '13px',
              lineHeight: 1.6
            }}>
              {javaOutput}
            </pre>
          </div>
        )}

        {/* ERRORS */}
        {javaError && (
          <div style={{
            marginTop: '16px',
            padding: '14px',
            background: '#450a0a',
            border: '1px solid #991b1b',
            color: '#fecaca',
            borderRadius: '8px'
          }}>
            <strong>Execution Error</strong>
            <pre style={{
              whiteSpace: 'pre-wrap',
              overflowWrap: 'anywhere'
            }}>
              {javaError}
            </pre>
          </div>
        )}

        <p style={{
          color: '#94a3b8',
          fontSize: '12px',
          marginTop: '16px'
        }}>
          For trusted local demonstration code only. This executor is not a secure sandbox.
        </p>
      </section>

      {/* TASK REGISTRY */}
      <section style={panelStyle}>
        <div style={{
          display: 'flex',
          justifyContent: 'space-between',
          flexWrap: 'wrap',
          alignItems: 'center',
          gap: '12px'
        }}>
          <h2>Task Registry</h2>

          <button
  type="button"
  style={{
    ...buttonStyle,
    background: '#2563eb',
    color: '#ffffff',
    display: 'inline-flex',
    alignItems: 'center',
    gap: '8px',
    whiteSpace: 'nowrap',
    opacity: submitting ? 0.7 : 1
  }}
  onClick={executeTasks}
  disabled={submitting}
>
  <Play size={15} />
  {submitting ? 'Executing...' : 'Execute Tasks'}
</button>
        </div>

        <input
          style={{ ...inputStyle, margin: '12px 0' }}
          value={searchTerm}
          onChange={e => setSearchTerm(e.target.value)}
          placeholder="Search tasks..."
        />

        <div style={{ display: 'flex', gap: '8px', marginBottom: '14px' }}>
          <button
            style={{
              ...buttonStyle,
              background: '#334155',
              color: 'white'
            }}
            onClick={() => onDownload?.('csv')}
          >
            Export CSV
          </button>

          <button
            style={{
              ...buttonStyle,
              background: '#334155',
              color: 'white'
            }}
            onClick={() => onDownload?.('json')}
          >
            Export JSON
          </button>
        </div>

        <div style={{ overflowX: 'auto' }}>
          <table style={{
            width: '100%',
            borderCollapse: 'collapse',
            fontSize: '13px'
          }}>
            <thead>
              <tr style={{ textAlign: 'left', borderBottom: '1px solid #475569' }}>
                <th style={{ padding: '10px' }}>Task</th>
                <th style={{ padding: '10px' }}>Type</th>
                <th style={{ padding: '10px' }}>Status</th>
                <th style={{ padding: '10px' }}>Execution Time</th>
              </tr>
            </thead>

            <tbody>
              {filteredTasks.map(task => (
                <tr key={task.taskId} style={{
                  borderBottom: '1px solid #334155'
                }}>
                  <td style={{ padding: '10px' }}>
                    {task.taskName}
                    <div style={{
                      color: '#94a3b8',
                      fontSize: '10px',
                      overflowWrap: 'anywhere'
                    }}>
                      {task.taskId}
                    </div>
                  </td>

                  <td style={{ padding: '10px' }}>
                    {task.taskType}
                  </td>

                  <td style={{ padding: '10px' }}>
                    {task.status}
                  </td>

                  <td style={{ padding: '10px' }}>
                    {task.executionTime ?? 0} ms
                  </td>
                </tr>
              ))}

              {filteredTasks.length === 0 && (
                <tr>
                  <td colSpan="4" style={{
                    padding: '20px',
                    textAlign: 'center',
                    color: '#94a3b8'
                  }}>
                    No tasks found.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}



function WorkersPage({ workers, errors }) {
  return (
    <div className="page-stack">
      <div className="metric-grid three-columns">
        <MetricCard label="Registered workers" value={workers.length} detail="Worker records returned" icon={Server} />
        <MetricCard label="Active workers" value={workers.filter(worker => /RUNNING|BUSY|ACTIVE/i.test(worker.status || '')).length} detail="Based on reported status" icon={Activity} tone="green" />
        <MetricCard label="Idle workers" value={workers.filter(worker => statusOf(worker.status) === 'IDLE').length} detail="Reported idle status" icon={Clock3} tone="orange" />
      </div>
      {errors.workers && <DataNotice type="error">Worker endpoint: {errors.workers}</DataNotice>}
      <Panel title="Worker registry" subtitle="Worker status and task counters reported by the backend">
        {workers.length ? (
          <div className="worker-registry-grid">
            {workers.map((worker, index) => (
              <article className="worker-registry-card" key={worker.workerId || index}>
                <div className="worker-registry-top"><div className="worker-large-icon"><Server size={21} /></div><StatusPill status={worker.status} /></div>
                <h3>{worker.workerId || `Worker ${index + 1}`}</h3>
                <p>{worker.currentTaskName || 'No active task reported'}</p>
                <div className="worker-counter-grid">
                  <div><strong>{formatNumber(worker.tasksAssigned)}</strong><small>Assigned</small></div>
                  <div><strong>{formatNumber(worker.tasksCompleted)}</strong><small>Completed</small></div>
                  <div><strong>{formatNumber(worker.tasksFailed)}</strong><small>Failed</small></div>
                </div>
              </article>
            ))}
          </div>
        ) : <EmptyState icon={Server} title="No worker data available" description="The backend has not returned worker records." />}
      </Panel>
    </div>
  )
}

function TimelinePage({ events, tasks }) {
  const ordered = [...events].reverse()
  return (
    <div className="page-stack">
      <div className="metric-grid three-columns">
        <MetricCard label="Event records" value={events.length} detail="Current backend snapshot" icon={Radio} />
        <MetricCard label="Task records" value={tasks.length} detail="Current task collection" icon={ListTodo} tone="violet" />
        <MetricCard label="Lifecycle types" value={new Set(events.map(event => event.eventType)).size} detail="Distinct event types received" icon={GitBranch} tone="green" />
      </div>
      <Panel title="Execution lifecycle" subtitle="Events in reverse chronological order">
        {ordered.length ? (
          <div className="timeline-list">
            {ordered.map((event, index) => (
              <div className="timeline-item" key={event.eventId || index}>
                <div className="timeline-rail"><span /></div>
                <div className="timeline-content">
                  <div className="timeline-meta"><strong>{String(event.eventType || 'EVENT').replaceAll('_', ' ')}</strong><time>{formatDate(event.timestamp)}</time></div>
                  <p>{event.message || 'No event description returned.'}</p>
                  <div className="timeline-tags"><span>{event.workerName || 'System'}</span>{event.taskName && <span>{event.taskName}</span>}</div>
                </div>
              </div>
            ))}
          </div>
        ) : <EmptyState icon={Workflow} title="No timeline events" description="Task lifecycle events will appear when the backend reports them." />}
      </Panel>
    </div>
  )
}

function EventsPage({ events }) {
  const [filter, setFilter] = useState('ALL')
  const eventTypes = ['ALL', ...new Set(events.map(event => event.eventType).filter(Boolean))]
  const visible = filter === 'ALL' ? events : events.filter(event => event.eventType === filter)
  return (
    <div className="page-stack">
      <div className="task-toolbar">
        <div><h3>Event stream</h3><p>{visible.length} of {events.length} event records</p></div>
        <label className="filter-select"><span>Event type</span><select value={filter} onChange={event => setFilter(event.target.value)}>{eventTypes.map(type => <option key={type} value={type}>{type.replaceAll('_', ' ')}</option>)}</select></label>
      </div>
      <Panel title="Backend event log" subtitle="Event snapshots returned by /api/events" className="flush-panel">
        {visible.length ? (
          <div className="table-scroll"><table className="data-table">
            <thead><tr><th>Event type</th><th>Message</th><th>Worker</th><th>Timestamp</th><th>Event ID</th></tr></thead>
            <tbody>{[...visible].reverse().map((event, index) => (
              <tr key={event.eventId || index}>
                <td><span className="event-type-label">{String(event.eventType || 'EVENT').replaceAll('_', ' ')}</span></td>
                <td>{event.message || '—'}</td>
                <td>{event.workerName || 'System'}</td>
                <td>{formatDate(event.timestamp)}</td>
                <td className="mono-cell">{event.eventId || '—'}</td>
              </tr>
            ))}</tbody>
          </table></div>
        ) : <EmptyState icon={Radio} title="No events match this filter" description="Choose another event type or wait for new backend events." />}
      </Panel>
    </div>
  )
}

function SystemMetricChart({ title, samples, field, color }) {
  const width = 600;
  const height = 170;

  const values = samples
    .map(sample => sample[field])
    .filter(value => value !== null && Number.isFinite(value));

  const latest = values.length ? values[values.length - 1] : null;
  const peak = Math.max(10, ...values);
  const max = Math.max(100, Math.ceil(peak / 10) * 10);

  const points = values.map((value, index) => {
    const x = values.length < 2
      ? width
      : (index / (values.length - 1)) * width;

    const y = height - 12 - (value / max) * (height - 24);

    return `${x},${y}`;
  }).join(' ');

  const lastPoint = points.split(' ').at(-1)?.split(',');

  return (
    <section className="panel" style={{ minWidth: 0 }}>
      <div className="panel-heading">
        <div>
          <h3>{title}</h3>
          <p>Live measurements · Last {samples.length} readings</p>
        </div>

        <strong style={{ color, fontSize: '21px' }}>
          {latest === null ? '—' : `${latest.toFixed(1)}%`}
        </strong>
      </div>

      <svg
        viewBox={`0 0 ${width} ${height}`}
        preserveAspectRatio="none"
        style={{ width: '100%', height: '170px', display: 'block' }}
      >
        {[0, 1, 2, 3, 4].map(line => (
          <line
            key={line}
            x1="0"
            x2={width}
            y1={line * 38 + 8}
            y2={line * 38 + 8}
            stroke="rgba(148,163,184,.2)"
            strokeDasharray="5 5"
          />
        ))}

        {values.length > 1 && (
          <>
            <polyline
              points={points}
              fill="none"
              stroke={color}
              strokeWidth="3"
              strokeLinejoin="round"
              strokeLinecap="round"
            />

            <circle
              cx={lastPoint[0]}
              cy={lastPoint[1]}
              r="5"
              fill={color}
            />
          </>
        )}
      </svg>

      <div style={{
        display: 'flex',
        justifyContent: 'space-between',
        color: '#94a3b8',
        fontSize: '11px'
      }}>
        <span>Oldest reading</span>
        <span>Latest reading</span>
      </div>

      {values.length < 2 && (
        <p style={{ color: '#94a3b8', fontSize: '12px' }}>
          Waiting for more measurements...
        </p>
      )}
    </section>
  );
}


function SystemPage({ system, errors }) {
  const [history, setHistory] = useState([]);

  // Collect a new reading whenever the backend refreshes system data.
  useEffect(() => {
    if (!system) return;

    const sample = {
      time: new Date().toLocaleTimeString(),

      processCpu:
        system.processCpuUsagePercent == null
          ? null
          : Number(system.processCpuUsagePercent),

      cpu:
        system.cpuUsagePercent == null
          ? null
          : Number(system.cpuUsagePercent),

      memory:
        system.memoryUsagePercent == null
          ? null
          : Number(system.memoryUsagePercent),
    };

    setHistory(previous => [
      ...previous,
      sample
    ].slice(-30));

  }, [system]);

  if (!system) {
    return (
      <div className="page-stack">
        <DataNotice type="error">
          System metrics are unavailable. The backend's /api/system endpoint did not return a usable response.
        </DataNotice>

        <Panel
          title="System monitor"
          subtitle="Live process and host measurements"
        >
          <EmptyState
            icon={Cpu}
            title="No system metrics received"
            description={
              errors.system ||
              'The endpoint may not be implemented or the service may be unavailable.'
            }
          />
        </Panel>
      </div>
    );
  }

  const metrics = [
    ['Process CPU usage', system.processCpuUsagePercent, '%', Cpu],
    ['Memory usage', system.memoryUsagePercent, '%', MemoryStick],
    ['System CPU usage', system.cpuUsagePercent, '%', Cpu],
    ['Available processors', system.logicalProcessors, '', Server],
  ];

  return (
    <div className="page-stack">

      <div className="metric-grid two-columns">
        {metrics.map(([label, value, suffix, Icon]) => (
          <MetricCard
            key={label}
            label={label}
            value={
              value == null
                ? '—'
                : `${value}${suffix}`
            }
            detail="Reported by backend"
            icon={Icon}
          />
        ))}
      </div>

      <Panel
        title="Live system performance"
        subtitle="Historical measurements collected during this monitoring session"
      >
        <div style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          flexWrap: 'wrap',
          gap: '10px',
          marginBottom: '18px'
        }}>
          <div style={{
            display: 'flex',
            alignItems: 'center',
            gap: '8px',
            color: '#94a3b8',
            fontSize: '12px'
          }}>
            <span style={{
              width: '8px',
              height: '8px',
              borderRadius: '50%',
              background: '#22c55e',
              display: 'inline-block'
            }} />

            Collecting backend measurements
          </div>

          <span style={{ color: '#94a3b8', fontSize: '12px' }}>
            {history.length}/30 readings · Refresh every 5 seconds
          </span>
        </div>

        <div style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))',
          gap: '16px'
        }}>
          <SystemMetricChart
            title="Process CPU usage"
            samples={history}
            field="processCpu"
            color="#a78bfa"
          />

          <SystemMetricChart
            title="System CPU usage"
            samples={history}
            field="cpu"
            color="#38bdf8"
          />

          <SystemMetricChart
            title="Memory utilization"
            samples={history}
            field="memory"
            color="#22c55e"
          />
        </div>
      </Panel>

      <Panel
        title="Raw system response"
        subtitle="Actual values returned by the /api/system endpoint"
      >
        <pre className="json-view">
          {JSON.stringify(system, null, 2)}
        </pre>
      </Panel>

    </div>
  );
}


function PerformancePage({
  experiment, setExperiment, benchmarkSize, setBenchmarkSize, workerCount,
  setWorkerCount, cacheCapacity, setCacheCapacity, cacheOperations,
  setCacheOperations, runExperiment, running, result, error, cudaResults
}) {
  const experimentOptions = [
    { id: 'benchmark', label: 'Benchmark', description: 'Measure a workload using a selected worker count.', icon: Gauge },
    { id: 'concurrency', label: 'Concurrency', description: 'Run a workload with multiple worker threads.', icon: Network },
    { id: 'cache', label: 'Cache experiment', description: 'Test cache operations using a selected capacity.', icon: Database },
    { id: 'locality', label: 'Memory locality', description: 'Run the backend locality experiment.', icon: HardDrive },
  ]

  return (
    <div className="page-stack">
      <div className="experiment-selector">
        {experimentOptions.map(option => {
          const Icon = option.icon
          return (
            <button key={option.id} className={`experiment-option ${experiment === option.id ? 'selected' : ''}`} onClick={() => { setExperiment(option.id) }}>
              <span className="experiment-option-icon"><Icon size={19} /></span>
              <strong>{option.label}</strong>
              <small>{option.description}</small>
              {experiment === option.id && <CheckCircle2 size={16} className="selected-check" />}
            </button>
          )
        })}
      </div>

      <Panel title="Experiment configuration" subtitle="Parameters are sent to the TaskStorm backend">
        <form className="experiment-form" onSubmit={runExperiment}>
          {experiment === 'cache' ? (
            <>
              <label className="field-group"><span>Cache capacity</span><input type="number" min="1" value={cacheCapacity} onChange={event => setCacheCapacity(event.target.value)} /></label>
              <label className="field-group"><span>Operations</span><input type="number" min="1" value={cacheOperations} onChange={event => setCacheOperations(event.target.value)} /></label>
            </>
          ) : (
            <>
              <label className="field-group"><span>Workload size</span><input type="number" min="1" value={benchmarkSize} onChange={event => setBenchmarkSize(event.target.value)} /></label>
              {experiment !== 'locality' && <label className="field-group"><span>Worker count</span><input type="number" min="1" max="64" value={workerCount} onChange={event => setWorkerCount(event.target.value)} /></label>}
            </>
          )}
          <button className="button-primary" type="submit" disabled={running}><Play size={15} /> {running ? 'Running experiment...' : 'Run experiment'}</button>
        </form>
        {error && <DataNotice type="error">Experiment failed: {error}</DataNotice>}
        {result && <div className="result-panel"><div className="result-heading"><CheckCircle2 size={17} /><strong>Experiment response</strong></div><pre className="json-view">{JSON.stringify(result, null, 2)}</pre></div>}
      </Panel>

      <Panel title="CUDA experiment results" subtitle="Stored experiment output returned by the backend">
        {cudaResults ? (
          <pre className="json-view">{JSON.stringify(cudaResults, null, 2)}</pre>
        ) : (
          <EmptyState icon={Cpu} title="CUDA result data unavailable" description="No CUDA result payload was returned by the configured endpoint. This does not indicate live GPU execution." />
        )}
      </Panel>
    </div>
  )
}

function AboutPage() {
  const features = [
    { icon: ListTodo, title: 'Task management', text: 'Submit task records and inspect their lifecycle states.' },
    { icon: Network, title: 'Parallel execution', text: 'Explore task partitioning and worker-thread execution concepts.' },
    { icon: Server, title: 'Worker coordination', text: 'Review worker status and task counters reported by the backend.' },
    { icon: Activity, title: 'Execution observability', text: 'Inspect event records, task progress and monitoring snapshots.' },
    { icon: Gauge, title: 'Performance experiments', text: 'Run benchmark, concurrency, cache and locality experiments.' },
    { icon: Layers, title: 'Execution visualization', text: 'Visualize scheduling stages, worker lanes and synchronization.' },
  ]

  return (
    <div className="page-stack">
      <div className="about-hero">
        <div className="about-logo"><Zap size={34} fill="currentColor" /></div>
        <div><div className="eyebrow">PARALLEL & DISTRIBUTED COMPUTING</div><h2>TaskStorm</h2><p>Intelligent Distributed Task Scheduling Platform</p></div>
        <span className="version-tag">PROJECT BUILD</span>
      </div>
      <Panel title="Platform capabilities" subtitle="Core concepts represented in the TaskStorm project">
        <div className="feature-grid">
          {features.map(feature => {
            const Icon = feature.icon
            return <article className="feature-card" key={feature.title}><span><Icon size={19} /></span><strong>{feature.title}</strong><p>{feature.text}</p></article>
          })}
        </div>
      </Panel>
      <Panel title="Project information" subtitle="Academic project details">
        <div className="about-info-grid">
          <div><span>Project</span><strong>TaskStorm</strong></div>
          <div><span>Domain</span><strong>Parallel and Distributed Computing</strong></div>
          <div><span>Backend</span><strong>Java REST API</strong></div>
          <div><span>Frontend</span><strong>React + Vite</strong></div>
          <div><span>Execution model</span><strong>Worker-based task scheduling</strong></div>
          <div><span>Environment</span><strong>Local development instance</strong></div>
        </div>
      </Panel>
      <DataNotice>TaskStorm is an academic project and visualization platform. Displayed measurements depend on the backend endpoints that are implemented and responding.</DataNotice>
    </div>
  )
}