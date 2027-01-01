import { useEffect, useState } from 'react'
import { Pencil } from 'lucide-react'
import { Button } from '../../../components/ui/Button'
import { Chip } from '../../../components/ui/Chip'
import { Sheet } from '../../../components/ui/Sheet'
import { kg, parseNumber } from '../../../lib/format'
import { loadingLabel } from '../../../lib/sets'
import {
  training, type Exercise, type Loading, type Machine, type MachineChoice, type MachineInput,
} from '../../../lib/training'

const BRANDS = ['Panatta', 'Cybex', 'Technogym', 'Hammer Strength', 'Life Fitness', 'Matrix', 'Precor', 'Gym80']
const ADDONS = [1.25, 1.75, 2.5, 3.5, 5]
const STACK_STEPS = [2.5, 5, 7, 10]

interface Props {
  exercise: Exercise
  current: Machine | null
  onClose: () => void
  onChoose: (m: Machine | null) => Promise<boolean>
}

/** Pick, add or correct the machine for an exercise. Each machine keeps its own history. */
export function MachineSheet({ exercise, current, onClose, onChoose }: Props) {
  const [choices, setChoices] = useState<MachineChoice[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [form, setForm] = useState<Machine | 'new' | null>(null)

  useEffect(() => {
    training.machines(exercise.id).then((list) => {
      setChoices(list)
      if (list.length === 0) setForm('new')
    }).catch(() => setError('Could not load your machines'))
  }, [exercise.id])

  const choose = async (m: Machine | null) => {
    if (await onChoose(m)) onClose()
    else setError('Could not save the machine')
  }

  const save = async (input: MachineInput) => {
    setError(null)
    try {
      await choose(form && form !== 'new' ? await training.updateMachine(form.id, input) : await training.addMachine(exercise.id, input))
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save the machine')
    }
  }

  return (
    <Sheet title="Which machine?" onClose={onClose}
      description="The same number is not the same load on two machines, so each keeps its own history and best.">
      {!form && choices?.map(({ machine: m, bestKg, bestReps }) => {
        const on = m.id === current?.id
        return (
          <div key={m.id} className={`flex items-stretch rounded-[18px] ${on ? 'bg-ink text-ground' : 'bg-surface text-ink'}`}>
            <button type="button" aria-pressed={on} onClick={() => choose(m)}
              className="flex min-w-0 flex-1 items-center justify-between gap-3 border-0 bg-transparent p-3.5 text-left text-inherit">
              <span>
                <span className="block text-lg font-semibold">{m.brand}</span>
                <span className="block text-sm opacity-75">
                  {loadingLabel[m.loading]}{m.addonsKg.length > 0 && `, add-ons ${m.addonsKg.map(kg).join(' and ')} kg`}
                </span>
                {m.seatNote && <span className="block text-sm opacity-75">{m.seatNote}</span>}
              </span>
              {bestKg != null && (
                <span className="shrink-0 text-right">
                  <span className="block font-display text-[22px] font-semibold">{kg(bestKg)} kg × {bestReps}</span>
                  <span className="block text-sm opacity-75">heaviest set</span>
                </span>
              )}
            </button>
            <button type="button" aria-label={`Edit ${m.brand}`} onClick={() => setForm(m)}
              className="grid w-12 shrink-0 place-items-center border-0 bg-transparent p-0 text-inherit opacity-75"><Pencil size={18} aria-hidden /></button>
          </div>
        )
      })}
      {!form && !choices && !error && <p className="m-0 text-soft">Loading…</p>}
      {!form && choices && (
        <div className="flex flex-wrap gap-2">
          <Button onClick={() => setForm('new')}>Add a machine</Button>
          {current && <Button look="text" onClick={() => choose(null)}>Don't note a machine</Button>}
        </div>
      )}
      {form && (
        <MachineForm key={form === 'new' ? 'new' : form.id} machine={form === 'new' ? null : form} onSave={save}
          defaultLoading={exercise.equipment === 'CABLE' ? 'CABLE_STACK' : exercise.equipment === 'SMITH' ? 'PLATE_LOADED' : 'WEIGHT_STACK'}
          onCancel={choices?.length ? () => setForm(null) : undefined} />
      )}
      {error && <p role="alert" className="error m-0">{error}</p>}
    </Sheet>
  )
}

interface FormProps {
  machine: Machine | null
  defaultLoading: Loading
  onSave: (m: MachineInput) => Promise<void>
  onCancel?: () => void
}

const field = 'min-h-12 w-full rounded-[14px] border border-soft/50 bg-ground px-3.5 py-0 text-ink'

function MachineForm({ machine, defaultLoading, onSave, onCancel }: FormProps) {
  const [brand, setBrand] = useState(machine?.brand ?? '')
  const [loading, setLoading] = useState<Loading>(machine?.loading ?? defaultLoading)
  const [addons, setAddons] = useState<number[]>(machine?.addonsKg ?? [])
  const [step, setStep] = useState<number | null>(machine?.stepKg ?? null)
  const [seat, setSeat] = useState(machine?.seatNote ?? '')
  const [saving, setSaving] = useState(false)
  const stack = loading !== 'PLATE_LOADED'

  const save = async () => {
    setSaving(true)
    await onSave({ brand: brand.trim(), loading, stepKg: step, addonsKg: stack ? addons : [], seatNote: seat.trim() })
    setSaving(false)
  }

  return (
    <div className="flex flex-col gap-2.5">
      <h3 className="m-0 font-display text-2xl font-semibold">{machine ? `Edit ${machine.brand}` : 'Add a machine'}</h3>
      <label className="gap-2 text-sm text-soft">Brand, or any name you'll recognise
        <input value={brand} maxLength={40} onChange={(e) => setBrand(e.target.value)} className={`${field} text-base`} />
      </label>
      <div className="flex flex-wrap gap-2">
        {BRANDS.map((b) => <Chip key={b} on={b === brand} onClick={() => setBrand(b)}>{b}</Chip>)}
      </div>

      <span className="mt-1 text-sm text-soft">How is it loaded?</span>
      <div className="flex flex-wrap gap-2">
        {(Object.entries(loadingLabel) as [Loading, string][]).map(([k, v]) => (
          <Chip key={k} on={k === loading} aria-pressed={k === loading} onClick={() => setLoading(k)}>{v}</Chip>
        ))}
      </div>

      {stack && (
        <>
          <span className="mt-1 text-sm text-soft">Small add-on weights on top of the stack, if it has any</span>
          <Amounts options={ADDONS} chosen={addons} prefix="+" label="Another add-on weight in kg"
            onToggle={(n) => setAddons(addons.includes(n) ? addons.filter((a) => a !== n) : [...addons, n].sort((a, b) => a - b).slice(0, 6))} />
          <span className="mt-1 text-sm text-soft">One step on the stack</span>
          <Amounts options={STACK_STEPS} chosen={step == null ? [] : [step]} prefix="" label="Another step in kg"
            onToggle={(n) => setStep(step === n ? null : n)} />
        </>
      )}

      <label className="mt-1 gap-2 text-sm text-soft">Your seat or pin settings (optional)
        <input value={seat} maxLength={80} placeholder="Seat 4, knee pad 2" onChange={(e) => setSeat(e.target.value)} className={`${field} text-base`} />
      </label>
      <Button look="primary" className="mt-2" disabled={saving || !brand.trim()} onClick={save}>{machine ? 'Save' : 'Use this machine'}</Button>
      {onCancel && <Button look="text" onClick={onCancel}>Back</Button>}
    </div>
  )
}

interface AmountsProps {
  options: number[]
  chosen: number[]
  prefix: string
  label: string
  onToggle: (n: number) => void
}

/** Common weights as chips, plus a box for the ones that aren't listed. */
function Amounts({ options, chosen, prefix, label, onToggle }: AmountsProps) {
  const [other, setOther] = useState('')
  const shown = [...new Set([...options, ...chosen])].sort((a, b) => a - b)
  const value = parseNumber(other)
  const valid = value != null && value >= 0.25 && value <= 50
  const add = () => {
    if (!valid) return
    const n = Math.round(value * 100) / 100
    if (!chosen.includes(n)) onToggle(n)
    setOther('')
  }
  return (
    <div className="flex flex-wrap items-center gap-2">
      {shown.map((n) => <Chip key={n} on={chosen.includes(n)} aria-pressed={chosen.includes(n)} onClick={() => onToggle(n)}>{prefix}{kg(n)} kg</Chip>)}
      <input aria-label={label} inputMode="decimal" placeholder="Other" value={other} onChange={(e) => setOther(e.target.value)}
        onKeyDown={(e) => { if (e.key === 'Enter') add() }}
        className="h-11 w-20 rounded-full border border-soft/50 bg-ground px-3 py-0 text-center text-base text-ink" />
      {valid && <Button look="text" onClick={add}>Add</Button>}
    </div>
  )
}
