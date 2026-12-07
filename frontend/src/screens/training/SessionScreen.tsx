import { useEffect, useRef, useState } from 'react'
import {
  training, type BlockStatus, type Exercise, type Session, type SessionExercise, type SetView, type TimeSlot,
} from '../../lib/training'
import { humanize, kg, muscleLabel, nextSetDefaults, parseNumber, slotLabel, targetText } from '../../lib/format'
import { ExercisePicker } from './ExercisePicker'

interface Props {
  id: string
  onDone: () => void
}

export function SessionScreen({ id, onDone }: Props) {
  const [session, setSession] = useState<Session | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [adding, setAdding] = useState(false)
  const [extras, setExtras] = useState<Exercise[]>([])
  const [confirmDiscard, setConfirmDiscard] = useState(false)
  const [rest, setRest] = useState<{ until: number; total: number } | null>(null)

  useEffect(() => {
    training.session(id).then(setSession).catch(() => setError('Could not load the session'))
  }, [id])

  const run = async (fn: () => Promise<Session>) => {
    setError(null)
    try {
      setSession(await fn())
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Something went wrong')
    }
  }

  if (!session) return error ? <p className="error">{error}</p> : <p className="muted">Loading…</p>

  const setBlock = (block: 'mobility' | 'cardio', status: BlockStatus) =>
    run(() => training.setBlocks(session.id, { [block]: status }))

  const loggedExtraIds = new Set(session.exercises.filter((e) => !e.slotId).map((e) => e.exercise.id))
  const pendingExtras = extras.filter((e) => !loggedExtraIds.has(e.id))

  const mobility = (
    <BlockCard
      title="Mobility warm-up"
      emphasis={session.leadWith === 'MOBILITY'}
      status={session.mobility.status}
      fullLabel={`Done (${Math.round(session.mobility.plan.fullSeconds / 60)} min)`}
      minimumLabel={`Minimum (${Math.round(session.mobility.plan.minimumSeconds / 60)} min)`}
      onSet={(s) => setBlock('mobility', s)}
    >
      <ul className="drills">
        {session.mobility.plan.drills.map((d) => (
          <li key={d.name}>
            <span>{d.name}{d.inMinimum ? '' : ' (full version)'}</span>
            <span className="muted small">{d.seconds} s · {d.cue}</span>
          </li>
        ))}
      </ul>
    </BlockCard>
  )

  const cardio = session.cardio.planned && (
    <BlockCard
      title="Cardio finisher"
      emphasis={session.leadWith === 'CARDIO'}
      status={session.cardio.status}
      fullLabel={`Done (${session.cardio.plan.fullMinutes} min)`}
      minimumLabel={`Minimum (${session.cardio.plan.minimumMinutes} min)`}
      onSet={(s) => setBlock('cardio', s)}
    >
      <p className="small">{session.cardio.plan.options.join(', ')}. {session.cardio.plan.guidance}</p>
    </BlockCard>
  )

  return (
    <section className="session">
      <div className="card">
        <div className="row spread">
          <h2>{session.dayName}</h2>
          <span className="muted small">{session.date}</span>
        </div>
        <div className="segmented" role="group" aria-label="Time slot">
          {(Object.keys(slotLabel) as TimeSlot[]).map((k) => (
            <button key={k} className={session.timeSlot === k ? 'active' : ''}
              onClick={() => run(() => training.setTimeSlot(session.id, k))}>{slotLabel[k]}</button>
          ))}
        </div>
        {session.together ? (
          <p className="small together">
            Training together{session.together.partners.length > 0 ? ` with ${session.together.partners.join(', ')}` : ': waiting for your partner to join'}.
            Warm-up and finisher check-offs count for both of you.
          </p>
        ) : (
          !session.finished && <button onClick={() => run(() => training.trainTogether(session.id))}>Train together</button>
        )}
      </div>

      {session.leadWith && (
        <p className="card nudge">
          {session.leadWith === 'CARDIO'
            ? 'Cardio was skipped twice in a row, so today starts with it. 5 easy minutes is enough.'
            : 'The warm-up was skipped twice in a row. Start with it today, even the 3-minute version.'}
        </p>
      )}

      {session.leadWith === 'CARDIO' && cardio}
      {mobility}

      {session.exercises.map((ex) => (
        <ExerciseCard
          key={(ex.slotId ?? 'x') + ex.exercise.id}
          ex={ex}
          sessionId={session.id}
          onSession={setSession}
          onError={setError}
          inSession={session.exercises.map((e) => e.exercise.id)}
          onLogged={() => ex.restSeconds && setRest({ until: Date.now() + ex.restSeconds * 1000, total: ex.restSeconds })}
        />
      ))}
      {pendingExtras.map((e) => (
        <ExerciseCard
          key={'pending' + e.id}
          ex={{
            slotId: null, exercise: e, plannedExercise: null, swapped: false, sets: 3, repMin: 8, repMax: 12,
            restSeconds: null, target: { weightKg: null, reps: [8, 8, 8], reason: 'FIRST_TIME', advice: '' },
            lastTime: null, slotLastTime: null, logged: [],
          }}
          sessionId={session.id}
          onSession={setSession}
          onError={setError}
          inSession={[]}
          onLogged={() => undefined}
        />
      ))}
      <button onClick={() => setAdding(true)}>Add an exercise</button>

      {session.leadWith !== 'CARDIO' && cardio}

      {error && <p className="error">{error}</p>}

      <div className="row sticky-actions">
        {confirmDiscard ? (
          <button className="danger" onClick={async () => { await training.discard(session.id); onDone() }}>Tap again to discard</button>
        ) : (
          <button onClick={() => setConfirmDiscard(true)}>{session.finished ? 'Delete' : 'Discard'}</button>
        )}
        {session.finished ? (
          <button className="primary" onClick={onDone}>Back</button>
        ) : (
          <button className="primary" onClick={async () => { await run(() => training.finish(session.id)); onDone() }}>Finish session</button>
        )}
      </div>

      {rest && <RestTimer until={rest.until} total={rest.total} onEnd={() => setRest(null)} />}

      {adding && (
        <ExercisePicker title="Add an exercise" onClose={() => setAdding(false)}
          onPick={(e) => { setExtras((list) => [...list, e]); setAdding(false) }} />
      )}
    </section>
  )
}

interface BlockProps {
  title: string
  emphasis: boolean
  status: BlockStatus | null
  fullLabel: string
  minimumLabel: string
  onSet: (s: BlockStatus) => void
  children: React.ReactNode
}

function BlockCard({ title, emphasis, status, fullLabel, minimumLabel, onSet, children }: BlockProps) {
  return (
    <div className={emphasis ? 'card block emphasis' : 'card block'}>
      <div className="row spread">
        <h2>{title}</h2>
        {status && <span className={status === 'SKIPPED' ? 'badge off' : 'badge'}>{status === 'SKIPPED' ? 'Skipped' : '✓'}</span>}
      </div>
      {children}
      <div className="segmented">
        <button className={status === 'DONE' ? 'active' : ''} onClick={() => onSet('DONE')}>{fullLabel}</button>
        <button className={status === 'MINIMUM' ? 'active' : ''} onClick={() => onSet('MINIMUM')}>{minimumLabel}</button>
        <button className={status === 'SKIPPED' ? 'active' : ''} onClick={() => onSet('SKIPPED')}>Skip</button>
      </div>
    </div>
  )
}

interface ExerciseProps {
  ex: SessionExercise
  sessionId: string
  onSession: (s: Session) => void
  onError: (m: string | null) => void
  onLogged: () => void
  /** Exercises already in this session, left out of swap suggestions. */
  inSession: string[]
}

function ExerciseCard({ ex, sessionId, onSession, onError, onLogged, inSession }: ExerciseProps) {
  const last = ex.logged[ex.logged.length - 1]
  const defaults = nextSetDefaults(ex.target, ex.logged.length, last)
  const [weight, setWeight] = useState(defaults.weight)
  const [reps, setReps] = useState(defaults.reps)
  const [rir, setRir] = useState('')
  const [editing, setEditing] = useState<SetView | null>(null)
  const [swapping, setSwapping] = useState(false)
  const loggedCount = useRef(ex.logged.length)

  // After a set is logged, prefill the next one.
  useEffect(() => {
    if (ex.logged.length !== loggedCount.current) {
      loggedCount.current = ex.logged.length
      const d = nextSetDefaults(ex.target, ex.logged.length, ex.logged[ex.logged.length - 1])
      setWeight(d.weight)
      setReps(d.reps)
      setRir('')
    }
  }, [ex.logged, ex.target])

  const submit = async () => {
    const w = parseNumber(weight) ?? 0
    const r = parseNumber(reps)
    if (r == null) return onError('Enter the reps you did')
    onError(null)
    try {
      const body = { weightKg: w, reps: Math.round(r), rir: rir === '' ? null : parseInt(rir, 10) }
      if (editing) {
        onSession(await training.updateSet(sessionId, editing.id, body))
        setEditing(null)
      } else {
        onSession(await training.logSet(sessionId, { slotId: ex.slotId, exerciseId: ex.exercise.id, ...body }))
        onLogged()
      }
    } catch (e) {
      onError(e instanceof Error ? e.message : 'Could not save the set')
    }
  }

  const startEdit = (s: SetView) => {
    if (editing?.id === s.id) {
      setEditing(null)
      return
    }
    setEditing(s)
    setWeight(kg(s.weightKg))
    setReps(String(s.reps))
    setRir(s.rir == null ? '' : String(s.rir))
  }

  const remove = async () => {
    if (!editing) return
    try {
      onSession(await training.deleteSet(sessionId, editing.id))
      setEditing(null)
    } catch (e) {
      onError(e instanceof Error ? e.message : 'Could not delete')
    }
  }

  const done = ex.logged.length >= ex.sets

  return (
    <div className={done ? 'card exercise done' : 'card exercise'}>
      <div className="row spread">
        <div>
          <h2>{ex.exercise.name}</h2>
          {ex.swapped && ex.plannedExercise && <p className="muted small">Instead of {ex.plannedExercise.name} today</p>}
        </div>
        {ex.slotId && <button className="link" onClick={() => setSwapping(true)}>Swap</button>}
      </div>
      <p>
        <strong>{targetText(ex.target)}</strong>
        <span className="muted small"> · {ex.repMin === ex.repMax ? `${ex.repMin} reps` : `range ${ex.repMin}–${ex.repMax}`}{ex.restSeconds ? ` · rest ${Math.round(ex.restSeconds / 60 * 2) / 2} min` : ''}</span>
      </p>
      {ex.target.advice && <p className="muted small">{ex.target.advice}</p>}
      {ex.lastTime && <p className="muted small">Last time ({ex.lastTime.date}): {ex.lastTime.sets.map((s) => `${kg(s.weightKg)}×${s.reps}`).join(', ')}</p>}
      {ex.slotLastTime && (
        <p className="muted small">Last time in this slot you did {ex.slotLastTime.exerciseName} ({ex.slotLastTime.date}): {ex.slotLastTime.sets.map((s) => `${kg(s.weightKg)}×${s.reps}`).join(', ')}</p>
      )}
      {ex.logged.length > 0 && (
        <div className="row wrap">
          {ex.logged.map((s) => (
            <button key={s.id} className={editing?.id === s.id ? 'chip on' : 'chip'} onClick={() => startEdit(s)}>
              {s.setNumber}. {kg(s.weightKg)} kg × {s.reps}{s.rir != null ? ` @${s.rir}` : ''}
            </button>
          ))}
        </div>
      )}
      <div className="row logrow">
        <label>kg<input inputMode="decimal" value={weight} onChange={(e) => setWeight(e.target.value)} /></label>
        <label>Reps<input inputMode="numeric" value={reps} onChange={(e) => setReps(e.target.value)} /></label>
        <label>Left in tank
          <select value={rir} onChange={(e) => setRir(e.target.value)}>
            <option value="">–</option>
            {[0, 1, 2, 3, 4].map((n) => <option key={n} value={n}>{n === 4 ? '4+' : n}</option>)}
          </select>
        </label>
        <button className="primary" onClick={submit}>{editing ? 'Update' : `Log set ${ex.logged.length + 1}`}</button>
      </div>
      {editing && <button className="link left danger-text" onClick={remove}>Delete set {editing.setNumber}</button>}
      {swapping && ex.slotId && (
        <SwapSheet ex={ex} exclude={inSession} onClose={() => setSwapping(false)}
          onSwap={async (exerciseId, permanent) => {
            try {
              onSession(await training.swap(sessionId, ex.slotId!, exerciseId, permanent))
              setSwapping(false)
            } catch (e) {
              onError(e instanceof Error ? e.message : 'Could not swap')
            }
          }} />
      )}
    </div>
  )
}

interface SwapProps {
  ex: SessionExercise
  exclude: string[]
  onClose: () => void
  onSwap: (id: string, permanent: boolean) => void
}

function SwapSheet({ ex, exclude, onClose, onSwap }: SwapProps) {
  const [options, setOptions] = useState<Exercise[] | null>(null)
  const [permanent, setPermanent] = useState(false)
  const [browsing, setBrowsing] = useState(false)
  const planned = ex.plannedExercise ?? ex.exercise

  useEffect(() => {
    training.alternatives(ex.exercise.id).then((list) => setOptions(list.filter((o) => !exclude.includes(o.id))))
  }, [ex.exercise.id, exclude.join(",")]) // eslint-disable-line react-hooks/exhaustive-deps

  if (browsing) {
    return <ExercisePicker title="Swap for any exercise" onClose={() => setBrowsing(false)} onPick={(e) => onSwap(e.id, permanent)} />
  }

  return (
    <div className="sheet" role="dialog" aria-label="Swap exercise">
      <div className="sheet-body card">
        <div className="row spread">
          <h2>Machine busy or missing?</h2>
          <button className="link" onClick={onClose}>Close</button>
        </div>
        <p className="muted small">Same muscle and movement first. Each exercise keeps its own progression.</p>
        {ex.swapped && <button onClick={() => onSwap(planned.id, false)}>Back to {planned.name}</button>}
        <ul className="picklist">
          {(options ?? []).map((o) => (
            <li key={o.id}>
              <button onClick={() => onSwap(o.id, permanent)}>
                <span>{o.name}</span>
                <span className="muted small">{muscleLabel[o.primaryMuscle]} · {humanize(o.equipment)}</span>
              </button>
            </li>
          ))}
          {options == null && <li className="muted">Loading…</li>}
        </ul>
        <button className="link left" onClick={() => setBrowsing(true)}>Search the whole library</button>
        <label className="check">
          <input type="checkbox" checked={permanent} onChange={(e) => setPermanent(e.target.checked)} />
          Also change it in my program
        </label>
      </div>
    </div>
  )
}

function RestTimer({ until, total, onEnd }: { until: number; total: number; onEnd: () => void }) {
  const [now, setNow] = useState(Date.now())
  useEffect(() => {
    const t = setInterval(() => setNow(Date.now()), 500)
    return () => clearInterval(t)
  }, [])
  const left = Math.max(0, Math.round((until - now) / 1000))
  useEffect(() => {
    if (left === 0) {
      navigator.vibrate?.(200)
      const t = setTimeout(onEnd, 1500)
      return () => clearTimeout(t)
    }
  }, [left, onEnd])
  return (
    <button className="rest" onClick={onEnd} aria-label="Rest timer, tap to dismiss">
      <span style={{ width: `${100 - (left / total) * 100}%` }} />
      {left > 0 ? `Rest ${Math.floor(left / 60)}:${String(left % 60).padStart(2, '0')}` : 'Go!'}
    </button>
  )
}
