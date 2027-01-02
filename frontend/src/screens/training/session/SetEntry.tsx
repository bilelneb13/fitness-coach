import { useEffect, useRef, useState, type ReactNode } from 'react'
import { Minus, Plus, SlidersHorizontal, X } from 'lucide-react'
import { Button } from '../../../components/ui/Button'
import { Chip } from '../../../components/ui/Chip'
import { kg, nudge, parseNumber } from '../../../lib/format'
import {
  draftFor, nextDrop, optionsText, platesText, setsDone, toDetails, toggleAddon, typeWeight, weightParts, type Draft, type Stage,
} from '../../../lib/sets'
import type { SessionExercise, SetDetails, SetView, SlotSettings } from '../../../lib/training'
import { HoldTimer } from './HoldTimer'
import { SetOptionsSheet } from './SetOptionsSheet'

interface Props {
  ex: SessionExercise
  editing: SetView | null
  /** What was done last time, shown next to the set number. */
  guide: ReactNode
  onSubmit: (v: SetDetails) => Promise<void>
  onDelete: () => void
  onCancelEdit: () => void
  onSettings: (s: SlotSettings) => void
  onError: (m: string | null) => void
}

/** Weight, reps and a button. Everything else is behind "Set options". */
export function SetEntry({ ex, editing, guide, onSubmit, onDelete, onCancelEdit, onSettings, onError }: Props) {
  const [draft, setDraft] = useState<Draft>(() => draftFor(ex, editing))
  const [options, setOptions] = useState(false)
  const [saving, setSaving] = useState(false)

  const step = ex.weightStepKg > 0 ? ex.weightStepKg : 2.5
  const bodyweight = ex.exercise.equipment === 'BODYWEIGHT'
  const addons = ex.machine?.addonsKg ?? []
  const change = (d: Partial<Draft>) => setDraft((old) => ({ ...old, ...d }))
  const setStage = (i: number, s: Stage) => change({ stages: draft.stages.map((old, j) => (j === i ? s : old)) })

  // Prefill when a set is logged, removed or opened for a correction, or when the machine changes.
  const key = `${ex.exercise.id}/${ex.machine?.id ?? ''}/${ex.logged.length}/${editing?.id ?? ''}`
  const shown = useRef(key)
  useEffect(() => {
    if (shown.current === key) return
    shown.current = key
    setDraft(draftFor(ex, editing))
    setOptions(false)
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

  const stepWeight = (i: number, dir: 1 | -1) => {
    const s = draft.stages[i]
    setStage(i, typeWeight(s, nudge(s.weight, dir * step, bodyweight ? -200 : 0)))
  }
  const addonChips = (i: number) => addons.map((a) => {
    const s = draft.stages[i]
    return <Chip key={a} on={s.addons.includes(a)} aria-pressed={s.addons.includes(a)} onClick={() => setStage(i, toggleAddon(s, a))}>+{kg(a)} kg</Chip>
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
    return draft.type === 'WARM_UP' ? 'Warm-up set' : `Set ${setsDone(ex) + 1}${setsDone(ex) < ex.sets ? ` of ${ex.sets}` : ''}`
  }

  const changed = optionsText(draft)
  const first = draft.stages[0]
  const big = 'font-display font-semibold leading-none tabular-nums'
  // A long weight such as 102.75 has to fit between the buttons.
  const weightSize = `min(52px, ${Math.round(225 / Math.max(2, first.weight.length))}cqw)`

  return (
    <div className="flex flex-col gap-3">
      <div className="flex items-start justify-between gap-3">
        <span className="pt-0.5 font-medium">{title(0)}</span>
        {guide}
      </div>
      <div className="flex items-start justify-between gap-2 max-[359px]:flex-wrap">
        <div className="flex min-w-0 flex-1 items-start max-[359px]:min-w-full gap-1.5">
          <Round label="Less weight" onClick={() => stepWeight(0, -1)}><Minus size={22} aria-hidden /></Round>
          <label className="@container flex min-w-0 flex-1 flex-col items-center gap-1 text-center text-sm leading-tight text-soft">
            <input aria-label="weight" inputMode="decimal" value={first.weight} placeholder="0"
              onChange={(e) => setStage(0, typeWeight(first, e.target.value))} onFocus={(e) => e.target.select()}
              style={{ fontSize: weightSize }} className={`${big} h-14 w-full rounded-lg border-0 bg-transparent p-0 text-center text-ink placeholder:text-soft/50`} />
            {unit(first)}
          </label>
          <Round label="More weight" onClick={() => stepWeight(0, 1)}><Plus size={22} aria-hidden /></Round>
        </div>
        {draft.hold != null ? (
          <Count label="seconds" unit={oneSided ? 's per side' : 'seconds'} value={draft.hold} big={big}
            onChange={(hold) => change({ hold })} onStep={(dir) => change({ hold: nudge(draft.hold!, dir * 5, 0) })} />
        ) : (
          <Count label="reps" unit={draft.otherReps != null ? 'left' : oneSided ? 'per side' : 'reps'} value={first.reps} big={big}
            onChange={(reps) => setStage(0, { ...first, reps })} onStep={(dir) => setStage(0, { ...first, reps: nudge(first.reps, dir, 0) })} />
        )}
      </div>
      {oneSided && draft.hold == null && draft.otherReps != null && (
        <div className="flex justify-end">
          <Count label="reps right" unit="right" value={draft.otherReps} big={big} onChange={(otherReps) => change({ otherReps })}
            onStep={(dir) => change({ otherReps: nudge(draft.otherReps!, dir, 0) })} />
        </div>
      )}
      {draft.hold != null && !editing && (
        <HoldTimer key={key} goal={Number(draft.hold) || 0} onStop={(s) => change({ hold: String(s) })} />
      )}
      {plates && <div className="text-sm text-soft">{plates}</div>}

      <div className="flex flex-wrap items-center gap-2">
        {addonChips(0)}
        <Chip on={changed !== ''} className="ml-auto gap-1.5" aria-haspopup="dialog" onClick={() => setOptions(true)}>
          <SlidersHorizontal size={16} aria-hidden /> {changed || 'Set options'}
        </Chip>
      </div>

      {draft.stages.slice(1).map((s, n) => {
        const i = n + 1
        return (
          <div key={i} className="flex flex-col gap-2 rounded-2xl bg-ground/60 p-2.5">
            <div className="flex min-h-8 items-center justify-between text-sm text-soft">
              <span>{title(i)}</span>
              {i > 1 && (
                <button type="button" aria-label={`Remove drop ${i}`} onClick={() => change({ stages: draft.stages.filter((_, j) => j !== i) })}
                  className="grid size-8 place-items-center rounded-full border-0 bg-transparent p-0 text-soft"><X size={18} aria-hidden /></button>
              )}
            </div>
            <div className="grid grid-cols-[minmax(0,1.35fr)_minmax(0,1fr)] gap-2.5">
              <Stepper label="weight" unit={unit(s)} decimal value={s.weight} onChange={(v) => setStage(i, typeWeight(s, v))} onStep={(dir) => stepWeight(i, dir)} />
              <Stepper label="reps" unit={oneSided ? 'per side' : 'reps'} value={s.reps}
                onChange={(reps) => setStage(i, { ...s, reps })} onStep={(dir) => setStage(i, { ...s, reps: nudge(s.reps, dir, 0) })} />
            </div>
            {addons.length > 0 && <div className="flex flex-wrap gap-2">{addonChips(i)}</div>}
          </div>
        )
      })}
      {draft.type === 'DROP' && draft.stages.length < 8 && (
        <Button className="self-start" onClick={() => change({ stages: [...draft.stages, nextDrop(draft.stages[draft.stages.length - 1], step)] })}>
          <Plus size={18} aria-hidden /> Add a drop
        </Button>
      )}

      <Button look="primary" className="min-h-14" disabled={saving} onClick={submit}>{editing ? 'Save correction' : draft.type === 'DROP' ? 'Log drop set' : 'Log set'}</Button>
      {editing && (
        <div className="flex justify-between">
          <Button look="text" onClick={onCancelEdit}>Cancel</Button>
          <Button look="text" onClick={onDelete}>Delete this set</Button>
        </div>
      )}
      {options && <SetOptionsSheet ex={ex} draft={draft} step={step} onChange={change} onSettings={onSettings} onClose={() => setOptions(false)} />}
    </div>
  )
}

function Round({ label, onClick, children }: { label: string; onClick: () => void; children: ReactNode }) {
  return (
    <button type="button" aria-label={label} onClick={onClick}
      className="mt-1.5 grid size-11 shrink-0 place-items-center rounded-full border-0 bg-raised p-0 text-ink transition-transform active:scale-95">{children}</button>
  )
}

interface CountProps {
  label: string
  unit: string
  value: string
  big: string
  onChange: (v: string) => void
  onStep: (dir: 1 | -1) => void
}

/** Reps or seconds: a big number with + above −. */
function Count({ label, unit, value, big, onChange, onStep }: CountProps) {
  const button = 'grid h-10 w-11 place-items-center rounded-full border-0 bg-raised p-0 text-ink transition-transform active:scale-95'
  return (
    <div className="flex shrink-0 items-start gap-1.5">
      <label className="flex w-15 flex-col items-center gap-1 whitespace-nowrap text-center text-sm leading-tight text-soft">
        <input aria-label={label} inputMode="numeric" value={value} placeholder="–" onChange={(e) => onChange(e.target.value)} onFocus={(e) => e.target.select()}
          className={`${big} h-14 w-full rounded-lg border-0 bg-transparent p-0 text-center text-[52px] text-ink`} />
        {unit}
      </label>
      <div className="flex flex-col gap-1.5">
        <button type="button" aria-label={`More ${label}`} className={button} onClick={() => onStep(1)}><Plus size={18} aria-hidden /></button>
        <button type="button" aria-label={`Less ${label}`} className={button} onClick={() => onStep(-1)}><Minus size={18} aria-hidden /></button>
      </div>
    </div>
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
