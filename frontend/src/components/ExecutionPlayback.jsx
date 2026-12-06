import { useEffect, useMemo, useState } from 'react'
import { Play, Pause, RotateCcw, Zap, Layers, GitMerge, CheckCircle2 } from 'lucide-react'

const stages = [
  { name: 'Task submission', detail: 'Tasks enter the scheduler queue', start: 0 },
  { name: 'Task partitioning', detail: 'Work is divided into parallel chunks', start: 4 },
  { name: 'Worker activation', detail: 'Available workers receive their assignments', start: 8 },
  { name: 'Parallel execution', detail: 'Workers process their chunks concurrently', start: 12 },
  { name: 'Synchronization', detail: 'Worker results are collected and combined', start: 20 },
  { name: 'Completed', detail: 'The final result is ready', start: 24 },
]

const workerColors = ['#a78bfa', '#22d3ee', '#34d399', '#f59e0b']

export default function ExecutionPlayback({ tasks = [], workers = [] }) {
  const [tick, setTick] = useState(0)
  const [playing, setPlaying] = useState(true)
  const [speed, setSpeed] = useState(0.5)

  useEffect(() => {
    if (!playing || tick >= 28) return
    const timer = setInterval(() => {
      setTick(value => Math.min(28, value + 1))
    }, 500 / speed)
    return () => clearInterval(timer)
  }, [playing, tick, speed])

  const stageIndex = stages.reduce(
    (current, stage, index) => tick >= stage.start ? index : current, 0
  )

  const workerCount = Math.max(1, Math.min(4, workers.length || 4))
  const taskNames = useMemo(() => {
    const names = tasks.slice(0, 4).map(task => task.taskName || task.taskType || 'Processing task')
    return names.length ? names : ['Input dataset', 'Calculation batch', 'Processing block', 'Final batch']
  }, [tasks])

  const workerProgress = index => {
    if (tick < 8) return 0
    if (tick < 12) return 0
    if (tick < 20) return Math.min(100, Math.max(0, (tick - 12) * 12.5 + (index * 5)))
    return 100
  }

  const workerStatus = index => {
    if (tick < 8) return 'WAITING'
    if (tick < 12) return 'ACTIVATING'
    if (tick < 20) return 'PROCESSING'
    return 'COMPLETED'
  }

  const restart = () => {
    setTick(0)
    setPlaying(true)
  }

  const styles = {
    panel: { background: '#111827', border: '1px solid #334155', borderRadius: 14, padding: 20, margin: '18px 0', color: '#e5e7eb' },
    muted: { color: '#94a3b8', fontSize: 12 },
    button: { border: '1px solid #475569', background: '#1e293b', color: '#e2e8f0', borderRadius: 8, padding: '8px 12px', cursor: 'pointer', display: 'inline-flex', alignItems: 'center', gap: 7 },
    track: { height: 8, background: '#263449', borderRadius: 20, overflow: 'hidden', marginTop: 10 },
  }

  return (
    <section style={styles.panel}>
      <style>{`
        @keyframes stormGlow { 0%,100% { opacity:.65; } 50% { opacity:1; } }
        @keyframes stormMove { from { transform:translateX(-110%); } to { transform:translateX(110%); } }
        .storm-worker { background:#172235; border:1px solid #334155; border-radius:11px; padding:13px; min-width:0; }
        .storm-progress { height:100%; border-radius:20px; transition:width .45s ease; }
        .storm-stage { display:flex; align-items:center; gap:10px; padding:10px; border-radius:9px; background:#172235; border:1px solid #334155; }
        .storm-stage.active { border-color:#a78bfa; background:#272044; box-shadow:0 0 16px #8b5cf633; }
        .storm-stage.done { border-color:#34d39966; }
        .storm-chunk { display:inline-flex; padding:7px 10px; border-radius:7px; background:#263449; font-size:11px; margin:4px; }
        .storm-active { animation:stormGlow 1.2s infinite; }
        @media(max-width:650px) { .storm-workers { grid-template-columns:1fr 1fr !important; } .storm-stages { grid-template-columns:1fr !important; } }
      `}</style>

      <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12, flexWrap: 'wrap', alignItems: 'center' }}>
        <div>
          <div style={{ color: '#a78bfa', fontSize: 11, fontWeight: 800, letterSpacing: 1.4 }}>PARALLEL COMPUTING VISUALIZER</div>
          <h3 style={{ margin: '5px 0' }}>Execution Playback</h3>
          <div style={styles.muted}>Watch the scheduling and parallel-processing lifecycle step by step</div>
        </div>
        <div style={{ display: 'flex', gap: 7, flexWrap: 'wrap' }}>
          <button style={styles.button} onClick={() => setPlaying(value => !value)}>
            {playing ? <Pause size={15} /> : <Play size={15} />}
            {playing ? 'Pause' : 'Play'}
          </button>
          <button style={styles.button} onClick={restart}><RotateCcw size={15} /> Replay</button>
        </div>
      </div>

      <div style={{ display: 'flex', gap: 7, alignItems: 'center', marginTop: 16, flexWrap: 'wrap' }}>
        <span style={styles.muted}>Playback speed:</span>
        {[0.5, 1, 2].map(value => (
          <button key={value} onClick={() => setSpeed(value)} style={{
            ...styles.button,
            borderColor: speed === value ? '#a78bfa' : '#475569',
            background: speed === value ? '#35275c' : '#1e293b'
          }}>{value}×</button>
        ))}
        <span style={{ ...styles.muted, marginLeft: 'auto' }}>{Math.round(tick / 28 * 100)}% timeline</span>
      </div>

      <div style={styles.track}>
        <div className="storm-progress" style={{ width: `${tick / 28 * 100}%`, height: '100%', background: 'linear-gradient(90deg,#8b5cf6,#22d3ee)' }} />
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2,minmax(0,1fr))', gap: 8, marginTop: 16 }} className="storm-stages">
        {stages.map((stage, index) => (
          <div key={stage.name} className={`storm-stage ${index === stageIndex ? 'active' : ''} ${index < stageIndex ? 'done' : ''}`}>
            {index < stageIndex ? <CheckCircle2 color="#34d399" size={18} /> : <span style={{ color: index === stageIndex ? '#c4b5fd' : '#64748b' }}>{index + 1}.</span>}
            <div>
              <strong style={{ fontSize: 12 }}>{stage.name}</strong>
              <div style={styles.muted}>{stage.detail}</div>
            </div>
          </div>
        ))}
      </div>

      <div style={{ marginTop: 20 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 10 }}>
          <Layers size={17} color="#a78bfa" />
          <strong>Task partitioning and worker assignment</strong>
        </div>
        <div style={{ background: '#0b1220', border: '1px solid #263449', borderRadius: 10, padding: 12 }}>
          <div style={{ ...styles.muted, marginBottom: 7 }}>
            {tick < 4 ? 'Waiting for scheduler...' : tick < 8 ? 'Dividing workload into independent chunks...' : 'Chunks distributed across worker lanes'}
          </div>
          {Array.from({ length: workerCount }, (_, index) => (
            <span className="storm-chunk" key={index} style={{
              border: `1px solid ${workerColors[index]}66`,
              color: workerColors[index],
              opacity: tick >= 4 ? 1 : 0.25,
              transition: 'opacity .5s'
            }}>
              {tick < 4 ? 'Queued work' : `Chunk ${index + 1} · ${taskNames[index % taskNames.length]}`}
            </span>
          ))}
        </div>
      </div>

      <div style={{ marginTop: 20 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 10 }}>
          <Zap size={17} color="#fbbf24" />
          <strong>Parallel worker lanes</strong>
        </div>
        <div className="storm-workers" style={{ display: 'grid', gridTemplateColumns: 'repeat(2,minmax(0,1fr))', gap: 10 }}>
          {Array.from({ length: workerCount }, (_, index) => {
            const progress = workerProgress(index)
            const status = workerStatus(index)
            return (
              <article className="storm-worker" key={index}>
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 5, alignItems: 'center' }}>
                  <strong style={{ fontSize: 13 }}>Worker {index + 1}</strong>
                  <span className={status === 'PROCESSING' ? 'storm-active' : ''} style={{
                    color: status === 'COMPLETED' ? '#34d399' : status === 'PROCESSING' ? workerColors[index] : '#94a3b8',
                    fontSize: 10, fontWeight: 800
                  }}>{status}</span>
                </div>
                <div style={{ ...styles.muted, marginTop: 8 }}>
                  {tick < 8 ? 'No assignment yet' : `Assigned: Chunk ${index + 1}`}
                </div>
                <div style={styles.track}>
                  <div className="storm-progress" style={{ width: `${progress}%`, background: workerColors[index] }} />
                </div>
                <div style={{ ...styles.muted, marginTop: 6 }}>{progress}% processed</div>
              </article>
            )
          })}
        </div>
      </div>

      <div style={{ display: 'flex', alignItems: 'center', gap: 10, background: '#0b1220', borderRadius: 10, padding: 13, marginTop: 18 }}>
        <GitMerge color={tick >= 20 ? '#34d399' : '#64748b'} size={22} />
        <div>
          <strong style={{ fontSize: 13 }}>Synchronization and result merging</strong>
          <div style={styles.muted}>
            {tick < 20 ? 'Waiting for worker results...' : tick < 24 ? 'Collecting completed worker results...' : 'All visualized worker chunks have been combined.'}
          </div>
        </div>
        {tick >= 24 && <CheckCircle2 color="#34d399" size={20} style={{ marginLeft: 'auto' }} />}
      </div>

      <div style={{ marginTop: 12, color: '#94a3b8', fontSize: 11 }}>
        Visual lifecycle playback · Backend worker counters and execution events remain displayed separately as actual measurements.
      </div>
    </section>
  )
}
