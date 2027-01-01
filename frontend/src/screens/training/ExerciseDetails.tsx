import { useEffect, useState } from 'react'
import { Info } from 'lucide-react'
import { ExercisePhoto } from '../../components/ExercisePhoto'
import { Button } from '../../components/ui/Button'
import { Sheet } from '../../components/ui/Sheet'
import { dayLabel } from '../../lib/dates'
import { humanize, muscleLabel } from '../../lib/format'
import { groupOf } from '../../lib/muscles'
import { setsLine } from '../../lib/sets'
import { training, type Exercise, type ExerciseGuide, type HistoryEntry, type Machine } from '../../lib/training'

const SHOWN = 5

interface Props {
  exercise: Exercise
  /** The machine used today. Its sessions are shown on their own, because weights don't compare across machines. */
  machine?: Machine | null
  action?: { label: string; onClick: () => void }
  onClose: () => void
}

/** How to do an exercise: photos, steps, common mistakes, muscles, and the person's own last sessions. */
export function ExerciseDetails({ exercise: e, machine, action, onClose }: Props) {
  const [guide, setGuide] = useState<ExerciseGuide | null>(null)
  const [history, setHistory] = useState<HistoryEntry[] | null>(null)
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    training.guide(e.id).then(setGuide).catch(() => setFailed(true))
    training.history(e.id).then(setHistory).catch(() => setFailed(true))
  }, [e.id])

  const onThis = machine ? history?.filter((h) => h.machineId === machine.id) ?? [] : []
  const sessions = (onThis.length ? onThis : history ?? []).slice(0, SHOWN)
  const part = groupOf(e.primaryMuscle)?.parts.find((p) => p.key === e.part && !p.muscle)
  const helping = e.secondaryMuscles.map((k) => muscleLabel[k].toLowerCase())

  return (
    <Sheet tall title={e.name} description={humanize(e.equipment)} onClose={onClose}>
      {e.photo && (
        <div className="grid shrink-0 grid-cols-2 gap-2">
          {['Start', 'Finish'].map((label, i) => (
            <figure key={label} className="m-0">
              <img src={`/exercises/${e.id}-${i}.webp`} alt={`${label} of the movement`} className="block aspect-[4/5] w-full rounded-2xl bg-raised object-cover object-[50%_30%]" />
              <figcaption className="mt-1 text-sm text-soft">{label}</figcaption>
            </figure>
          ))}
        </div>
      )}

      {guide && guide.steps.length > 0 && (
        <>
          <section>
            <h3 className={heading}>How to do it</h3>
            <ol className="m-0 mt-2 flex list-none flex-col gap-2.5 p-0">
              {guide.steps.map((s, i) => (
                <li key={s} className="flex gap-3 text-base leading-snug">
                  <span aria-hidden className="w-4 shrink-0 font-display text-xl font-semibold leading-snug text-accent-text">{i + 1}</span>{s}
                </li>
              ))}
            </ol>
          </section>
          <section className="rounded-[20px] bg-surface p-4">
            <h3 className={heading}>Common mistakes</h3>
            <ul className="m-0 mt-2 flex list-none flex-col gap-2 p-0">
              {guide.mistakes.map((s) => <li key={s} className="text-base leading-snug">{s}</li>)}
            </ul>
          </section>
        </>
      )}
      {guide?.steps.length === 0 && <p className="m-0 text-soft">You added this exercise yourself, so it has no instructions.</p>}
      {failed && <p role="alert" className="error m-0">Could not load everything. Close this and try again.</p>}

      <section>
        <h3 className={heading}>Muscles</h3>
        <p className="m-0 mt-1 text-base">
          {muscleLabel[e.primaryMuscle]}{part && `, mostly the ${part.label.toLowerCase()}`}
          {helping.length > 0 && <span className="text-soft">, with {new Intl.ListFormat('en-GB').format(helping)} helping</span>}
        </p>
      </section>

      {history && (
        <section>
          <h3 className={heading}>{onThis.length ? `Your last sessions on the ${machine?.brand}` : 'Your last sessions'}</h3>
          {sessions.length === 0 && <p className="m-0 mt-1 text-soft">You haven't done this one yet.</p>}
          <ul className="m-0 mt-1 flex list-none flex-col p-0">
            {sessions.map((h, i) => (
              <li key={`${h.date}-${h.machineId}-${i}`} className={`flex gap-3 py-2.5 ${i ? 'border-0 border-t border-solid border-rule' : ''}`}>
                <span className="w-24 shrink-0 text-sm leading-6 text-soft">{dayLabel(h.date)}</span>
                <span className="min-w-0">
                  <span className="block font-semibold tabular-nums">{setsLine(h.sets)}</span>
                  {!onThis.length && h.machineName && <span className="block text-sm text-soft">{h.machineName}</span>}
                </span>
              </li>
            ))}
          </ul>
        </section>
      )}

      {action && (
        <div className="sticky -bottom-4 -mx-4 mt-auto bg-ground px-4 py-3">
          <Button look="primary" className="w-full" onClick={action.onClick}>{action.label}</Button>
        </div>
      )}
    </Sheet>
  )
}

const heading = 'm-0 font-display text-[22px] font-semibold leading-tight'

/** A list photo that opens the details, next to the part of the row that picks the exercise. */
export function DetailsPhoto({ exercise, className, onOpen }: { exercise: Exercise; className: string; onOpen: () => void }) {
  return (
    <button type="button" aria-label={`How to do ${exercise.name}`} onClick={onOpen}
      className={`relative shrink-0 overflow-hidden rounded-xl border-0 bg-transparent p-0 ${className}`}>
      <ExercisePhoto exercise={exercise} className="size-full" />
      <span aria-hidden className="absolute bottom-1 right-1 grid size-6 place-items-center rounded-full bg-ground/80 text-ink"><Info size={15} /></span>
    </button>
  )
}
