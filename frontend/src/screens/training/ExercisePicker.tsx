import { useEffect, useMemo, useRef, useState, type FormEvent } from 'react'
import { ArrowLeftRight, Plus } from 'lucide-react'
import { Button } from '../../components/ui/Button'
import { Chip } from '../../components/ui/Chip'
import { Sheet } from '../../components/ui/Sheet'
import { DetailsPhoto, ExerciseDetails } from './ExerciseDetails'
import { training, type Exercise } from '../../lib/training'
import { equipment, humanize, muscleAndEquipment, muscleLabel, patterns } from '../../lib/format'
import { exercisesFor, groupOf, muscleGroups, searchExercises } from '../../lib/muscles'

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
  /** True when the pick replaces an exercise instead of adding one. */
  change?: boolean
  /** Opens on this muscle instead of on the list of muscles. */
  startMuscle?: string
  startQuery?: string
  /** Exercises already there, marked with the label. */
  inUse?: string[]
  inUseLabel?: string
  onPick: (e: Exercise) => void
  onClose: () => void
  /** Where "Back" goes from the first step, if anywhere. */
  onBack?: () => void
}

/** Find an exercise: by muscle, then by part of it, or by name. Or add your own. */
export function ExercisePicker({ title, change = false, startMuscle, startQuery = '', inUse = [], inUseLabel = '', onPick, onClose, onBack }: Props) {
  const all = useExercises()
  const [query, setQuery] = useState(startQuery)
  const [group, setGroup] = useState(startMuscle ? groupOf(startMuscle) : null)
  const [partKey, setPart] = useState<string | null>(null)
  const [equip, setEquip] = useState<string | null>(null)
  const [details, setDetails] = useState<Exercise | null>(null)
  const [creating, setCreating] = useState(false)
  const top = useRef<HTMLDivElement>(null)

  const searching = query.trim() !== ''
  const part = group?.parts.find((p) => p.key === partKey) ?? null
  const found = useMemo(() => searching ? { best: searchExercises(all, query), also: [] }
    : group ? exercisesFor(all, group, part) : { best: [], also: [] }, [all, searching, query, group, part])
  const available = equipment.filter((k) => [...found.best, ...found.also].some((e) => e.equipment === k))
  // A filter that fits nothing here, such as after picking another muscle, doesn't count.
  const filter = equip && available.includes(equip) ? equip : null
  const shown = (list: Exercise[]) => filter ? list.filter((e) => e.equipment === filter) : list

  useEffect(() => { top.current?.closest('[role=dialog]')?.scrollTo?.(0, 0) }, [group, partKey, equip, creating])

  const back = creating ? () => setCreating(false)
    : searching ? () => setQuery('')
    : group ? () => { setGroup(null); setPart(null); setEquip(null) }
    : onBack
  const heading = creating ? 'Add your own exercise' : searching ? 'Search' : group ? group.label : title ?? 'What do you want to train?'

  const rows = (list: Exercise[]) => (
    <ul className="m-0 flex list-none flex-col p-0">
      {list.map((e) => (
        <li key={e.id} className="flex items-center gap-3 [contain-intrinsic-size:auto_80px] [content-visibility:auto]">
          <DetailsPhoto exercise={e} className="h-16 w-21" onOpen={() => setDetails(e)} />
          <button type="button" onClick={() => onPick(e)} className="flex min-w-0 flex-1 items-center gap-3 self-stretch border-0 bg-transparent px-0 py-2 text-left">
            <span className="min-w-0 flex-1">
              <span className="block text-[17px] font-semibold leading-tight">{e.name}</span>
              <span className="block text-sm text-soft">
                {searching || e.primaryMuscle !== group?.muscles[0] || group.muscles.length > 1 ? muscleAndEquipment(e) : humanize(e.equipment)}
              </span>
              {inUse.includes(e.id) && <span className="block text-sm font-semibold text-accent-text">{inUseLabel}</span>}
            </span>
            <span aria-hidden className="grid size-11 shrink-0 place-items-center rounded-full bg-raised">
              {change ? <ArrowLeftRight size={18} /> : <Plus size={20} />}
            </span>
          </button>
        </li>
      ))}
    </ul>
  )
  const best = shown(found.best)
  const also = shown(found.also)

  return (
    <Sheet tall title={heading} onClose={onClose} onBack={back}>
      {details && (
        <ExerciseDetails exercise={details} onClose={() => setDetails(null)}
          action={{ label: change ? 'Change to this exercise' : 'Add this exercise', onClick: () => onPick(details) }} />
      )}
      <div ref={top} className="contents">
        {creating ? (
          <CustomExerciseForm initialName={query} initialMuscle={group?.muscles[0] ?? 'CHEST'}
            onCreated={(e) => { cache = [...(cache ?? []), e]; onPick(e) }} />
        ) : (
          <>
            <input type="search" aria-label="Search by name" placeholder="Search by name" value={query} onChange={(e) => setQuery(e.target.value)}
              className="min-h-13 w-full shrink-0 rounded-2xl border-0 bg-surface px-4 text-[17px] text-ink placeholder:text-soft" />

            {!searching && !group && (
              <ul className="m-0 grid list-none grid-cols-2 gap-2.5 p-0">
                {muscleGroups.map((g) => (
                  <li key={g.key}>
                    <button type="button" onClick={() => setGroup(g)}
                      className="relative block h-28 w-full overflow-hidden rounded-2xl border-0 bg-raised p-0 text-left">
                      <img src={`/exercises/${g.photo}.webp`} alt="" className="absolute inset-0 size-full object-cover object-[50%_30%]" />
                      <span className="absolute inset-0 bg-linear-to-t from-ground/90 via-ground/20 to-transparent" />
                      <span className="absolute bottom-2 left-3 font-display text-[22px] font-semibold leading-none text-ink">{g.label}</span>
                    </button>
                  </li>
                ))}
              </ul>
            )}

            {!searching && group && group.parts.length > 0 && (
              <div className="flex flex-wrap gap-2" role="group" aria-label="Part of the muscle">
                <Chip on={!part} aria-pressed={!part} onClick={() => setPart(null)}>All</Chip>
                {group.parts.map((p) => (
                  <Chip key={p.key} on={part === p} aria-pressed={part === p} onClick={() => setPart(p.key)}>{p.label}</Chip>
                ))}
              </div>
            )}
            {!searching && part && <p className="m-0 text-[15px] text-soft">{part.note}</p>}

            {available.length > 1 && (
              <select aria-label="Equipment" value={filter ?? ''} onChange={(e) => setEquip(e.target.value || null)}
                className="min-h-11 w-auto shrink-0 self-start rounded-full border-0 bg-raised px-4 text-[15px] font-medium text-ink">
                <option value="">Any equipment</option>
                {available.map((k) => <option key={k} value={k}>{humanize(k)}</option>)}
              </select>
            )}

            {best.length > 0 && (
              <section aria-label={part && !searching ? 'Best for this part' : 'Exercises'}>
                {part && !searching && <h3 className="m-0 text-[15px] font-semibold">Best for this part</h3>}
                {rows(best)}
              </section>
            )}
            {also.length > 0 && (
              <section aria-label="Also works it">
                <h3 className="m-0 text-[15px] font-semibold">Also works it</h3>
                {rows(also)}
              </section>
            )}
            {searching && best.length === 0 && all.length > 0 && <p className="m-0 text-soft">No exercise matches "{query.trim()}".</p>}
            {all.length === 0 && (searching || group) && <p className="m-0 text-soft">Loading…</p>}
            <Button onClick={() => setCreating(true)} className="shrink-0">Not in the list? Add your own</Button>
          </>
        )}
      </div>
    </Sheet>
  )
}

const field = 'mt-1 block min-h-13 w-full rounded-2xl border-0 bg-surface px-4 text-[17px] text-ink'

function CustomExerciseForm({ initialName, initialMuscle, onCreated }: { initialName: string; initialMuscle: string; onCreated: (e: Exercise) => void }) {
  const [name, setName] = useState(initialName)
  const [primaryMuscle, setMuscle] = useState(initialMuscle)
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
    <form onSubmit={submit} className="flex flex-col gap-3 text-[15px] text-soft">
      <label>Name<input className={field} value={name} onChange={(e) => setName(e.target.value)} required maxLength={80} /></label>
      <label>Main muscle
        <select className={field} value={primaryMuscle} onChange={(e) => setMuscle(e.target.value)}>
          {Object.entries(muscleLabel).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
        </select>
      </label>
      <label>Movement
        <select className={field} value={pattern} onChange={(e) => setPattern(e.target.value)}>
          {patterns.map((p) => <option key={p} value={p}>{humanize(p)}</option>)}
        </select>
      </label>
      <label>Equipment
        <select className={field} value={equip} onChange={(e) => setEquip(e.target.value)}>
          {equipment.map((p) => <option key={p} value={p}>{humanize(p)}</option>)}
        </select>
      </label>
      <Button look="primary" type="submit">Add exercise</Button>
      {error && <p role="alert" className="error m-0">{error}</p>}
    </form>
  )
}
