import { Button } from '../../../components/ui/Button'
import { Chip } from '../../../components/ui/Chip'
import { Sheet } from '../../../components/ui/Sheet'
import { RestWheel } from '../../../components/RestWheel'
import { effortLabel, kg } from '../../../lib/format'
import { DEFAULT_REST } from '../../../lib/rest'
import { nextDrop, sidesLabel, typeLabel, type Draft } from '../../../lib/sets'
import type { SessionExercise, SetType, Sides, SlotSettings } from '../../../lib/training'

const STEPS = [0.5, 1, 1.25, 2, 2.5, 5, 10]
const EFFORTS = [0, 1, 2, 3]
const PAUSES = [1, 2, 3]

interface Props {
  ex: SessionExercise
  draft: Draft
  step: number
  onChange: (d: Partial<Draft>) => void
  onSettings: (s: SlotSettings) => void
  onClose: () => void
}

/** Everything about a set beyond weight and reps. Most sets never need it. */
export function SetOptionsSheet({ ex, draft, step, onChange, onSettings, onClose }: Props) {
  const oneSided = draft.sides !== 'BOTH'
  const types = (['NORMAL', 'WARM_UP', 'DROP'] as SetType[]).filter((t) => t !== 'DROP' || draft.hold == null)
  return (
    <Sheet title="Set options" description={ex.exercise.name} onClose={onClose}>
      <Options ask="Type of set" value={draft.type} options={types.map((t) => [t, typeLabel[t]])}
        onPick={(type) => onChange({
          type, stages: type === 'DROP' ? [draft.stages[0], draft.stages[1] ?? nextDrop(draft.stages[0], step)] : draft.stages.slice(0, 1),
        })} />
      <Options ask="How many more reps could you have done?" value={draft.rir == null ? null : Math.min(3, draft.rir)}
        options={EFFORTS.map((n) => [n, effortLabel(n)])} onPick={(n) => onChange({ rir: draft.rir === n ? null : n })} />
      <Options ask="Arms or legs working" value={draft.sides} options={Object.entries(sidesLabel) as [Sides, string][]}
        onPick={(sides) => onChange({ sides, otherReps: sides === 'BOTH' ? null : draft.otherReps })} />
      {oneSided && draft.hold == null && (
        <Chip className="self-start" on={draft.otherReps != null} aria-pressed={draft.otherReps != null}
          onClick={() => onChange({ otherReps: draft.otherReps == null ? draft.stages[0].reps : null })}>Left and right differ</Chip>
      )}
      <Options ask="Pause in each rep, or hold one position for time" value={draft.hold != null ? 'hold' : draft.pause ?? 0}
        options={[[0, 'No pause'], ...PAUSES.map((n): [number, string] => [n, `${n} s pause`]), ['hold', 'Timed hold']]}
        onPick={(v) => onChange(v === 'hold'
          ? { hold: draft.hold ?? '30', pause: null, type: draft.type === 'DROP' ? 'NORMAL' : draft.type, stages: draft.stages.slice(0, 1) }
          : { hold: null, pause: v === 0 ? null : Number(v) })} />
      {ex.slotId && (
        <>
          <h3 className="m-0 mt-2 border-0 border-t border-rule pt-4 text-base font-semibold">Kept for this exercise</h3>
          <Options ask={`Weight step of − and +${ex.machine ? ` on the ${ex.machine.brand}` : ''}`} value={step}
            options={[...new Set([...STEPS, step])].sort((a, b) => a - b).map((s) => [s, `${kg(s)} kg`])}
            onPick={(s) => onSettings({ weightStepKg: s })} />
          <span className="text-sm text-soft">Rest between sets</span>
          <RestWheel value={ex.restSeconds ?? DEFAULT_REST} onChange={(s) => onSettings({ restSeconds: s })} />
        </>
      )}
      <Button look="primary" className="mt-1 shrink-0" onClick={onClose}>Done</Button>
    </Sheet>
  )
}

interface OptionsProps<T> {
  ask: string
  value: T | null
  options: [T, string][]
  onPick: (v: T) => void
}

function Options<T extends string | number>({ ask, value, options, onPick }: OptionsProps<T>) {
  return (
    <div role="group" aria-label={ask} className="flex flex-col gap-2">
      <span className="text-sm text-soft">{ask}</span>
      <div className="flex flex-wrap gap-2">
        {options.map(([v, text]) => <Chip key={v} on={v === value} aria-pressed={v === value} onClick={() => onPick(v)}>{text}</Chip>)}
      </div>
    </div>
  )
}
