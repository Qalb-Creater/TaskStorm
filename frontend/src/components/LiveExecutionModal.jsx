import { useEffect, useState } from 'react'
import { Activity, X, Cpu, MemoryStick, Server, CheckCircle2, Clock3, AlertTriangle, RefreshCw } from 'lucide-react'
import { api } from '../services/api'
import ExecutionPlayback from './ExecutionPlayback'

function LineChart({ title, samples, field, color, suffix = '%' }) {
  const width = 600
  const height = 150
  const values = samples.map(item => Number(item[field]) || 0)
  const peak = Math.max(0, ...values);
const max = peak <= 10 ? 10 : Math.ceil(peak / 10) * 10;
  const points = values.map((value, index) => {
    const x = values.length < 2 ? width : (index / (values.length - 1)) * width
    const y = height - (value / max) * (height - 12) - 6
    return `${x},${y}`
  }).join(' ')

  return (
    <div className="live-chart-card">
      <div className="live-chart-heading">
        <strong>{title}</strong>
        <span>{values.length ? `${values[values.length - 1].toFixed(1)}${suffix}` : 'Waiting for data'}</span>
      </div>
      <svg viewBox={`0 0 ${width} ${height}`} preserveAspectRatio="none" className="live-chart">
        {[0, 1, 2, 3].map(line => (
          <line key={line} x1="0" x2={width} y1={line * 45 + 7} y2={line * 45 + 7} stroke="rgba(148,163,184,.16)" strokeDasharray="4 5" />
        ))}
        {values.length > 1 && (
          <>
            <polyline points={points} fill="none" stroke={color} strokeWidth="3" strokeLinejoin="round" strokeLinecap="round" />
            <circle cx={width} cy={Number(points.split(' ').at(-1).split(',')[1])} r="4" fill={color} />
          </>
        )}
      </svg>
      <small>Measured from the TaskStorm backend during this monitoring session</small>
    </div>
  )
}

function ExecutionFlow({ tasks, workers }) {
  const getStatus = task =>
    String(task.status || 'UNKNOWN').toUpperCase()

  const queued = tasks.filter(task =>
    ['PENDING', 'QUEUED', 'WAITING'].includes(getStatus(task))
  )

  const running = tasks.filter(task =>
    ['RUNNING', 'EXECUTING', 'IN_PROGRESS'].includes(getStatus(task))
  )

  const completed = tasks.filter(task =>
    getStatus(task) === 'COMPLETED'
  )

  const failed = tasks.filter(task =>
    ['FAILED', 'ERROR'].includes(getStatus(task))
  )

  const assignedWorker = task =>
    task.workerId ||
    task.assignedWorkerId ||
    task.assignedWorker ||
    task.workerName ||
    task.assignedTo ||
    ''

  const cardStyle = {
    background: '#111827',
    border: '1px solid #334155',
    borderRadius: '12px',
    padding: '14px',
    minWidth: 0
  }

  const taskChip = (task, index, color) => (
    <div
      key={task.taskId || index}
      style={{
        background: '#1e293b',
        border: `1px solid ${color}`,
        borderRadius: '8px',
        padding: '8px 10px',
        marginTop: '7px',
        fontSize: '12px',
        color: '#e2e8f0',
        overflowWrap: 'anywhere'
      }}
    >
      <strong>{task.taskName || task.taskId || `Task ${index + 1}`}</strong>
      <div style={{ color: '#94a3b8', marginTop: '3px' }}>
        {task.taskId || 'ID unavailable'} · {getStatus(task)}
      </div>
    </div>
  )

  return (
    <div className="live-section" style={{ marginTop: '20px' }}>
      <div className="live-section-heading">
        <Activity size={18} />
        <div>
          <strong>Live Task Execution Flow</strong>
          <small>
            Backend-reported task lifecycle and worker distribution
          </small>
        </div>
      </div>

      <div style={{
        display: 'grid',
        gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
        gap: '12px',
        marginTop: '16px'
      }}>
        <div style={cardStyle}>
          <div style={{ color: '#fbbf24', fontWeight: 700 }}>
            01 · TASK QUEUE
          </div>
          <h3 style={{ color: '#fff', margin: '9px 0 3px' }}>
            {queued.length}
          </h3>
          <small style={{ color: '#94a3b8' }}>Waiting tasks</small>
          {queued.length
            ? queued.slice(0, 5).map((task, i) =>
                taskChip(task, i, '#f59e0b'))
            : <p style={{ color: '#94a3b8', fontSize: '12px' }}>
                Queue is empty
              </p>}
        </div>

        <div style={{
          ...cardStyle,
          borderColor: '#818cf8'
        }}>
          <div style={{ color: '#a5b4fc', fontWeight: 700 }}>
            02 · SCHEDULER
          </div>
          <h3 style={{ color: '#fff', margin: '9px 0 3px' }}>
            ROUND ROBIN
          </h3>
          <small style={{ color: '#94a3b8' }}>
            Task assignment and distribution
          </small>
          <div style={{
            marginTop: '12px',
            padding: '9px',
            borderRadius: '8px',
            background: '#1e1b4b',
            color: '#c7d2fe',
            fontSize: '12px'
          }}>
            {running.length} currently running
            <br />
            {workers.length} registered workers
          </div>
          <small style={{
            display: 'block',
            color: '#64748b',
            marginTop: '8px'
          }}>
            Scheduler strategy configured by backend
          </small>
        </div>

        <div style={{
          ...cardStyle,
          borderColor: '#22c55e'
        }}>
          <div style={{ color: '#4ade80', fontWeight: 700 }}>
            03 · COMPLETED
          </div>
          <h3 style={{ color: '#fff', margin: '9px 0 3px' }}>
            {completed.length}
          </h3>
          <small style={{ color: '#94a3b8' }}>Successful tasks</small>
          {completed.length
            ? completed.slice(-5).reverse().map((task, i) =>
                taskChip(task, i, '#22c55e'))
            : <p style={{ color: '#94a3b8', fontSize: '12px' }}>
                No completed tasks yet
              </p>}
        </div>

        <div style={{
          ...cardStyle,
          borderColor: '#ef4444'
        }}>
          <div style={{ color: '#f87171', fontWeight: 700 }}>
            04 · FAILED
          </div>
          <h3 style={{ color: '#fff', margin: '9px 0 3px' }}>
            {failed.length}
          </h3>
          <small style={{ color: '#94a3b8' }}>Failed tasks</small>
          {failed.length
            ? failed.slice(-5).reverse().map((task, i) =>
                taskChip(task, i, '#ef4444'))
            : <p style={{ color: '#94a3b8', fontSize: '12px' }}>
                No failed tasks
              </p>}
        </div>
      </div>

      <div style={{
        textAlign: 'center',
        color: '#64748b',
        fontSize: '12px',
        padding: '14px 0 8px'
      }}>
        ↓ TASK DISTRIBUTION TO WORKER NODES ↓
      </div>

      <div style={{
        display: 'grid',
        gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))',
        gap: '12px'
      }}>
        {workers.length ? workers.map((worker, index) => {
          const workerId = String(
            worker.workerId || worker.workerName || `Worker ${index + 1}`
          )

          const workerTasks = tasks.filter(task => {
            const assigned = String(assignedWorker(task))
            return assigned && (
              assigned === workerId ||
              assigned.includes(workerId) ||
              workerId.includes(assigned)
            )
          })

          const status = String(worker.status || 'UNKNOWN').toUpperCase()
          const isActive = /RUNNING|BUSY|ACTIVE/.test(status)

          return (
            <div key={workerId} style={{
              ...cardStyle,
              borderColor: isActive ? '#8b5cf6' : '#334155'
            }}>
              <div style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                gap: '6px'
              }}>
                <strong style={{ color: '#e2e8f0' }}>
                  {workerId}
                </strong>
                <span style={{
                  fontSize: '10px',
                  color: isActive ? '#4ade80' : '#94a3b8'
                }}>
                  ● {status}
                </span>
              </div>

              <div style={{
                color: '#94a3b8',
                fontSize: '12px',
                marginTop: '10px'
              }}>
                Assigned: {worker.tasksAssigned ?? 0}
                <br />
                Completed: {worker.tasksCompleted ?? 0}
                <br />
                Failed: {worker.tasksFailed ?? 0}
              </div>

              <div style={{
                marginTop: '10px',
                padding: '8px',
                background: '#1e293b',
                borderRadius: '7px',
                fontSize: '12px',
                color: '#cbd5e1'
              }}>
                Current task:
                <strong style={{
                  display: 'block',
                  marginTop: '4px',
                  overflowWrap: 'anywhere'
                }}>
                  {worker.currentTaskName || 'No active task reported'}
                </strong>
              </div>

              {workerTasks.length > 0 && (
                <div style={{ marginTop: '8px' }}>
                  <small style={{ color: '#94a3b8' }}>
                    Tasks linked to this worker
                  </small>
                  {workerTasks.slice(0, 3).map((task, i) =>
                    taskChip(task, i, '#8b5cf6')
                  )}
                </div>
              )}
            </div>
          )
        }) : (
          <p className="live-empty">
            Waiting for worker node information.
          </p>
        )}
      </div>

      <div style={{
        display: 'flex',
        flexWrap: 'wrap',
        gap: '14px',
        marginTop: '15px',
        color: '#94a3b8',
        fontSize: '11px'
      }}>
        <span>🟡 Queued: {queued.length}</span>
        <span>🟣 Running: {running.length}</span>
        <span>🟢 Completed: {completed.length}</span>
        <span>🔴 Failed: {failed.length}</span>
      </div>
    </div>
  )
}

export default function LiveExecutionModal({ open, onClose }) {
  const [snapshot, setSnapshot] = useState({
    system: null, workers: [], tasks: [], events: [], execution: null
  })
  const [samples, setSamples] = useState([])
  const [error, setError] = useState('')
  const [lastUpdated, setLastUpdated] = useState(null)

 useEffect(() => {
  if (!open) return;

  let active = true;
  let fetching = false;

  const refresh = async () => {
    // Prevent overlapping API requests
    if (fetching || !active) return;

    fetching = true;

    try {
      const results = await Promise.allSettled([
        api.getSystem(),
        api.getWorkers(),
        api.getTasks(),
        api.getEvents(),
        api.getExecutionMetrics(),
      ]);

      if (!active) return;

      const value = index =>
        results[index].status === 'fulfilled'
          ? results[index].value
          : null;

      const system = value(0);
      const workersData = value(1);
      const tasksData = value(2);
      const eventsData = value(3);
      const execution = value(4);

      if (
        !system &&
        !workersData &&
        !tasksData &&
        !eventsData &&
        !execution
      ) {
        setError(
          'Unable to retrieve live monitoring data. Check the backend connection.'
        );
        return;
      }

      setError('');

      setSnapshot({
        system,
        workers: Array.isArray(workersData) ? workersData : [],
        tasks: Array.isArray(tasksData) ? tasksData : [],
        events: Array.isArray(eventsData) ? eventsData : [],
        execution,
      });

      if (system) {
        setSamples(previous => [
          ...previous,
          {
            cpu: Number(system.processCpuUsagePercent) || 0,
            memory: Number(system.memoryUsagePercent) || 0,
            time: new Date().toLocaleTimeString(),
          },
        ].slice(-24));
      }

      setLastUpdated(new Date());

    } catch (err) {
      if (active) {
        setError(err.message || 'Live monitoring refresh failed.');
      }
    } finally {
      fetching = false;
    }
  };

  refresh();

  const timer = setInterval(refresh, 1200);

  return () => {
    active = false;
    clearInterval(timer);
  };

}, [open]);

  if (!open) return null

  const { system, workers, tasks, events, execution } = snapshot
  const completed = tasks.filter(task => String(task.status).toUpperCase() === 'COMPLETED').length
  const running = tasks.filter(task => String(task.status).toUpperCase() === 'RUNNING').length
  const pending = tasks.filter(task =>
  ['PENDING', 'QUEUED', 'WAITING'].includes(
    String(task.status).toUpperCase()
  )
).length;
  const failed = tasks.filter(task => String(task.status).toUpperCase() === 'FAILED').length
  const total = tasks.length
  const progress = total ? Math.round((completed / total) * 100) : 0
  const activeWorkers = workers.filter(worker => /RUNNING|BUSY|ACTIVE/i.test(worker.status || '')).length
  const recentEvents = [...events].slice(-8).reverse()

  return (
    <div className="live-modal-backdrop" onMouseDown={event => {
      if (event.target === event.currentTarget) onClose()
    }}>
      <section className="live-modal" role="dialog" aria-modal="true" aria-label="Live execution monitor">
        <header className="live-modal-header">
          <div>
            <div className="live-modal-eyebrow"><span className="live-pulse-dot" /> TASKSTORM / LIVE MONITOR</div>
            <h2>Execution Control Room</h2>
            <p>Live task, worker and system measurements from the backend</p>
          </div>
          <button className="live-close-button" onClick={onClose} aria-label="Close monitor"><X size={21} /></button>
        </header>

        {error && <div className="live-error"><AlertTriangle size={17} />{error}</div>}

        <div className="live-stat-grid">
          <div className="live-stat"><span>Total tasks</span><strong>{total}</strong><small>Submitted records</small></div>
          <div className="live-stat"><span>Completed</span><strong className="live-green">{completed}</strong><small>Successful tasks</small></div>
          <div className="live-stat"><span>Running</span><strong className="live-purple">{running}</strong><small>Currently executing</small></div>
          <div className="live-stat"><span>Pending</span><strong>{pending}</strong><small>Waiting for execution</small></div>
          <div className="live-stat"><span>Failed</span><strong className="live-red">{failed}</strong><small>Failed tasks</small></div>
          <div className="live-stat"><span>Active workers</span><strong>{activeWorkers}/{workers.length}</strong><small>Reported worker status</small></div>
        </div>

        <div className="live-progress-panel">
          <div className="live-chart-heading">
            <strong>Task completion progress</strong>
            <span>{progress}%</span>
          </div>
          <div className="live-progress-track"><div style={{ width: `${progress}%` }} /></div>
          <div className="live-progress-labels"><span>{completed} completed</span><span>{total} total tasks</span></div>
        </div>

        <ExecutionPlayback tasks={tasks} workers={workers} />
<ExecutionFlow tasks={tasks} workers={workers} />
        <div className="live-charts-grid">
          <LineChart title="TaskStorm process CPU" samples={samples} field="cpu" color="#a78bfa" />
          <LineChart title="System memory usage" samples={samples} field="memory" color="#22d3ee" />
        </div>

        <div className="live-section">
          <div className="live-section-heading"><Server size={18} /><div><strong>Worker execution nodes</strong><small>Worker state and task counters reported by Java backend</small></div></div>
          <div className="live-worker-grid">
            {workers.length ? workers.map((worker, index) => {
              const status = String(worker.status || 'UNKNOWN').toUpperCase()
              const active = /RUNNING|BUSY|ACTIVE/.test(status)
              const failedWorker = status.includes('FAILED')
              return (
                <article className={`live-worker-card ${active ? 'is-running' : ''}`} key={worker.workerId || index}>
                  <div className="live-worker-top"><Server size={19} /><span className={`live-worker-status ${active ? 'active' : failedWorker ? 'failed' : ''}`}>{status}</span></div>
                  <strong>{worker.workerId || `Worker ${index + 1}`}</strong>
                  <div className="live-worker-counts">
                    <span>Assigned <b>{worker.tasksAssigned ?? 0}</b></span>
                    <span>Completed <b>{worker.tasksCompleted ?? 0}</b></span>
                    <span>Failed <b>{worker.tasksFailed ?? 0}</b></span>
                  </div>
                  <small>{worker.currentTaskName || 'No active task reported'}</small>
                </article>
              )
            }) : <p className="live-empty">No worker records received yet.</p>}
          </div>
        </div>

        <div className="live-bottom-grid">
          <div className="live-section">
            <div className="live-section-heading"><Activity size={18} /><div><strong>Task records</strong><small>Current task lifecycle states</small></div></div>
            <div className="live-task-list">
              {tasks.length ? [...tasks].slice(-8).reverse().map((task, index) => (
                <div className="live-task-row" key={task.taskId || index}>
                  <span className={`live-task-indicator ${String(task.status).toLowerCase()}`} />
                  <div><strong>{task.taskName || 'Unnamed task'}</strong><small>{task.taskType || 'Task'} · {task.taskId || 'ID unavailable'}</small></div>
                  <b>{task.status || 'UNKNOWN'}</b>
                </div>
              )) : <p className="live-empty">No task records received yet.</p>}
            </div>
          </div>

          <div className="live-section">
            <div className="live-section-heading"><Clock3 size={18} /><div><strong>Execution event stream</strong><small>Latest backend event snapshots</small></div></div>
            <div className="live-event-list">
              {recentEvents.length ? recentEvents.map((event, index) => (
                <div className="live-event-row" key={event.eventId || index}>
                  <span />
                  <div><strong>{String(event.eventType || 'EVENT').replaceAll('_', ' ')}</strong><small>{event.taskName || 'System'} · {event.message || 'No event details'}</small></div>
                  <time>{event.timestamp ? new Date(event.timestamp).toLocaleTimeString() : '—'}</time>
                </div>
              )) : <p className="live-empty">Waiting for execution events.</p>}
            </div>
          </div>
        </div>

        <footer className="live-modal-footer">
          <span><RefreshCw size={13} /> Auto-refresh: 1.2 seconds {lastUpdated ? `· Updated ${lastUpdated.toLocaleTimeString()}` : ''}</span>
          <span>{execution?.executionInProgress ? 'Execution reported in progress' : 'Monitoring backend status'}</span>
          <button onClick={onClose}>Close monitor</button>
        </footer>
      </section>
    </div>
  )
}
