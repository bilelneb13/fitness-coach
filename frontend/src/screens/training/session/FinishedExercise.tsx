import { useState } from 'react'
import { ExercisePhoto } from '../../../components/ExercisePhoto'
import { targetText } from '../../../lib/format'
import { loadingLabel } from '../../../lib/sets'
import type { SessionExercise, SetDetails, SetView } from '../../../lib/training'
import { CompareSheet, VerdictRow } from './CompareSheet'
import { LoggedSet } from './LoggedSet'
import { SetEntry } from './SetEntry'

interface Props {
  ex: SessionExercise
  onUpdate: (setId: string, v: SetDetails) => Promise<boolean>
  onDelete: (setId: string) => Promise<boolean>
  onError: (m: string | null) => void
}

/** One exercise of a finished workout, with everything that was done. Tapping a set corrects it; none can be added. */
export function FinishedExercise({ ex, onUpdate, onDelete, onError }: Props) {
  const [editing, setEditing] = useState<SetView | null>(null)
  const [comparing, setComparing] = useState(false)
  return (
    <div data-exercise={ex.exercise.id} className="flex flex-col gap-3 rounded-[24px] bg-surface p-3.5">
      <div className="flex items-center gap-3">
        <ExercisePhoto exercise={ex.exercise} className="h-14 w-18 shrink-0 rounded-[14px]" />
        <div className="min-w-0">
          <h3 className="m-0 text-[17px] font-semibold leading-tight">{ex.exercise.name}</h3>
          {ex.machine && <p className="m-0 text-sm text-soft">{[ex.machine.brand, loadingLabel[ex.machine.loading].toLowerCase()].filter(Boolean).join(', ')}</p>}
        </div>
      </div>
      <div className="flex flex-col">
        {ex.logged.map((s, i) => (
          <LoggedSet key={s.id} sets={ex.logged} index={i} best={s.id === ex.bestSetId} editing={editing?.id === s.id}
            onEdit={() => setEditing(editing?.id === s.id ? null : s)} />
        ))}
      </div>
      {editing && (
        <SetEntry ex={ex} editing={editing} guide={null} onError={onError} onSettings={() => undefined}
          onCancelEdit={() => setEditing(null)}
          onDelete={async () => { if (await onDelete(editing.id)) setEditing(null) }}
          onSubmit={async (v) => { if (await onUpdate(editing.id, v)) setEditing(null) }} />
      )}
      {ex.next && (
        <p className="m-0 flex justify-between gap-3 text-[15px]">
          <span className="text-soft">Next time</span>
          <span className="text-right font-semibold">{targetText(ex.next, ex.timed)}</span>
        </p>
      )}
      {ex.comparison && <VerdictRow comparison={ex.comparison} onOpen={() => setComparing(true)} />}
      {comparing && ex.comparison && <CompareSheet ex={ex} comparison={ex.comparison} onClose={() => setComparing(false)} />}
    </div>
  )
}
