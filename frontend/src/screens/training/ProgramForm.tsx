import { useState } from 'react'
import type { Exercise, ProgramInput } from '../../lib/training'
import { ExercisePicker } from './ExercisePicker'

export interface DraftSlot {
  id?: string
  exercise: Exercise | null
  typedName?: string
  guess?: boolean
  sets: number
  repMin: number
  repMax: number
  restSeconds: number | null
}

export interface DraftDay {
  id?: string
  name: string
  cardioFinisher: boolean
  slots: DraftSlot[]
}

export interface Draft {
  name: string
  days: DraftDay[]
}

export function toInput(d: Draft): ProgramInput {
  return {
    name: d.name.trim(),
    days: d.days.map((day) => ({
      id: day.id,
      name: day.name.trim() || 'Day',
      cardioFinisher: day.cardioFinisher,
      slots: day.slots.filter((s) => s.exercise).map((s) => ({
        id: s.id, exerciseId: s.exercise!.id, sets: s.sets, repMin: s.repMin, repMax: s.repMax, restSeconds: s.restSeconds,
      })),
    })),
  }
}

interface Props {
  initial: Draft
  saveLabel: string
  onSave: (input: ProgramInput) => Promise<void>
  onCancel: () => void
}

/** Edit days and exercises: sets, rep range for double progression, cardio finisher days. */
export function ProgramForm({ initial, saveLabel, onSave, onCancel }: Props) {
  const [draft, setDraft] = useState<Draft>(initial)
  const [picking, setPicking] = useState<{ day: number; slot: number | null } | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)

  const updateDay = (i: number, patch: Partial<DraftDay>) =>
    setDraft((d) => ({ ...d, days: d.days.map((day, j) => (j === i ? { ...day, ...patch } : day)) }))
  const updateSlot = (i: number, k: number, patch: Partial<DraftSlot>) =>
    updateDay(i, { slots: draft.days[i].slots.map((s, j) => (j === k ? { ...s, ...patch } : s)) })
  const moveSlot = (i: number, k: number, by: number) => {
    const slots = [...draft.days[i].slots]
    const target = k + by
    if (target < 0 || target >= slots.length) return
    ;[slots[k], slots[target]] = [slots[target], slots[k]]
    updateDay(i, { slots })
  }
  const num = (v: string, min: number, max: number) => Math.max(min, Math.min(max, parseInt(v, 10) || min))

  const missing = draft.days.flatMap((d) => d.slots).filter((s) => !s.exercise).length

  const save = async () => {
    setError(null)
    if (missing > 0) return setError(`Pick an exercise for the ${missing} line(s) marked "Pick".`)
    if (draft.days.some((d) => d.slots.length === 0)) return setError('Every day needs at least one exercise.')
    setSaving(true)
    try {
      await onSave(toInput(draft))
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save')
    } finally {
      setSaving(false)
    }
  }

  return (
    <section>
      <div className="card">
        <label>Program name<input value={draft.name} onChange={(e) => setDraft({ ...draft, name: e.target.value })} maxLength={80} /></label>
      </div>
      {draft.days.map((day, i) => (
        <div className="card" key={day.id ?? `new-${i}`}>
          <div className="row">
            <input aria-label="Day name" value={day.name} onChange={(e) => updateDay(i, { name: e.target.value })} maxLength={60} />
            <button className="link" onClick={() => setDraft({ ...draft, days: draft.days.filter((_, j) => j !== i) })}>Remove day</button>
          </div>
          <label className="check">
            <input type="checkbox" checked={day.cardioFinisher} onChange={(e) => updateDay(i, { cardioFinisher: e.target.checked })} />
            Cardio finisher on this day (aim for 2–3 a week)
          </label>
          <ul className="slots">
            {day.slots.map((s, k) => (
              <li key={s.id ?? `n-${k}`}>
                <button className={s.exercise ? 'exname' : 'exname pick'} onClick={() => setPicking({ day: i, slot: k })}>
                  {s.exercise ? s.exercise.name : `Pick: "${s.typedName}"`}
                  {s.guess && s.exercise ? <span className="muted small"> (guess for "{s.typedName}")</span> : null}
                </button>
                <div className="row nums">
                  <label>Sets<input inputMode="numeric" value={s.sets} onChange={(e) => updateSlot(i, k, { sets: num(e.target.value, 1, 10) })} /></label>
                  <label>Reps from<input inputMode="numeric" value={s.repMin} onChange={(e) => updateSlot(i, k, { repMin: num(e.target.value, 1, 50) })} /></label>
                  <label>to<input inputMode="numeric" value={s.repMax} onChange={(e) => updateSlot(i, k, { repMax: num(e.target.value, 1, 50) })} /></label>
                  <span className="icons">
                    <button aria-label="Move up" onClick={() => moveSlot(i, k, -1)}>↑</button>
                    <button aria-label="Move down" onClick={() => moveSlot(i, k, 1)}>↓</button>
                    <button aria-label="Remove" onClick={() => updateDay(i, { slots: day.slots.filter((_, j) => j !== k) })}>✕</button>
                  </span>
                </div>
              </li>
            ))}
          </ul>
          <button onClick={() => setPicking({ day: i, slot: null })}>Add exercise</button>
        </div>
      ))}
      <div className="row">
        <button onClick={() => setDraft({ ...draft, days: [...draft.days, { name: `Day ${draft.days.length + 1}`, cardioFinisher: false, slots: [] }] })}>
          Add day
        </button>
      </div>
      {error && <p className="error">{error}</p>}
      <div className="row sticky-actions">
        <button onClick={onCancel}>Cancel</button>
        <button className="primary" onClick={save} disabled={saving}>{saving ? 'Saving…' : saveLabel}</button>
      </div>
      {picking && (
        <ExercisePicker
          change={picking.slot != null}
          startMuscle={picking.slot == null ? undefined : draft.days[picking.day].slots[picking.slot].exercise?.primaryMuscle}
          startQuery={picking.slot == null ? undefined : draft.days[picking.day].slots[picking.slot].exercise ? undefined : draft.days[picking.day].slots[picking.slot].typedName}
          inUse={draft.days.flatMap((d) => d.slots).flatMap((s) => s.exercise?.id ?? [])}
          inUseLabel="In your program"
          onClose={() => setPicking(null)}
          onPick={(e) => {
            if (picking.slot == null) {
              const compound = e.compound
              updateDay(picking.day, {
                slots: [...draft.days[picking.day].slots, { exercise: e, sets: 3, repMin: compound ? 6 : 10, repMax: compound ? 10 : 15, restSeconds: null }],
              })
            } else {
              updateSlot(picking.day, picking.slot, { exercise: e, guess: false })
            }
            setPicking(null)
          }}
        />
      )}
    </section>
  )
}
