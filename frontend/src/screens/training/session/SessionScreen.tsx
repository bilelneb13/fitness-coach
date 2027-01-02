import { useEffect, useRef, useState } from 'react'
import { ChevronDown, ChevronLeft, Plus } from 'lucide-react'
import { domAnimation, LazyMotion, MotionConfig } from 'motion/react'
import { Button } from '../../../components/ui/Button'
import { Chip } from '../../../components/ui/Chip'
import { dayLabel } from '../../../lib/dates'
import { conditionsText, mealLabel } from '../../../lib/compare'
import { clock, DEFAULT_REST, loadRest, restTaken, saveRest, type RestClock } from '../../../lib/rest'
import { setsDone, workSeconds } from '../../../lib/sets'
import {
  training, type BlockStatus, type Exercise, type Machine, type Session, type SessionExercise, type SetDetails,
  type LastMeal, type SlotSettings,
} from '../../../lib/training'
import { ExercisePicker } from '../ExercisePicker'
import { BlockRow } from './BlockRow'
import { ExerciseRow } from './ExerciseRow'
import { FinishedExercise } from './FinishedExercise'
import { RestBar } from './RestBar'
import { RoutineRow } from './RoutineRow'
import { WorkoutSummary } from './WorkoutSummary'

interface Props {
  id: string
  onDone: () => void
}

const keyOf = (e: SessionExercise) => e.slotId ?? `extra:${e.exercise.id}`
const isDone = (e: SessionExercise) => setsDone(e) >= e.sets

/** An exercise added on the spot. The server only knows it once its first set is logged. */
const pending = (e: Exercise, machine: Machine | null): SessionExercise => {
  const { timed } = e
  const repMin = timed ? 20 : 8
  return {
    slotId: null, exercise: e, plannedExercise: null, swapped: false, sets: 3, repMin, repMax: timed ? 60 : 12,
    restSeconds: null, weightStepKg: machine?.stepKg ?? 2.5,
    target: { weightKg: null, weights: [], reps: [repMin, repMin, repMin], reason: 'FIRST_TIME', advice: '' },
    lastTime: null, slotLastTime: null, logged: [], timed, machine, elsewhere: null, comparison: null, next: null, bestSetId: null,
  }
}

export function SessionScreen({ id, onDone }: Props) {
  const [session, setSession] = useState<Session | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [adding, setAdding] = useState(false)
  const [extras, setExtras] = useState<Exercise[]>([])
  const [extraMachines, setExtraMachines] = useState<Record<string, Machine | null>>({})
  const [openKey, setOpenKey] = useState<string | null>(null)
  const [choosingMeal, setChoosingMeal] = useState(false)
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
  const missing = exercises.some((e) => !isDone(e))

  const logSet = async (ex: SessionExercise, v: SetDetails) => {
    const now = Date.now()
    const s = await run(() => training.logSet(session.id, {
      slotId: ex.slotId, exerciseId: ex.exercise.id, ...v, ...restTaken(rest, now, workSeconds(v)),
    }))
    if (!s || s.finished) return
    const warmUp = v.type === 'WARM_UP'
    const extraTarget = rest?.extraTarget ?? null
    const target = ex.restSeconds ?? (ex.slotId ? null : extraTarget) ?? DEFAULT_REST
    // A warm-up needs less rest, and changing that one is not kept for the exercise.
    setRest({ sessionId: s.id, startedAt: now, target: warmUp ? Math.min(60, target) : target, exerciseKey: warmUp ? '' : keyOf(ex), extraTarget })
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
    const ex = session.exercises.find((e) => keyOf(e) === rest.exerciseKey)
    setRest({ ...rest, target: seconds, extraTarget: ex && !ex.slotId ? seconds : rest.extraTarget })
    if (ex) saveSettings(ex, { restSeconds: seconds })
  }

  const removeExercise = async (ex: SessionExercise) => {
    // Nothing logged means the server never heard of it.
    if (ex.logged.length > 0 && !await run(() => training.removeExercise(session.id, ex.exercise.id))) return
    setExtras((list) => list.filter((e) => e.id !== ex.exercise.id))
    // The clock counted from a set that is gone.
    if (rest?.exerciseKey === keyOf(ex)) setRest(null)
    setOpenKey(null)
  }

  const finish = async () => {
    if (missing && asked !== 'finish') return setAsked('finish')
    if (await run(() => training.finish(session.id))) {
      setRest(null)
      setOpenKey(null)
      window.scrollTo(0, 0)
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

  const { cardio } = session
  const cardioRow = cardio.planned && (
    <BlockRow title="Cardio finisher" summary={cardio.status || !session.finished ? `${cardio.plan.fullMinutes} min` : 'Not done'}
      lead={session.leadWith === 'CARDIO' && !session.finished} status={cardio.status}
      fullLabel={`Done, ${cardio.plan.fullMinutes} min`} minimumLabel={`Short, ${cardio.plan.minimumMinutes} min`}
      onSet={(s: BlockStatus) => run(() => training.setBlocks(session.id, { cardio: s }))}>
      <p className="m-0">{cardio.plan.options.join(', ')}. {cardio.plan.guidance}</p>
    </BlockRow>
  )

  // A program day is over with its last set. A free workout can always go on.
  const resting = rest != null && !session.finished && (missing || !session.programDayId)

  return (
    <LazyMotion features={domAnimation} strict>
      <MotionConfig reducedMotion="user">
        <section className={`flex flex-col gap-2.5 ${resting ? 'pb-24' : ''}`}>
          {session.finished && (
            <Button look="text" className="-mb-2 self-start" onClick={onDone}><ChevronLeft size={18} aria-hidden /> Back to Train</Button>
          )}
          <div className="flex items-start justify-between gap-3 px-1">
            <div>
              <h1 className="m-0 font-display text-[34px] font-semibold leading-none">{session.dayName}</h1>
              <button type="button" aria-expanded={choosingMeal} aria-label={`${conditionsText(session)}. Change when you last ate`}
                onClick={() => setChoosingMeal(!choosingMeal)}
                className="flex min-h-9 items-center gap-1 border-0 bg-transparent px-0 py-1 text-left text-sm leading-snug text-soft">
                <span>{dayLabel(session.date)}, {conditionsText(session)}{!session.lastMeal && <span className="text-accent-text">. When did you eat?</span>}</span>
                <ChevronDown size={16} aria-hidden className="shrink-0" />
              </button>
            </div>
            <Elapsed from={session.startedAt} to={session.finishedAt} />
          </div>

          {choosingMeal && (
            <div className="flex flex-col gap-2 rounded-[20px] bg-surface p-3.5">
              <p className="m-0 text-sm text-soft">When did you last eat? Workouts in similar conditions are compared first.</p>
              <div className="flex flex-wrap gap-2">
                {(Object.keys(mealLabel) as LastMeal[]).map((k) => (
                  <Chip key={k} on={session.lastMeal === k} aria-pressed={session.lastMeal === k}
                    onClick={() => { run(() => training.setLastMeal(session.id, k)); setChoosingMeal(false) }}>{mealLabel[k]}</Chip>
                ))}
              </div>
            </div>
          )}

          {session.finished && <WorkoutSummary session={session} />}

          {session.together && (
            <p className="m-0 px-1 text-sm text-soft">
              Training together{session.together.partners.length > 0 ? ` with ${session.together.partners.join(', ')}` : '. Waiting for your partner to join'}.
              The warm-up and cardio count for both of you.
            </p>
          )}
          {session.leadWith && !session.finished && (
            <p className="m-0 px-1 text-sm">
              {session.leadWith === 'CARDIO'
                ? 'Cardio was skipped twice in a row, so today starts with it. 5 easy minutes is enough.'
                : 'The warm-up was skipped twice in a row. Start with it today, even the short version.'}
            </p>
          )}

          {session.leadWith === 'CARDIO' && cardioRow}
          <RoutineRow session={session} phase="BEFORE" lead={session.leadWith === 'MOBILITY' && !session.finished} run={run} />
          {session.finished ? session.exercises.filter((ex) => ex.logged.length > 0).map((ex) => (
            <FinishedExercise key={keyOf(ex)} ex={ex} onError={setError}
              onUpdate={async (setId, v) => (await run(() => training.updateSet(session.id, setId, v))) != null}
              onDelete={async (setId) => (await run(() => training.deleteSet(session.id, setId))) != null} />
          )) : exercises.map((ex) => (
            <ExerciseRow key={keyOf(ex)} ex={ex} open={openKey === keyOf(ex)}
              onToggle={() => setOpenKey(openKey === keyOf(ex) ? null : keyOf(ex))}
              inSession={session.exercises.map((e) => e.exercise.id)}
              onLog={(v) => logSet(ex, v)}
              onUpdate={async (setId, v) => (await run(() => training.updateSet(session.id, setId, v))) != null}
              onDelete={async (setId) => (await run(() => training.deleteSet(session.id, setId))) != null}
              onChange={async (e, permanent) => (await run(() => training.swap(session.id, ex.slotId!, e, permanent))) != null}
              onMachine={(m) => chooseMachine(ex, m)}
              onSettings={(s) => saveSettings(ex, s)}
              onRemove={ex.slotId ? undefined : () => removeExercise(ex)}
              onError={setError} />
          ))}
          {!session.finished && <Button onClick={() => setAdding(true)}><Plus size={18} aria-hidden /> Add an exercise</Button>}
          {session.leadWith !== 'CARDIO' && cardioRow}
          <RoutineRow session={session} phase="AFTER" lead={!missing && !session.finished} run={run} />

          {error && <p role="alert" className="error m-0">{error}</p>}

          {session.finished ? (
            <Button look="primary" onClick={onDone}>Done</Button>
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

          {resting && <RestBar key={rest.startedAt} rest={rest} onTarget={setRestTarget} />}
          {adding && (
            <ExercisePicker inUse={exercises.map((e) => e.exercise.id)} inUseLabel="In this workout" onClose={() => setAdding(false)}
              onPick={(e) => {
                // Already here: open it instead of listing it twice.
                const there = exercises.find((x) => x.exercise.id === e.id)
                if (!there) setExtras((list) => [...list, e])
                setOpenKey(there ? keyOf(there) : `extra:${e.id}`)
                setAdding(false)
              }} />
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
    <div className="shrink-0 whitespace-nowrap text-right">
      <div className="font-display text-[28px] font-semibold leading-none tabular-nums">
        {seconds >= 3600 ? `${Math.floor(seconds / 3600)} h ${Math.floor((seconds % 3600) / 60)}` : clock(seconds)}
      </div>
      <div className="mt-1 text-sm text-soft">workout time</div>
    </div>
  )
}
