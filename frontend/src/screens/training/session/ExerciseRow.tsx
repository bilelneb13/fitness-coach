import { useState } from 'react'
import { Check } from 'lucide-react'
import { AnimatePresence, m } from 'motion/react'
import { Button } from '../../../components/ui/Button'
import { dayLabel } from '../../../lib/dates'
import { effortLabel, targetText } from '../../../lib/format'
import { clock } from '../../../lib/rest'
import { loadingLabel, setNotes, setsDone, setText } from '../../../lib/sets'
import type { Machine, SessionExercise, SetDetails, SetView, SlotSettings } from '../../../lib/training'
import { ChangeExerciseSheet } from './ChangeExerciseSheet'
import { MachineSheet } from './MachineSheet'
import { SetEntry } from './SetEntry'

interface Props {
  ex: SessionExercise
  number: number
  open: boolean
  onToggle: () => void
  /** Exercises already in this session. */
  inSession: string[]
  onLog: (v: SetDetails) => Promise<void>
  onUpdate: (setId: string, v: SetDetails) => Promise<boolean>
  onDelete: (setId: string) => Promise<boolean>
  onChange: (exerciseId: string, permanent: boolean) => Promise<boolean>
  onMachine: (m: Machine | null) => Promise<boolean>
  onSettings: (s: SlotSettings) => void
  onError: (m: string | null) => void
}

const setsText = (sets: SetView[]) => sets.map((s) => setText(s).replaceAll(' kg', '')).join(', ')
const HAS_MACHINES = ['MACHINE', 'CABLE', 'SMITH']

/** One exercise in the workout list. Tapping it opens the sets; only one is open at a time. */
export function ExerciseRow(props: Props) {
  const { ex, number, open, onToggle, onError } = props
  const [editing, setEditing] = useState<SetView | null>(null)
  const [changing, setChanging] = useState(false)
  const [machines, setMachines] = useState(false)
  const count = setsDone(ex)
  const done = count >= ex.sets
  const target = targetText(ex.target, ex.timed)

  return (
    <div className="overflow-hidden rounded-[20px] bg-surface" data-exercise={ex.exercise.id}>
      <button type="button" aria-expanded={open} onClick={onToggle}
        className="flex min-h-17 w-full items-center gap-3 border-0 bg-transparent px-3 py-2.5 text-left">
        {done
          ? <span role="img" aria-label="Done" className="grid size-10 shrink-0 place-items-center rounded-full bg-accent text-accent-ink"><Check size={20} strokeWidth={3} /></span>
          : <span aria-hidden className="grid size-10 shrink-0 place-items-center rounded-full bg-raised font-display text-xl font-semibold">{number}</span>}
        <span className="min-w-0 flex-1">
          <span className={`block ${open ? 'font-display text-[26px] leading-tight' : 'text-[17px]'} font-semibold`}>{ex.exercise.name}</span>
          <span className="block text-sm text-soft">
            {ex.swapped && ex.plannedExercise ? `Instead of ${ex.plannedExercise.name} today` : `Aim for ${target}`}
          </span>
        </span>
        <span className="shrink-0 font-display text-xl font-semibold tabular-nums text-soft">{count}/{ex.sets}</span>
      </button>

      <AnimatePresence initial={false}>
        {open && (
          <m.div key="body" initial={{ height: 0, opacity: 0 }} animate={{ height: 'auto', opacity: 1 }}
            exit={{ height: 0, opacity: 0 }} transition={{ duration: 0.22, ease: 'easeOut' }}>
            <div className="flex flex-col gap-3 px-3.5 pb-3">
              {HAS_MACHINES.includes(ex.exercise.equipment) && (
                <button type="button" onClick={() => setMachines(true)}
                  className="flex min-h-12 items-center justify-between gap-3 rounded-[14px] border-0 bg-raised px-3.5 py-2 text-left text-[15px]">
                  <span>
                    {ex.machine ? <><strong className="font-semibold">{ex.machine.brand}</strong>, {loadingLabel[ex.machine.loading].toLowerCase()}</> : 'Machine not noted'}
                    {ex.machine?.seatNote && <span className="block text-sm text-soft">{ex.machine.seatNote}</span>}
                  </span>
                  <span className="shrink-0 font-semibold text-accent-text">{ex.machine ? 'Other machine' : 'Choose'}</span>
                </button>
              )}
              <div className="flex flex-col gap-1 text-sm text-soft">
                {ex.swapped && <span>Aim for {target}</span>}
                {ex.target.advice && <span>{ex.target.advice}</span>}
                {ex.lastTime && <span>Last time, {dayLabel(ex.lastTime.date)}: <span className="text-ink">{setsText(ex.lastTime.sets)}</span></span>}
                {ex.elsewhere && <span>{ex.elsewhere.machineName ? `On the ${ex.elsewhere.machineName}` : 'Before you noted a machine'}, {dayLabel(ex.elsewhere.date)}: {setsText(ex.elsewhere.sets)}. Only a guide, the weights don't compare.</span>}
                {ex.slotLastTime && !ex.elsewhere && <span>Last time here, {dayLabel(ex.slotLastTime.date)}, you did {ex.slotLastTime.exerciseName}: {setsText(ex.slotLastTime.sets)}</span>}
              </div>

              {ex.logged.length > 0 && (
                <div className="flex flex-col">
                  {ex.logged.map((s, i) => (
                    <LoggedSet key={s.id} set={s} first={i === 0}
                      name={s.type === 'WARM_UP' ? 'Warm-up' : `Set ${ex.logged.slice(0, i + 1).filter((x) => x.type !== 'WARM_UP').length}`} editing={editing?.id === s.id}
                      onEdit={() => setEditing(editing?.id === s.id ? null : s)} />
                  ))}
                </div>
              )}

              <SetEntry ex={ex} editing={editing} onError={onError} onSettings={props.onSettings}
                onCancelEdit={() => setEditing(null)}
                onDelete={async () => { if (editing && await props.onDelete(editing.id)) setEditing(null) }}
                onSubmit={async (v) => {
                  if (!editing) return props.onLog(v)
                  if (await props.onUpdate(editing.id, v)) setEditing(null)
                }} />

              {ex.slotId && <Button look="text" onClick={() => setChanging(true)}>Machine busy? Change exercise</Button>}
            </div>
          </m.div>
        )}
      </AnimatePresence>

      {machines && (
        <MachineSheet exercise={ex.exercise} current={ex.machine} onClose={() => setMachines(false)} onChoose={props.onMachine} />
      )}
      {changing && (
        <ChangeExerciseSheet ex={ex} exclude={props.inSession} onClose={() => setChanging(false)}
          onPick={async (id, permanent) => { if (await props.onChange(id, permanent)) setChanging(false) }} />
      )}
    </div>
  )
}

function LoggedSet({ set, name, first, editing, onEdit }: { set: SetView; name: string; first: boolean; editing: boolean; onEdit: () => void }) {
  const rested = set.restSeconds != null && `${set.restEstimated ? 'about ' : ''}${clock(set.restSeconds)}`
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
