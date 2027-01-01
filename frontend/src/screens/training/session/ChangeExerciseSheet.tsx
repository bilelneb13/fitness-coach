import { useEffect, useState } from 'react'
import { ExercisePhoto } from '../../../components/ExercisePhoto'
import { Button } from '../../../components/ui/Button'
import { Chip } from '../../../components/ui/Chip'
import { Sheet } from '../../../components/ui/Sheet'
import { muscleAndEquipment } from '../../../lib/format'
import { training, type Exercise, type SessionExercise } from '../../../lib/training'
import { ExercisePicker } from '../ExercisePicker'

interface Props {
  ex: SessionExercise
  /** Exercises already in this session, left out of the suggestions. */
  exclude: string[]
  onClose: () => void
  onPick: (exerciseId: string, permanent: boolean) => void
}

export function ChangeExerciseSheet({ ex, exclude, onClose, onPick }: Props) {
  const [options, setOptions] = useState<Exercise[] | null>(null)
  const [failed, setFailed] = useState(false)
  const [permanent, setPermanent] = useState(false)
  const [browsing, setBrowsing] = useState(false)
  const planned = ex.plannedExercise ?? ex.exercise
  const excluded = exclude.join(',')

  useEffect(() => {
    const skip = excluded.split(',')
    training.alternatives(ex.exercise.id)
      .then((list) => setOptions(list.filter((o) => !skip.includes(o.id))))
      .catch(() => setFailed(true))
  }, [ex.exercise.id, excluded])

  if (browsing) {
    return (
      <ExercisePicker title="Change exercise" change startMuscle={ex.exercise.primaryMuscle} inUse={exclude} inUseLabel="In this workout"
        onClose={onClose} onBack={() => setBrowsing(false)} onPick={(e) => onPick(e.id, permanent)} />
    )
  }

  return (
    <Sheet title="Change exercise" description={`Instead of ${ex.exercise.name}. These work the same muscle.`} onClose={onClose}>
      <div className="flex gap-2" role="group" aria-label="How long to change it for">
        <Chip on={!permanent} aria-pressed={!permanent} className="flex-1 justify-center" onClick={() => setPermanent(false)}>Just today</Chip>
        <Chip on={permanent} aria-pressed={permanent} className="flex-1 justify-center" onClick={() => setPermanent(true)}>Always in my program</Chip>
      </div>
      {ex.swapped && <Button onClick={() => onPick(planned.id, false)}>Back to {planned.name}</Button>}
      <ul className="m-0 flex list-none flex-col rounded-[20px] bg-surface p-0">
        {(options ?? []).map((o, i) => (
          <li key={o.id} className={i ? 'border-0 border-t border-rule' : ''}>
            <button type="button" onClick={() => onPick(o.id, permanent)}
              className="flex w-full items-center gap-3 border-0 bg-transparent p-2 text-left">
              <ExercisePhoto exercise={o} className="h-14 w-18 shrink-0 rounded-xl" />
              <span>
                <span className="block text-[17px] font-semibold leading-tight">{o.name}</span>
                <span className="block text-sm text-soft">{muscleAndEquipment(o)}</span>
              </span>
            </button>
          </li>
        ))}
        {options?.length === 0 && <li className="p-3.5 text-soft">Nothing close in the library.</li>}
        {!options && <li className="p-3.5 text-soft">{failed ? 'Could not load suggestions.' : 'Loading…'}</li>}
      </ul>
      <Button onClick={() => setBrowsing(true)}>Browse all exercises</Button>
    </Sheet>
  )
}
