import { useEffect, useRef, useState } from 'react'
import { Minus, Plus } from 'lucide-react'
import { Button } from '../../../components/ui/Button'
import { Chip } from '../../../components/ui/Chip'
import { RestWheel } from '../../../components/RestWheel'
import { effortLabel, kg, nextSetDefaults, nudge, parseNumber } from '../../../lib/format'
import { clock, DEFAULT_REST } from '../../../lib/rest'
import type { SessionExercise, SetView, SlotSettings } from '../../../lib/training'

export interface SetValues {
  weightKg: number
  reps: number
  rir: number | null
}

interface Props {
  ex: SessionExercise
  editing: SetView | null
  onSubmit: (v: SetValues) => Promise<void>
  onDelete: () => void
  onCancelEdit: () => void
  onSettings: (s: SlotSettings) => void
  onError: (m: string | null) => void
}

const STEPS = [0.5, 1, 1.25, 2, 2.5, 5, 10]
const EFFORTS = [0, 1, 2, 3]

/** Weight, reps and a button. Everything else is a chip that opens only when needed. */
export function SetEntry({ ex, editing, onSubmit, onDelete, onCancelEdit, onSettings, onError }: Props) {
  const first = nextSetDefaults(ex.target, ex.logged.length, ex.logged[ex.logged.length - 1])
  const [weight, setWeight] = useState(first.weight)
  const [reps, setReps] = useState(first.reps)
  const [rir, setRir] = useState<number | null>(null)
  const [panel, setPanel] = useState<'effort' | 'step' | 'rest' | null>(null)
  const [saving, setSaving] = useState(false)

  const step = ex.weightStepKg > 0 ? ex.weightStepKg : 2.5
  const rest = ex.restSeconds ?? DEFAULT_REST

  // Prefill when a set is logged, removed or opened for a correction.
  const key = `${ex.exercise.id}/${ex.logged.length}/${editing?.id ?? ''}`
  const shown = useRef(key)
  useEffect(() => {
    if (shown.current === key) return
    shown.current = key
    if (editing) {
      setWeight(kg(editing.weightKg))
      setReps(String(editing.reps))
      setRir(editing.rir)
    } else {
      const d = nextSetDefaults(ex.target, ex.logged.length, ex.logged[ex.logged.length - 1])
      setWeight(d.weight)
      setReps(d.reps)
      setRir(null)
    }
    setPanel(null)
  }, [key, editing, ex.target, ex.logged])

  const submit = async () => {
    const w = weight.trim() === '' ? 0 : parseNumber(weight)
    const r = parseNumber(reps)
    if (w == null) return onError('Check the weight')
    if (r == null) return onError('Enter the reps you did')
    setSaving(true)
    try {
      await onSubmit({ weightKg: w, reps: Math.round(r), rir })
    } finally {
      setSaving(false)
    }
  }

  const toggle = (p: typeof panel) => setPanel(panel === p ? null : p)

  return (
    <div className="flex flex-col gap-2.5 border-0 border-t border-rule pt-3">
      <div className="text-sm text-soft">{editing ? `Correct set ${editing.setNumber}` : `Set ${ex.logged.length + 1}`}</div>
      <div className="grid grid-cols-[minmax(0,1.35fr)_minmax(0,1fr)] gap-2.5">
        <Stepper label="weight" unit="kg" decimal value={weight} onChange={setWeight}
          onStep={(dir) => setWeight(nudge(weight, dir * step, 0))} />
        <Stepper label="reps" unit="reps" value={reps} onChange={setReps}
          onStep={(dir) => setReps(nudge(reps, dir, 0))} />
      </div>

      <div className="flex flex-wrap gap-2">
        <Chip on={panel === 'effort'} aria-expanded={panel === 'effort'} onClick={() => toggle('effort')}>
          {rir == null ? 'How hard?' : effortLabel(rir)}
        </Chip>
        {ex.slotId && (
          <>
            <Chip on={panel === 'step'} aria-expanded={panel === 'step'} aria-label={`Weight step ${kg(step)} kg`} onClick={() => toggle('step')}>± {kg(step)} kg</Chip>
            <Chip on={panel === 'rest'} aria-expanded={panel === 'rest'} onClick={() => toggle('rest')}>Rest {clock(rest)}</Chip>
          </>
        )}
      </div>

      {panel && (
        <div className="flex flex-col gap-2 rounded-2xl bg-ground p-3">
          {panel === 'effort' && (
            <>
              <span className="text-sm text-soft">How many more reps could you have done?</span>
              <div className="flex flex-wrap gap-2">
                {EFFORTS.map((n) => (
                  <Chip key={n} on={rir === n || (n === 3 && rir != null && rir > 3)}
                    onClick={() => { setRir(rir === n ? null : n); setPanel(null) }}>{effortLabel(n)}</Chip>
                ))}
              </div>
            </>
          )}
          {panel === 'step' && (
            <>
              <span className="text-sm text-soft">How much − and + change the weight. Your next target goes up by the same step.</span>
              <div className="flex flex-wrap gap-2">
                {STEPS.map((s) => (
                  <Chip key={s} on={s === step} onClick={() => { onSettings({ weightStepKg: s }); setPanel(null) }}>{s} kg</Chip>
                ))}
              </div>
            </>
          )}
          {panel === 'rest' && (
            <>
              <span className="text-sm text-soft">Rest between sets of this exercise</span>
              <RestWheel value={rest} onChange={(s) => onSettings({ restSeconds: s })} />
            </>
          )}
        </div>
      )}

      <Button look="primary" disabled={saving} onClick={submit}>{editing ? 'Save correction' : 'Log set'}</Button>
      {editing && (
        <div className="flex justify-between">
          <Button look="text" onClick={onCancelEdit}>Cancel</Button>
          <Button look="text" onClick={onDelete}>Delete set {editing.setNumber}</Button>
        </div>
      )}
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
      <label className="flex min-w-0 flex-1 flex-col items-center gap-0.5 text-[13px] text-soft">
        <input aria-label={label} inputMode={decimal ? 'decimal' : 'numeric'} value={value} placeholder="–"
          onChange={(e) => onChange(e.target.value)} onFocus={(e) => e.target.select()}
          className="h-9 w-full rounded-none border-0 border-b-2 border-soft/50 bg-transparent p-0 text-center font-display text-[30px] font-semibold leading-none tabular-nums text-ink" />
        {unit}
      </label>
      <button type="button" aria-label={`More ${label}`} className={button} onClick={() => onStep(1)}><Plus size={20} aria-hidden /></button>
    </div>
  )
}
