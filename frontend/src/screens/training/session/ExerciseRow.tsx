import { useEffect, useRef, useState } from 'react'
import { BookOpen, Check, ChevronDown } from 'lucide-react'
import { AnimatePresence, m } from 'motion/react'
import { ExercisePhoto } from '../../../components/ExercisePhoto'
import { Button } from '../../../components/ui/Button'
import { ConfirmSheet } from '../../../components/ui/ConfirmSheet'
import { dayLabel } from '../../../lib/dates'
import { effortLabel, muscleLabel, targetText } from '../../../lib/format'
import { clock } from '../../../lib/rest'
import { guideText, loadingLabel, setNotes, setsDone, setText } from '../../../lib/sets'
import type { Machine, SessionExercise, SetDetails, SetView, SlotSettings } from '../../../lib/training'
import { ExerciseDetails } from '../ExerciseDetails'
import { ChangeExerciseSheet } from './ChangeExerciseSheet'
import { CompareSheet, VerdictRow } from './CompareSheet'
import { MachineSheet } from './MachineSheet'
import { SetEntry } from './SetEntry'

interface Props {
  ex: SessionExercise
  open: boolean
  finished: boolean
  onToggle: () => void
  /** Exercises already in this session. */
  inSession: string[]
  onLog: (v: SetDetails) => Promise<void>
  onUpdate: (setId: string, v: SetDetails) => Promise<boolean>
  onDelete: (setId: string) => Promise<boolean>
  onChange: (exerciseId: string, permanent: boolean) => Promise<boolean>
  onMachine: (m: Machine | null) => Promise<boolean>
  onSettings: (s: SlotSettings) => void
  /** Takes the exercise out of the workout. Missing when it belongs to the program. */
  onRemove?: () => void
  onError: (m: string | null) => void
}

const setsText = (sets: SetView[]) => sets.map((s) => setText(s).replaceAll(' kg', '')).join(', ')
const HAS_MACHINES = ['MACHINE', 'CABLE', 'SMITH']

/** One exercise in the workout list. Tapping it opens the sets; only one is open at a time. */
export function ExerciseRow(props: Props) {
  const { ex, open, finished, onToggle, onError } = props
  const [editing, setEditing] = useState<SetView | null>(null)
  const [changing, setChanging] = useState(false)
  const [machines, setMachines] = useState(false)
  const [details, setDetails] = useState(false)
  const [comparing, setComparing] = useState(false)
  const [guideOpen, setGuideOpen] = useState(false)
  const [removing, setRemoving] = useState(false)
  const count = setsDone(ex)
  const done = count >= ex.sets
  const target = targetText(ex.target, ex.timed)
  // Half an exercise always looks lower than a whole one, so the verdict waits for the planned sets.
  const verdict = done || finished ? ex.comparison : null

  const box = useRef<HTMLDivElement>(null)
  const wasOpen = useRef(open)
  const guide = guideText(ex)
  const muscle = muscleLabel[ex.exercise.primaryMuscle]
  const hasGuide = Boolean(ex.target.advice || ex.lastTime || ex.elsewhere || ex.slotLastTime)

  // Bring an exercise that just opened to the top, once the one before it has closed.
  useEffect(() => {
    if (open && !wasOpen.current) {
      const t = setTimeout(() => box.current?.scrollIntoView({ behavior: 'smooth', block: 'start' }), 260)
      wasOpen.current = open
      return () => clearTimeout(t)
    }
    wasOpen.current = open
  }, [open])

  return (
    <div ref={box} className={`scroll-mt-3 overflow-hidden ${open ? 'rounded-[24px] bg-surface' : ''}`} data-exercise={ex.exercise.id}>
      {open ? (
        <div className="relative">
        <button type="button" aria-expanded onClick={onToggle} className="relative block h-52 w-full border-0 bg-transparent p-0 text-left text-ink">
          <ExercisePhoto exercise={ex.exercise} moving className="size-full" />
          <span aria-hidden className="absolute inset-0 bg-linear-to-b from-transparent from-35% to-surface" />
          <span className="absolute inset-x-4 bottom-2 block">
            <span className="block font-display text-[34px] font-semibold leading-none">{ex.exercise.name}</span>
            <span className="mt-1 block text-[15px]">{ex.swapped && ex.plannedExercise ? `${muscle}, instead of ${ex.plannedExercise.name} today` : muscle}</span>
          </span>
        </button>
        <button type="button" onClick={() => setDetails(true)}
          className="absolute right-3 top-3 flex min-h-11 items-center gap-1.5 rounded-full border-0 bg-ground/80 px-4 text-[15px] font-semibold text-ink">
          <BookOpen size={17} aria-hidden /> How to do it
        </button>
        </div>
      ) : (
        <button type="button" aria-expanded={false} onClick={onToggle}
          className="flex w-full items-center gap-3 border-0 bg-transparent px-1 py-1.5 text-left text-ink">
          <span className="relative shrink-0">
            <ExercisePhoto exercise={ex.exercise} className={`h-14 w-18 rounded-[14px] ${done ? 'opacity-40' : ''}`} />
            {done && <span role="img" aria-label="Done" className="absolute inset-0 m-auto grid size-8 place-items-center rounded-full bg-accent text-accent-ink"><Check size={18} strokeWidth={3} /></span>}
          </span>
          <span className="min-w-0 flex-1">
            <span className="block text-[17px] font-semibold leading-tight">{ex.exercise.name}</span>
            <span className={`block text-sm ${verdict?.verdict === 'BETTER' ? 'text-accent-text' : 'text-soft'}`}>{verdict ? verdict.headline : ex.swapped && ex.plannedExercise ? `Instead of ${ex.plannedExercise.name} today` : `${target}, ${muscle.toLowerCase()}`}</span>
          </span>
          <Progress done={count} total={ex.sets} className="w-14" />
        </button>
      )}

      <AnimatePresence initial={false}>
        {open && (
          <m.div key="body" initial={{ height: 0, opacity: 0 }} animate={{ height: 'auto', opacity: 1 }}
            exit={{ height: 0, opacity: 0 }} transition={{ duration: 0.22, ease: 'easeOut' }}>
            <div className="flex flex-col gap-3 px-4 pb-3 pt-1">
              <Progress done={count} total={ex.sets} />
              {HAS_MACHINES.includes(ex.exercise.equipment) && (
                <button type="button" onClick={() => setMachines(true)}
                  className="-my-1 flex min-h-11 items-center justify-between gap-3 border-0 bg-transparent p-0 text-left text-[15px] text-soft">
                  <span>{ex.machine ? [ex.machine.brand, loadingLabel[ex.machine.loading].toLowerCase(), ex.machine.seatNote].filter(Boolean).join(', ') : 'Machine not noted'}</span>
                  <span className="shrink-0 font-semibold text-accent-text">{ex.machine ? 'Other machine' : 'Choose'}</span>
                </button>
              )}
              {ex.logged.length > 0 && (
                <div className="flex flex-col">
                  {ex.logged.map((s, i) => (
                    <LoggedSet key={s.id} set={s} first={i === 0}
                      name={s.type === 'WARM_UP' ? 'Warm-up' : `Set ${ex.logged.slice(0, i + 1).filter((x) => x.type !== 'WARM_UP').length}`} editing={editing?.id === s.id}
                      onEdit={() => setEditing(editing?.id === s.id ? null : s)} />
                  ))}
                </div>
              )}

              {verdict && <VerdictRow comparison={verdict} onOpen={() => setComparing(true)} />}

              {guideOpen && (
                <div className="flex flex-col gap-1.5 rounded-2xl bg-ground/60 p-3 text-sm text-soft">
                  <span className="text-ink">Aim for {target}</span>
                  {ex.target.advice && <span>{ex.target.advice}</span>}
                  {ex.lastTime && <span>{dayLabel(ex.lastTime.date)}: {setsText(ex.lastTime.sets)}</span>}
                  {ex.elsewhere && <span>{ex.elsewhere.machineName ? `On the ${ex.elsewhere.machineName}` : 'Before you noted a machine'}, {dayLabel(ex.elsewhere.date)}: {setsText(ex.elsewhere.sets)}. Only a guide, the weights don't compare.</span>}
                  {ex.slotLastTime && !ex.elsewhere && <span>Last time here, {dayLabel(ex.slotLastTime.date)}, you did {ex.slotLastTime.exerciseName}: {setsText(ex.slotLastTime.sets)}</span>}
                </div>
              )}
              <SetEntry ex={ex} editing={editing} onError={onError}
                guide={hasGuide && (
                  <button type="button" aria-expanded={guideOpen} onClick={() => setGuideOpen(!guideOpen)}
                    className="-my-2 flex min-h-11 items-center gap-1 border-0 bg-transparent p-0 text-right text-[15px] text-soft">
                    {guide ?? 'How to start'} <ChevronDown size={16} aria-hidden className={`shrink-0 transition-transform ${guideOpen ? 'rotate-180' : ''}`} />
                  </button>
                )} onSettings={props.onSettings}
                onCancelEdit={() => setEditing(null)}
                onDelete={async () => { if (editing && await props.onDelete(editing.id)) setEditing(null) }}
                onSubmit={async (v) => {
                  if (!editing) return props.onLog(v)
                  if (await props.onUpdate(editing.id, v)) setEditing(null)
                }} />

              {ex.slotId && <Button look="text" onClick={() => setChanging(true)}>Machine busy? Change exercise</Button>}
              {props.onRemove && <Button look="text" onClick={() => (ex.logged.length > 0 ? setRemoving(true) : props.onRemove!())}>Remove from this workout</Button>}
            </div>
          </m.div>
        )}
      </AnimatePresence>

      {details && <ExerciseDetails exercise={ex.exercise} machine={ex.machine} onClose={() => setDetails(false)} />}
      {machines && (
        <MachineSheet exercise={ex.exercise} current={ex.machine} onClose={() => setMachines(false)} onChoose={props.onMachine} />
      )}
      {comparing && ex.comparison && <CompareSheet ex={ex} comparison={ex.comparison} onClose={() => setComparing(false)} />}
      {removing && (
        <ConfirmSheet title={`Remove ${ex.exercise.name}?`} action="Remove exercise" onClose={() => setRemoving(false)}
          text={`${ex.logged.length === 1 ? 'The set' : `The ${ex.logged.length} sets`} you logged for it in this workout will be deleted too.`}
          onConfirm={() => { setRemoving(false); props.onRemove?.() }} />
      )}
      {changing && (
        <ChangeExerciseSheet ex={ex} exclude={props.inSession} onClose={() => setChanging(false)}
          onPick={async (id, permanent) => { if (await props.onChange(id, permanent)) setChanging(false) }} />
      )}
    </div>
  )
}

/** One bar per planned set. */
function Progress({ done, total, className = '' }: { done: number; total: number; className?: string }) {
  return (
    <span role="img" aria-label={`${done} of ${total} sets done`} className={`flex shrink-0 gap-1 ${className}`}>
      {Array.from({ length: total }, (_, i) => <span key={i} className={`h-1.5 flex-1 rounded-full ${i < done ? 'bg-accent' : 'bg-rule'}`} />)}
    </span>
  )
}

function LoggedSet({ set, name, first, editing, onEdit }: { set: SetView; name: string; first: boolean; editing: boolean; onEdit: () => void }) {
  const rested = set.restSeconds != null && clock(set.restSeconds)
  return (
    <>
      {rested && (
        <div className="flex items-center gap-2.5 text-sm text-soft">
          <span className="h-px flex-1 bg-rule" />
          <span>{first ? `${rested} between exercises` : `Rested ${rested}`}</span>
          <span className="h-px flex-1 bg-rule" />
        </div>
      )}
      <button type="button" onClick={onEdit} aria-label={`Correct ${name.toLowerCase()}`}
        className={`-mx-2 grid min-h-11 py-1 grid-cols-[64px_minmax(0,1fr)_auto] items-center gap-2 rounded-xl border-0 px-2 text-left ${editing ? 'bg-raised' : 'bg-transparent'}`}>
        <span className="text-sm text-soft">{name}</span>
        <span>
          <span className="block font-display text-xl font-semibold tabular-nums">
            {setText(set).split(' → ').map((stage, i) => <span key={i}>{i > 0 && ' → '}<span className="whitespace-nowrap">{stage}</span></span>)}
          </span>
          {setNotes(set) && <span className="block text-sm text-soft first-letter:uppercase">{setNotes(set)}</span>}
        </span>
        <span className="text-sm text-soft">{set.rir == null ? '' : effortLabel(set.rir)}</span>
      </button>
    </>
  )
}
