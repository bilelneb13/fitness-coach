import { useEffect, useRef, useState } from 'react'
import { Minus, Plus, X } from 'lucide-react'
import { Button } from '../../../components/ui/Button'
import { Chip } from '../../../components/ui/Chip'
import { RestWheel } from '../../../components/RestWheel'
import { effortLabel, kg, nudge, parseNumber } from '../../../lib/format'
import { clock, DEFAULT_REST } from '../../../lib/rest'
import {
  draftFor, nextDrop, platesText, setsDone, sidesLabel, toDetails, toggleAddon, typeLabel, typeWeight, weightParts,
  type Draft, type Stage,
} from '../../../lib/sets'
import type { SessionExercise, SetDetails, SetType, SetView, Sides, SlotSettings } from '../../../lib/training'

interface Props {
  ex: SessionExercise
  editing: SetView | null
  onSubmit: (v: SetDetails) => Promise<void>
  onDelete: () => void
  onCancelEdit: () => void
  onSettings: (s: SlotSettings) => void
  onError: (m: string | null) => void
}

const STEPS = [0.5, 1, 1.25, 2, 2.5, 5, 10]
const EFFORTS = [0, 1, 2, 3]
const PAUSES = [1, 2, 3]
type Panel = 'type' | 'effort' | 'pause' | 'sides' | 'step' | 'rest'

/** Weight, reps and a button. Everything else is a chip that opens only when needed. */
export function SetEntry({ ex, editing, onSubmit, onDelete, onCancelEdit, onSettings, onError }: Props) {
  const [draft, setDraft] = useState<Draft>(() => draftFor(ex, editing))
  const [panel, setPanel] = useState<Panel | null>(null)
  const [saving, setSaving] = useState(false)

  const step = ex.weightStepKg > 0 ? ex.weightStepKg : 2.5
  const rest = ex.restSeconds ?? DEFAULT_REST
  const bodyweight = ex.exercise.equipment === 'BODYWEIGHT'
  const addons = ex.machine?.addonsKg ?? []
  const change = (d: Partial<Draft>) => setDraft((old) => ({ ...old, ...d }))
  const choose = (d: Partial<Draft>) => {
    change(d)
    setPanel(null)
  }
  const setStage = (i: number, s: Stage) => change({ stages: draft.stages.map((old, j) => (j === i ? s : old)) })

  // Prefill when a set is logged, removed or opened for a correction, or when the machine changes.
  const key = `${ex.exercise.id}/${ex.machine?.id ?? ''}/${ex.logged.length}/${editing?.id ?? ''}`
  const shown = useRef(key)
  useEffect(() => {
    if (shown.current === key) return
    shown.current = key
    setDraft(draftFor(ex, editing))
    setPanel(null)
  }, [key, ex, editing])

  const submit = async () => {
    const details = toDetails(draft)
    if (typeof details === 'string') return onError(details)
    setSaving(true)
    try {
      await onSubmit(details)
    } finally {
      setSaving(false)
    }
  }

  const setType = (type: SetType) => choose({
    type, stages: type === 'DROP' ? [draft.stages[0], draft.stages[1] ?? nextDrop(draft.stages[0], step)] : draft.stages.slice(0, 1),
  })

  const oneSided = draft.sides !== 'BOTH'
  const plates = ex.exercise.equipment === 'BARBELL' ? platesText(parseNumber(draft.stages[0].weight)) : null
  const unit = (s: Stage) => {
    const n = parseNumber(s.weight) ?? 0
    if (bodyweight) return n < 0 ? 'kg of help' : 'kg added'
    return weightParts(s) ?? (ex.exercise.equipment === 'DUMBBELL' ? 'kg per hand' : 'kg')
  }
  const title = (i: number) => {
    if (i > 0) return `Drop ${i}, no rest`
    if (editing) return 'Correct this set'
    return draft.type === 'WARM_UP' ? 'Warm-up set' : `Set ${setsDone(ex) + 1}`
  }

  const chips: [Panel, string][] = [
    ['type', typeLabel[draft.type]],
    ['effort', draft.rir == null ? 'How hard?' : effortLabel(draft.rir)],
    ['pause', draft.hold != null ? 'Timed hold' : draft.pause ? `${draft.pause} s pause` : 'No pause'],
    ['sides', sidesLabel[draft.sides]],
  ]
  if (ex.slotId) chips.push(['step', `± ${kg(step)} kg`], ['rest', `Rest ${clock(rest)}`])

  return (
    <div className="flex flex-col gap-2.5 border-0 border-t border-rule pt-3">
      {draft.stages.map((s, i) => (
        <div key={i} className="flex flex-col gap-2">
          <div className="flex items-center justify-between text-sm text-soft">
            <span>{title(i)}</span>
            {i > 1 && (
              <button type="button" aria-label={`Remove drop ${i}`} onClick={() => change({ stages: draft.stages.filter((_, j) => j !== i) })}
                className="grid size-8 place-items-center rounded-full border-0 bg-transparent p-0 text-soft"><X size={18} aria-hidden /></button>
            )}
          </div>
          <div className="grid grid-cols-[minmax(0,1.35fr)_minmax(0,1fr)] gap-2.5">
            <Stepper label="weight" unit={unit(s)} decimal value={s.weight} onChange={(v) => setStage(i, typeWeight(s, v))}
              onStep={(dir) => setStage(i, typeWeight(s, nudge(s.weight, dir * step, bodyweight ? -200 : 0)))} />
            {draft.hold != null ? i === 0 && (
              <Stepper label="seconds" unit={oneSided ? 's per side' : 'seconds'} value={draft.hold} onChange={(hold) => change({ hold })}
                onStep={(dir) => change({ hold: nudge(draft.hold!, dir * 5, 0) })} />
            ) : (
              <Stepper label="reps" unit={oneSided ? (draft.otherReps != null && i === 0 ? 'reps left' : 'per side') : 'reps'} value={s.reps}
                onChange={(reps) => setStage(i, { ...s, reps })} onStep={(dir) => setStage(i, { ...s, reps: nudge(s.reps, dir, 0) })} />
            )}
            {i === 0 && oneSided && draft.hold == null && draft.otherReps != null && (
              <div className="col-start-2">
                <Stepper label="reps right" unit="reps right" value={draft.otherReps} onChange={(otherReps) => change({ otherReps })}
                  onStep={(dir) => change({ otherReps: nudge(draft.otherReps!, dir, 0) })} />
              </div>
            )}
          </div>
          {addons.length > 0 && (
            <div className="flex flex-wrap items-center gap-2" role="group" aria-label="Add-on weights">
              <span className="text-sm text-soft">Add-on</span>
              {addons.map((a) => (
                <Chip key={a} on={s.addons.includes(a)} aria-pressed={s.addons.includes(a)} onClick={() => setStage(i, toggleAddon(s, a))}>+{kg(a)} kg</Chip>
              ))}
            </div>
          )}
        </div>
      ))}
      {plates && <div className="text-sm text-soft">{plates}</div>}
      {draft.type === 'DROP' && draft.stages.length < 8 && (
        <Button className="self-start" onClick={() => change({ stages: [...draft.stages, nextDrop(draft.stages[draft.stages.length - 1], step)] })}>
          <Plus size={18} aria-hidden /> Add a drop
        </Button>
      )}

      <div className="flex flex-wrap gap-2">
        {chips.map(([p, text]) => (
          <Chip key={p} on={panel === p} aria-expanded={panel === p} onClick={() => setPanel(panel === p ? null : p)}
            aria-label={p === 'step' ? `Weight step ${kg(step)} kg` : undefined}>{text}</Chip>
        ))}
      </div>

      {panel && (
        <div className="flex flex-col gap-2 rounded-2xl bg-ground p-3">
          {panel === 'type' && (
            <Options ask="What kind of set is it?" value={draft.type} onPick={setType}
              options={(['NORMAL', 'WARM_UP', 'DROP'] as SetType[])
                .filter((t) => t !== 'DROP' || draft.hold == null).map((t) => [t, typeLabel[t]])} />
          )}
          {panel === 'effort' && (
            <Options ask="How many more reps could you have done?" value={draft.rir == null ? null : Math.min(3, draft.rir)}
              onPick={(n) => choose({ rir: draft.rir === n ? null : n })} options={EFFORTS.map((n) => [n, effortLabel(n)])} />
          )}
          {panel === 'pause' && (
            <Options ask="Hold during each rep, or hold one position for time" value={draft.hold != null ? 'hold' : draft.pause ?? 0}
              onPick={(v) => choose(v === 'hold'
                ? { hold: draft.hold ?? '30', pause: null, type: draft.type === 'DROP' ? 'NORMAL' : draft.type, stages: draft.stages.slice(0, 1) }
                : { hold: null, pause: v === 0 ? null : Number(v) })}
              options={[[0, 'No pause'], ...PAUSES.map((n): [number, string] => [n, `${n} s pause`]), ['hold', 'Timed hold']]} />
          )}
          {panel === 'sides' && (
            <>
              <Options ask="Arms or legs working" value={draft.sides} options={Object.entries(sidesLabel) as [Sides, string][]}
                onPick={(sides) => choose({ sides, otherReps: sides === 'BOTH' ? null : draft.otherReps })} />
              {oneSided && draft.hold == null && (
                <Button look="text" className="self-start" onClick={() => choose({ otherReps: draft.otherReps == null ? draft.stages[0].reps : null })}>
                  {draft.otherReps == null ? 'Left and right differ' : 'Same reps on both sides'}
                </Button>
              )}
            </>
          )}
          {panel === 'step' && (
            <Options ask={`How much − and + change the weight${ex.machine ? ` on the ${ex.machine.brand}` : ''}. Your next target goes up by the same step.`}
              value={step} onPick={(s) => { onSettings({ weightStepKg: s }); setPanel(null) }}
              options={[...new Set([...STEPS, step])].sort((a, b) => a - b).map((s) => [s, `${kg(s)} kg`])} />
          )}
          {panel === 'rest' && (
            <>
              <span className="text-sm text-soft">Rest between sets of this exercise</span>
              <RestWheel value={rest} onChange={(s) => onSettings({ restSeconds: s })} />
            </>
          )}
        </div>
      )}

      <Button look="primary" disabled={saving} onClick={submit}>{editing ? 'Save correction' : draft.type === 'DROP' ? 'Log drop set' : 'Log set'}</Button>
      {editing && (
        <div className="flex justify-between">
          <Button look="text" onClick={onCancelEdit}>Cancel</Button>
          <Button look="text" onClick={onDelete}>Delete this set</Button>
        </div>
      )}
    </div>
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
    <>
      <span className="text-sm text-soft">{ask}</span>
      <div className="flex flex-wrap gap-2">
        {options.map(([v, text]) => <Chip key={v} on={v === value} aria-pressed={v === value} onClick={() => onPick(v)}>{text}</Chip>)}
      </div>
    </>
  )
}

interface StepperProps {
  label: string
  unit: string
  value: string
  decimal?: boolean
  onChange: (v: string) => void
  onStep: (dir: 1 | -1) => void
}

function Stepper({ label, unit, value, decimal, onChange, onStep }: StepperProps) {
  const button = 'grid h-13 w-11 shrink-0 place-items-center rounded-[14px] border-0 bg-raised p-0 text-ink transition-transform active:scale-95'
  return (
    <div className="flex min-w-0 items-start gap-1">
      <button type="button" aria-label={`Less ${label}`} className={button} onClick={() => onStep(-1)}><Minus size={20} aria-hidden /></button>
      <label className="flex min-w-0 flex-1 flex-col items-center gap-0.5 text-center text-[13px] leading-tight text-soft">
        <input aria-label={label} inputMode={decimal ? 'decimal' : 'numeric'} value={value} placeholder="–"
          onChange={(e) => onChange(e.target.value)} onFocus={(e) => e.target.select()}
          className="h-9 w-full rounded-none border-0 border-b-2 border-soft/50 bg-transparent p-0 text-center font-display text-[30px] font-semibold leading-none tabular-nums text-ink" />
        {unit}
      </label>
      <button type="button" aria-label={`More ${label}`} className={button} onClick={() => onStep(1)}><Plus size={20} aria-hidden /></button>
    </div>
  )
}
