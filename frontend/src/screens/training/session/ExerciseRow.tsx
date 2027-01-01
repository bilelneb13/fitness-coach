import { useState } from 'react'
import { Check } from 'lucide-react'
import { AnimatePresence, m } from 'motion/react'
import { Button } from '../../../components/ui/Button'
import { dayLabel } from '../../../lib/dates'
import { effortLabel, kg, targetText } from '../../../lib/format'
import { clock } from '../../../lib/rest'
import type { LastTime, SessionExercise, SetView, SlotSettings } from '../../../lib/training'
import { ChangeExerciseSheet } from './ChangeExerciseSheet'
import { SetEntry, type SetValues } from './SetEntry'

interface Props {
  ex: SessionExercise
  number: number
  open: boolean
  onToggle: () => void
  /** Exercises already in this session. */
  inSession: string[]
  onLog: (v: SetValues) => Promise<void>
  onUpdate: (setId: string, v: SetValues) => Promise<boolean>
  onDelete: (setId: string) => Promise<boolean>
  onChange: (exerciseId: string, permanent: boolean) => Promise<boolean>
  onSettings: (s: SlotSettings) => void
  onError: (m: string | null) => void
}

const setsText = (l: LastTime) => l.sets.map((s) => `${kg(s.weightKg)} × ${s.reps}`).join(', ')

/** One exercise in the workout list. Tapping it opens the sets; only one is open at a time. */
export function ExerciseRow(props: Props) {
  const { ex, number, open, onToggle, onError } = props
  const [editing, setEditing] = useState<SetView | null>(null)
  const [changing, setChanging] = useState(false)
  const done = ex.logged.length >= ex.sets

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
            {ex.swapped && ex.plannedExercise ? `Instead of ${ex.plannedExercise.name} today` : `Aim for ${targetText(ex.target)}`}
          </span>
        </span>
        <span className="shrink-0 font-display text-xl font-semibold tabular-nums text-soft">{ex.logged.length}/{ex.sets}</span>
      </button>

      <AnimatePresence initial={false}>
        {open && (
          <m.div key="body" initial={{ height: 0, opacity: 0 }} animate={{ height: 'auto', opacity: 1 }}
            exit={{ height: 0, opacity: 0 }} transition={{ duration: 0.22, ease: 'easeOut' }}>
            <div className="flex flex-col gap-3 px-3.5 pb-3">
              <div className="flex flex-col gap-1 text-sm text-soft">
                {ex.swapped && <span>Aim for {targetText(ex.target)}</span>}
                {ex.target.advice && <span>{ex.target.advice}</span>}
                {ex.lastTime && <span>Last time, {dayLabel(ex.lastTime.date)}: <span className="text-ink">{setsText(ex.lastTime)}</span></span>}
                {ex.slotLastTime && <span>Last time here, {dayLabel(ex.slotLastTime.date)}, you did {ex.slotLastTime.exerciseName}: {setsText(ex.slotLastTime)}</span>}
              </div>

              {ex.logged.length > 0 && (
                <div className="flex flex-col">
                  {ex.logged.map((s, i) => (
                    <LoggedSet key={s.id} set={s} first={i === 0} editing={editing?.id === s.id}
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

      {changing && (
        <ChangeExerciseSheet ex={ex} exclude={props.inSession} onClose={() => setChanging(false)}
          onPick={async (id, permanent) => { if (await props.onChange(id, permanent)) setChanging(false) }} />
      )}
    </div>
  )
}

function LoggedSet({ set, first, editing, onEdit }: { set: SetView; first: boolean; editing: boolean; onEdit: () => void }) {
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
      <button type="button" onClick={onEdit} aria-label={`Correct set ${set.setNumber}`}
        className={`-mx-2 grid min-h-11 grid-cols-[64px_minmax(0,1fr)_auto] items-center gap-2 rounded-xl border-0 px-2 py-0 text-left ${editing ? 'bg-raised' : 'bg-transparent'}`}>
        <span className="text-sm text-soft">Set {set.setNumber}</span>
        <span className="font-display text-xl font-semibold tabular-nums">{kg(set.weightKg)} kg × {set.reps}</span>
        <span className="text-sm text-soft">{set.rir == null ? '' : effortLabel(set.rir)}</span>
      </button>
    </>
  )
}
