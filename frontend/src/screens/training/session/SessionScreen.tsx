import { useEffect, useRef, useState } from 'react'
import { Plus } from 'lucide-react'
import { domAnimation, LazyMotion, MotionConfig } from 'motion/react'
import { Button } from '../../../components/ui/Button'
import { Chip } from '../../../components/ui/Chip'
import { dayLabel } from '../../../lib/dates'
import { slotLabel } from '../../../lib/format'
import { clock, DEFAULT_REST, loadRest, restTaken, saveRest, type RestClock } from '../../../lib/rest'
import { setsDone, workSeconds } from '../../../lib/sets'
import {
  training, type BlockStatus, type Exercise, type Machine, type Session, type SessionExercise, type SetDetails,
  type SlotSettings, type TimeSlot,
} from '../../../lib/training'
import { ExercisePicker } from '../ExercisePicker'
import { BlockRow } from './BlockRow'
import { ExerciseRow } from './ExerciseRow'
import { RestBar } from './RestBar'

interface Props {
  id: string
  onDone: () => void
}

const keyOf = (e: SessionExercise) => e.slotId ?? `extra:${e.exercise.id}`
const isDone = (e: SessionExercise) => setsDone(e) >= e.sets

/** An exercise added on the spot. The server only knows it once its first set is logged. */
const pending = (e: Exercise, machine: Machine | null): SessionExercise => {
  const timed = e.id === 'plank'
  const repMin = timed ? 20 : 8
  return {
    slotId: null, exercise: e, plannedExercise: null, swapped: false, sets: 3, repMin, repMax: timed ? 60 : 12,
    restSeconds: null, weightStepKg: machine?.stepKg ?? 2.5,
    target: { weightKg: null, reps: [repMin, repMin, repMin], reason: 'FIRST_TIME', advice: '' },
    lastTime: null, slotLastTime: null, logged: [], timed, machine, elsewhere: null,
  }
}

export function SessionScreen({ id, onDone }: Props) {
  const [session, setSession] = useState<Session | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [adding, setAdding] = useState(false)
  const [extras, setExtras] = useState<Exercise[]>([])
  const [extraMachines, setExtraMachines] = useState<Record<string, Machine | null>>({})
  const [openKey, setOpenKey] = useState<string | null>(null)
  const [choosingSlot, setChoosingSlot] = useState(false)
  const [asked, setAsked] = useState<'finish' | 'discard' | null>(null)
  const [rest, setRestState] = useState<RestClock | null>(() => loadRest(id))

  const setRest = (r: RestClock | null) => {
    setRestState(r)
    saveRest(r)
  }

  useEffect(() => {
    training.session(id).then((s) => {
      setSession(s)
      // Back to the exercise in progress, or the first one that still has sets to do.
      const todo = s.exercises.filter((e) => !isDone(e))
      const next = todo.findLast((e) => e.logged.length > 0) ?? todo[0]
      setOpenKey(next && !s.finished ? keyOf(next) : null)
    }).catch(() => setError('Could not load the workout'))
  }, [id])

  /** Runs a change and shows the session it returns. Null when it failed. */
  const run = async (fn: () => Promise<Session>): Promise<Session | null> => {
    setError(null)
    setAsked(null)
    try {
      const s = await fn()
      setSession(s)
      return s
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Something went wrong')
      return null
    }
  }

  if (!session) return error ? <p className="error">{error}</p> : <p className="muted">Loading…</p>

  const known = new Set(session.exercises.filter((e) => !e.slotId).map((e) => e.exercise.id))
  const exercises = [...session.exercises, ...extras.filter((e) => !known.has(e.id)).map((e) => pending(e, extraMachines[e.id] ?? null))]
  const doneCount = exercises.filter(isDone).length
  const missing = exercises.some((e) => !isDone(e))

  const setBlock = (block: 'mobility' | 'cardio', status: BlockStatus) =>
    run(() => training.setBlocks(session.id, { [block]: status }))

  const logSet = async (ex: SessionExercise, v: SetDetails) => {
    const now = Date.now()
    const s = await run(() => training.logSet(session.id, {
      slotId: ex.slotId, exerciseId: ex.exercise.id, ...v, ...restTaken(rest, now, workSeconds(v)),
    }))
    if (!s || s.finished) return
    const warmUp = v.type === 'WARM_UP'
    const target = ex.restSeconds ?? DEFAULT_REST
    // A warm-up needs less rest, and changing that one is not kept for the exercise.
    setRest({ sessionId: s.id, startedAt: now, endedAt: null, target: warmUp ? Math.min(60, target) : target, exerciseKey: warmUp ? '' : keyOf(ex) })
    if (warmUp) return
    // On to the next exercise once the planned sets are in. Extra sets are still possible: tap it again.
    const after = s.exercises.find((e) => keyOf(e) === keyOf(ex))
    if (after && setsDone(after) === after.sets) {
      const at = s.exercises.indexOf(after)
      const next = [...s.exercises.slice(at + 1), ...s.exercises.slice(0, at)].find((e) => !isDone(e))
      if (next) setOpenKey(keyOf(next))
    }
  }

  const saveSettings = (ex: SessionExercise, settings: SlotSettings) => {
    if (ex.slotId) run(() => training.slotSettings(session.id, ex.slotId!, settings))
  }

  const chooseMachine = async (ex: SessionExercise, m: Machine | null) => {
    if (!await run(() => training.chooseMachine(session.id, ex.exercise.id, m?.id ?? null))) return false
    setExtraMachines((old) => ({ ...old, [ex.exercise.id]: m }))
    return true
  }

  const setRestTarget = (seconds: number) => {
    if (!rest) return
    setRest({ ...rest, target: seconds })
    const ex = session.exercises.find((e) => keyOf(e) === rest.exerciseKey)
    if (ex) saveSettings(ex, { restSeconds: seconds })
  }

  const finish = async () => {
    if (missing && asked !== 'finish') return setAsked('finish')
    if (await run(() => training.finish(session.id))) {
      setRest(null)
      onDone()
    }
  }

  const discard = async () => {
    if (asked !== 'discard') return setAsked('discard')
    try {
      await training.discard(session.id)
      setRest(null)
      onDone()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not delete the workout')
    }
  }

  const { mobility, cardio } = session
  const mobilityRow = (
    <BlockRow title="Warm-up and mobility" summary={`${Math.round(mobility.plan.fullSeconds / 60)} min, ${mobility.plan.drills.length} drills`}
      lead={session.leadWith === 'MOBILITY'} status={mobility.status}
      fullLabel="All done" minimumLabel={`Short version, ${Math.round(mobility.plan.minimumSeconds / 60)} min`}
      onSet={(s) => setBlock('mobility', s)}>
      <ul className="m-0 flex list-none flex-col gap-2.5 p-0">
        {mobility.plan.drills.map((d) => (
          <li key={d.name} className="flex items-baseline justify-between gap-3">
            <span>
              <span className="block font-semibold">{d.name}</span>
              <span className="block text-sm text-soft">{d.cue}{d.inMinimum ? '' : ' (full version)'}</span>
            </span>
            <span className="shrink-0 font-display text-lg font-semibold tabular-nums">{d.seconds} s</span>
          </li>
        ))}
      </ul>
    </BlockRow>
  )
  const cardioRow = cardio.planned && (
    <BlockRow title="Cardio finisher" summary={`${cardio.plan.fullMinutes} min`}
      lead={session.leadWith === 'CARDIO'} status={cardio.status}
      fullLabel={`Done, ${cardio.plan.fullMinutes} min`} minimumLabel={`Short, ${cardio.plan.minimumMinutes} min`}
      onSet={(s) => setBlock('cardio', s)}>
      <p className="m-0">{cardio.plan.options.join(', ')}. {cardio.plan.guidance}</p>
    </BlockRow>
  )

  const resting = rest != null && rest.endedAt == null && !session.finished

  return (
    <LazyMotion features={domAnimation} strict>
      <MotionConfig reducedMotion="user">
        <section className={`flex flex-col gap-2.5 ${resting ? 'pb-44' : ''}`}>
          <div className="flex items-end justify-between gap-3 px-1">
            <div>
              <h1 className="m-0 font-display text-[34px] font-semibold leading-none">{session.dayName}</h1>
              <div className="mt-1 text-sm text-soft">{dayLabel(session.date)}, {doneCount} of {exercises.length} exercises done</div>
            </div>
            <Elapsed from={session.startedAt} to={session.finishedAt} />
          </div>

          <div className="rounded-[14px] bg-raised">
            <button type="button" aria-expanded={choosingSlot} onClick={() => setChoosingSlot(!choosingSlot)}
              className="flex min-h-12 w-full items-center justify-between border-0 bg-transparent px-3.5 py-0 text-left text-[15px]">
              <span className="font-semibold">{slotLabel[session.timeSlot]}</span>
              <span className="font-semibold text-accent-text">Change</span>
            </button>
            {choosingSlot && (
              <div className="flex flex-wrap gap-2 rounded-b-[14px] bg-surface p-3">
                {(Object.keys(slotLabel) as TimeSlot[]).map((k) => (
                  <Chip key={k} on={session.timeSlot === k}
                    onClick={() => { run(() => training.setTimeSlot(session.id, k)); setChoosingSlot(false) }}>{slotLabel[k]}</Chip>
                ))}
              </div>
            )}
          </div>

          {session.together && (
            <p className="m-0 px-1 text-sm text-soft">
              Training together{session.together.partners.length > 0 ? ` with ${session.together.partners.join(', ')}` : '. Waiting for your partner to join'}.
              The warm-up and cardio count for both of you.
            </p>
          )}
          {session.leadWith && (
            <p className="m-0 px-1 text-sm">
              {session.leadWith === 'CARDIO'
                ? 'Cardio was skipped twice in a row, so today starts with it. 5 easy minutes is enough.'
                : 'The warm-up was skipped twice in a row. Start with it today, even the short version.'}
            </p>
          )}

          {session.leadWith === 'CARDIO' && cardioRow}
          {mobilityRow}
          {exercises.map((ex, i) => (
            <ExerciseRow key={keyOf(ex)} ex={ex} number={i + 1} open={openKey === keyOf(ex)}
              onToggle={() => setOpenKey(openKey === keyOf(ex) ? null : keyOf(ex))}
              inSession={session.exercises.map((e) => e.exercise.id)}
              onLog={(v) => logSet(ex, v)}
              onUpdate={async (setId, v) => (await run(() => training.updateSet(session.id, setId, v))) != null}
              onDelete={async (setId) => (await run(() => training.deleteSet(session.id, setId))) != null}
              onChange={async (e, permanent) => (await run(() => training.swap(session.id, ex.slotId!, e, permanent))) != null}
              onMachine={(m) => chooseMachine(ex, m)}
              onSettings={(s) => saveSettings(ex, s)}
              onError={setError} />
          ))}
          <Button onClick={() => setAdding(true)}><Plus size={18} aria-hidden /> Add an exercise</Button>
          {session.leadWith !== 'CARDIO' && cardioRow}

          {error && <p role="alert" className="error m-0">{error}</p>}

          {session.finished ? (
            <Button look="primary" onClick={onDone}>Back</Button>
          ) : (
            <Button look={missing && asked !== 'finish' ? 'quiet' : 'primary'} className="min-h-13 rounded-2xl text-lg" onClick={finish}>
              {asked === 'finish' ? 'Some sets are missing. Finish anyway' : 'Finish workout'}
            </Button>
          )}
          <div className="flex flex-wrap justify-center gap-2">
            {!session.finished && !session.together && (
              <Button look="text" onClick={() => run(() => training.trainTogether(session.id))}>Train together</Button>
            )}
            <Button look="text" onClick={discard}>{asked === 'discard' ? 'Tap again to delete it' : 'Delete this workout'}</Button>
          </div>

          {resting && <RestBar rest={rest} onTarget={setRestTarget} onStart={() => setRest({ ...rest, endedAt: Date.now() })} />}
          {adding && (
            <ExercisePicker title="Add an exercise" onClose={() => setAdding(false)}
              onPick={(e) => { setExtras((list) => [...list, e]); setOpenKey(`extra:${e.id}`); setAdding(false) }} />
          )}
        </section>
      </MotionConfig>
    </LazyMotion>
  )
}

function Elapsed({ from, to }: { from: string; to: string | null }) {
  const [now, setNow] = useState(Date.now())
  const start = useRef(new Date(from).getTime()).current
  useEffect(() => {
    if (to) return
    const t = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(t)
  }, [to])
  const seconds = ((to ? new Date(to).getTime() : now) - start) / 1000
  return (
    <div className="text-right">
      <div className="font-display text-[28px] font-semibold leading-none tabular-nums">
        {seconds >= 3600 ? `${Math.floor(seconds / 3600)} h ${Math.floor((seconds % 3600) / 60)}` : clock(seconds)}
      </div>
      <div className="mt-1 text-sm text-soft">workout time</div>
    </div>
  )
}
