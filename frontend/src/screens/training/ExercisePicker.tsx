import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { training, type Exercise } from '../../lib/training'
import { equipment, humanize, muscleLabel, patterns } from '../../lib/format'

let cache: Exercise[] | null = null

/** Loads the library once per page load; custom exercises are added to the cache when created. */
export function useExercises(): Exercise[] {
  const [list, setList] = useState<Exercise[]>(cache ?? [])
  useEffect(() => {
    if (cache) return
    training.exercises().then((l) => {
      cache = l
      setList(l)
    })
  }, [])
  return list
}

interface Props {
  title?: string
  onPick: (e: Exercise) => void
  onClose: () => void
}

/** Search the library by name, alias or muscle, or add a custom exercise. */
export function ExercisePicker({ title = 'Pick an exercise', onPick, onClose }: Props) {
  const all = useExercises()
  const [query, setQuery] = useState('')
  const [muscle, setMuscle] = useState('')
  const [creating, setCreating] = useState(false)

  const shown = useMemo(() => {
    const q = query.trim().toLowerCase()
    return all.filter((e) => {
      if (muscle && e.primaryMuscle !== muscle) return false
      if (!q) return true
      return e.name.toLowerCase().includes(q) || e.aliases.some((a) => a.includes(q))
    })
  }, [all, query, muscle])

  return (
    <div className="sheet" role="dialog" aria-label={title}>
      <div className="sheet-body card">
        <div className="row spread">
          <h2>{title}</h2>
          <button className="link" onClick={onClose}>Close</button>
        </div>
        <div className="row">
          <input placeholder="Search" value={query} onChange={(e) => setQuery(e.target.value)} autoFocus />
          <select value={muscle} onChange={(e) => setMuscle(e.target.value)} aria-label="Muscle">
            <option value="">All muscles</option>
            {Object.entries(muscleLabel).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
          </select>
        </div>
        <ul className="picklist">
          {shown.map((e) => (
            <li key={e.id}>
              <button onClick={() => onPick(e)}>
                <span>{e.name}</span>
                <span className="muted small">{muscleLabel[e.primaryMuscle]} · {humanize(e.equipment)}</span>
              </button>
            </li>
          ))}
          {shown.length === 0 && <li className="muted">Nothing found.</li>}
        </ul>
        {creating ? (
          <CustomExerciseForm initialName={query} onCreated={(e) => { cache = [...(cache ?? []), e]; onPick(e) }} />
        ) : (
          <button onClick={() => setCreating(true)}>Not in the list? Add your own</button>
        )}
      </div>
    </div>
  )
}

function CustomExerciseForm({ initialName, onCreated }: { initialName: string; onCreated: (e: Exercise) => void }) {
  const [name, setName] = useState(initialName)
  const [primaryMuscle, setMuscle] = useState('CHEST')
  const [pattern, setPattern] = useState('HORIZONTAL_PUSH')
  const [equip, setEquip] = useState('MACHINE')
  const [error, setError] = useState<string | null>(null)

  const submit = async (ev: FormEvent) => {
    ev.preventDefault()
    try {
      onCreated(await training.createExercise({ name, primaryMuscle, pattern, equipment: equip }))
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save')
    }
  }

  return (
    <form onSubmit={submit} className="stack">
      <label>Name<input value={name} onChange={(e) => setName(e.target.value)} required maxLength={80} /></label>
      <div className="row">
        <label>Main muscle
          <select value={primaryMuscle} onChange={(e) => setMuscle(e.target.value)}>
            {Object.entries(muscleLabel).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
          </select>
        </label>
        <label>Movement
          <select value={pattern} onChange={(e) => setPattern(e.target.value)}>
            {patterns.map((p) => <option key={p} value={p}>{humanize(p)}</option>)}
          </select>
        </label>
        <label>Equipment
          <select value={equip} onChange={(e) => setEquip(e.target.value)}>
            {equipment.map((p) => <option key={p} value={p}>{humanize(p)}</option>)}
          </select>
        </label>
      </div>
      <button className="primary" type="submit">Add exercise</button>
      {error && <p className="error">{error}</p>}
    </form>
  )
}
