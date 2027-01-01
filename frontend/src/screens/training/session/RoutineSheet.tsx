import { useEffect, useState } from 'react'
import { ArrowDown, ArrowUp, Check, Plus, X } from 'lucide-react'
import { Button } from '../../../components/ui/Button'
import { Chip } from '../../../components/ui/Chip'
import { Sheet } from '../../../components/ui/Sheet'
import { clock } from '../../../lib/rest'
import { areaLabel, doseText, moved, partTitle } from '../../../lib/routine'
import { training, type Area, type DrillInfo, type Phase, type PlannedDrill, type RoutineBlock, type Session } from '../../../lib/training'

interface Props {
  session: Session
  phase: Phase
  onClose: () => void
  /** Runs a change and shows the session it returns. Null when it failed. */
  run: (fn: () => Promise<Session>) => Promise<Session | null>
}

const photo = (id: string, n: 0 | 1) => `/drills/${id}-${n}.webp`

/** The warm-up or the stretches: photos, how to do each one, a timer, and a way to change the list. */
export function RoutineSheet({ session, phase, onClose, run }: Props) {
  const block: RoutineBlock = phase === 'BEFORE' ? session.mobility : session.stretching
  const { drills, fullSeconds, minimumSeconds } = block.plan
  const [short, setShort] = useState(block.status === 'MINIMUM')
  const [open, setOpen] = useState<string | null>(null)
  const [choosingArea, setChoosingArea] = useState(false)
  const [editing, setEditing] = useState(false)
  const [error, setError] = useState(false)

  const shown = short ? drills.filter((d) => d.inMinimum) : drills
  const done = drills.filter((d) => d.done).map((d) => d.id)

  const attempt = async (fn: () => Promise<Session>) => {
    const s = await run(fn)
    setError(s == null)
    return s != null
  }
  const save = (ids: string[]) => attempt(() => training.setDrills(session.id, phase, ids))

  const tick = async (d: PlannedDrill, on: boolean) => {
    if (!await save(on ? [...done, d.id] : done.filter((id) => id !== d.id)) || !on) return
    // On to the next one, so the phone can stay on the floor.
    const next = shown.slice(shown.indexOf(d) + 1).find((x) => !x.done)
    setOpen((current) => (current === d.id ? next?.id ?? null : current))
  }

  const finish = async (fn: () => Promise<boolean>) => {
    if (await fn()) onClose()
  }

  if (editing) {
    return <RoutineEditor area={session.area} phase={phase} drills={drills} custom={block.plan.custom}
      onClose={() => setEditing(false)}
      onSaved={async () => { if (await attempt(() => training.session(session.id))) setEditing(false) }} />
  }

  return (
    <Sheet title={partTitle[phase]} onClose={onClose}
      description={phase === 'BEFORE' ? 'Keep moving through each one. Hold the long stretches for after the weights.' : 'Hold still without bouncing. It should pull, not hurt.'}>
      <button type="button" aria-expanded={choosingArea} onClick={() => setChoosingArea(!choosingArea)}
        className="flex min-h-12 items-center justify-between rounded-[14px] border-0 bg-raised px-3.5 py-0 text-left text-[15px]">
        <span className="font-semibold">{areaLabel[session.area]}</span>
        <span className="font-semibold text-accent-text">Change</span>
      </button>
      {choosingArea && (
        <div className="flex flex-wrap gap-2">
          {(Object.keys(areaLabel) as Area[]).map((a) => (
            <Chip key={a} on={a === session.area} aria-pressed={a === session.area}
              onClick={async () => { if (await attempt(() => training.setArea(session.id, a))) setChoosingArea(false) }}>{areaLabel[a]}</Chip>
          ))}
        </div>
      )}
      <div className="flex gap-2">
        <Chip on={!short} aria-pressed={!short} onClick={() => setShort(false)}>Full, {minutes(fullSeconds)}</Chip>
        <Chip on={short} aria-pressed={short} onClick={() => setShort(true)}>Short on time, {minutes(minimumSeconds)}</Chip>
      </div>

      <ul className="m-0 flex list-none flex-col gap-2 p-0">
        {shown.map((d) => (
          <DrillRow key={d.id} drill={d} open={open === d.id} onToggle={() => setOpen(open === d.id ? null : d.id)}
            onTick={(on) => tick(d, on)} />
        ))}
      </ul>
      {phase === 'BEFORE' && <p className="m-0 text-sm text-soft">Then start your first exercise with a light warm-up set.</p>}
      {error && <p role="alert" className="error m-0">That could not be saved. Try again.</p>}

      <Button look="primary" onClick={() => finish(() => save([...new Set([...done, ...shown.map((d) => d.id)])]))}>
        {shown.every((d) => d.done) ? 'Close' : 'Tick them all'}
      </Button>
      <div className="flex justify-between">
        <Button look="text" onClick={() => setEditing(true)}>Change this routine</Button>
        <Button look="text" onClick={() => finish(() => attempt(() =>
          training.setBlocks(session.id, phase === 'BEFORE' ? { mobility: 'SKIPPED' } : { stretching: 'SKIPPED' })))}>Skip today</Button>
      </div>
    </Sheet>
  )
}

const minutes = (seconds: number) => `${Math.max(1, Math.round(seconds / 60))} min`

interface RowProps {
  drill: PlannedDrill
  open: boolean
  onToggle: () => void
  onTick: (on: boolean) => void
}

function DrillRow({ drill: d, open, onToggle, onTick }: RowProps) {
  return (
    <li className="rounded-[18px] bg-surface">
      <div className="flex items-center gap-1 pr-2">
        <button type="button" aria-expanded={open} onClick={onToggle}
          className="flex min-w-0 flex-1 items-center gap-3 border-0 bg-transparent p-2 text-left text-ink">
          <img src={photo(d.id, 1)} alt="" loading="lazy" className="h-14 w-18 shrink-0 rounded-xl object-cover" />
          <span className="min-w-0">
            <span className="block font-semibold leading-tight">{d.name}</span>
            <span className="block text-sm text-soft">{doseText(d)}</span>
          </span>
        </button>
        <button type="button" aria-pressed={d.done} aria-label={`${d.name} done`} onClick={() => onTick(!d.done)}
          className="grid size-11 shrink-0 place-items-center border-0 bg-transparent p-0">
          <span className={`grid size-8 place-items-center rounded-full border-2 ${d.done ? 'border-accent bg-accent text-accent-ink' : 'border-soft/60 text-transparent'}`}>
            <Check size={18} strokeWidth={3} aria-hidden />
          </span>
        </button>
      </div>
      {open && (
        <div className="flex flex-col gap-3 px-3 pb-3">
          <div className="grid grid-cols-2 gap-1.5">
            <img src={photo(d.id, 0)} alt={`${d.name}, start`} className="aspect-4/3 w-full rounded-xl object-cover" />
            <img src={photo(d.id, 1)} alt={`${d.name}, end`} className="aspect-4/3 w-full rounded-xl object-cover" />
          </div>
          <ol className="m-0 flex flex-col gap-1.5 pl-5">
            {d.steps.map((s) => <li key={s}>{s}</li>)}
          </ol>
          <p className="m-0 text-soft"><strong className="font-semibold text-ink">Remember: </strong>{d.cue}.</p>
          <p className="m-0 text-soft"><strong className="font-semibold text-ink">You should feel it: </strong>{d.feel.charAt(0).toLowerCase() + d.feel.slice(1)}.</p>
          {d.reps == null && !d.done && <DrillTimer drill={d} onDone={() => onTick(true)} />}
        </div>
      )}
    </li>
  )
}

/** Counts a hold down, one side after the other, then ticks the drill. */
function DrillTimer({ drill, onDone }: { drill: PlannedDrill; onDone: () => void }) {
  const [side, setSide] = useState(0)
  const [endsAt, setEndsAt] = useState<number | null>(null)
  const [now, setNow] = useState(0)
  const sides = drill.perSide ? 2 : 1
  const left = endsAt == null ? drill.holdSeconds : Math.max(0, Math.ceil((endsAt - now) / 1000))

  useEffect(() => {
    if (endsAt == null) return
    const t = setInterval(() => setNow(Date.now()), 250)
    return () => clearInterval(t)
  }, [endsAt])

  useEffect(() => {
    if (endsAt == null || now < endsAt) return
    navigator.vibrate?.(200)
    setEndsAt(null)
    if (side + 1 < sides) setSide(side + 1)
    else onDone()
  }, [now, endsAt, side, sides, onDone])

  const start = () => {
    setNow(Date.now())
    setEndsAt(Date.now() + drill.holdSeconds * 1000)
  }
  const which = sides === 1 ? '' : side === 0 ? 'first side' : 'second side'
  return endsAt == null ? (
    <Button look="light" className="self-start" onClick={start}>Start {which ? `${which}, ` : ''}{clock(drill.holdSeconds)}</Button>
  ) : (
    <div className="flex items-center justify-between">
      <span role="timer" className="font-display text-[40px] font-semibold leading-none tabular-nums">{clock(left)}</span>
      <span className="text-soft">{which}</span>
      <Button look="text" onClick={() => setEndsAt(null)}>Stop</Button>
    </div>
  )
}

interface EditorProps {
  area: Area
  phase: Phase
  drills: PlannedDrill[]
  custom: boolean
  onClose: () => void
  onSaved: () => Promise<void>
}

/** Order, remove and add drills. The ones at the top make the short version. */
function RoutineEditor({ area, phase, drills, custom, onClose, onSaved }: EditorProps) {
  const [chosen, setChosen] = useState<Pick<DrillInfo, 'id' | 'name'>[]>(drills)
  const [all, setAll] = useState<DrillInfo[]>([])
  const [error, setError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)
  const shortCount = phase === 'BEFORE' ? 3 : 2

  useEffect(() => {
    training.drills().then(setAll).catch(() => setError('Could not load the other drills'))
  }, [])

  const save = async (fn: () => Promise<unknown>) => {
    setSaving(true)
    setError(null)
    try {
      await fn()
      await onSaved()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save the routine')
    } finally {
      setSaving(false)
    }
  }

  const others = all.filter((d) => d.phase === phase && !chosen.some((c) => c.id === d.id))
  const icon = 'grid size-11 place-items-center border-0 bg-transparent p-0 text-soft disabled:opacity-30'
  return (
    <Sheet title="Change this routine" onClose={onClose}
      description={`${areaLabel[area]}, ${phase === 'BEFORE' ? 'before' : 'after'} the workout. Used every time you train this. The first ${shortCount} are the short version.`}>
      <ul className="m-0 flex list-none flex-col gap-1.5 p-0">
        {chosen.map((d, i) => (
          <li key={d.id} className="flex items-center gap-2 rounded-2xl bg-surface p-1.5">
            <img src={photo(d.id, 1)} alt="" className="h-11 w-14 rounded-[10px] object-cover" />
            <span className="min-w-0 flex-1 font-medium leading-tight">{d.name}</span>
            <span className="flex shrink-0">
              <button type="button" className={icon} aria-label={`Move ${d.name} up`} disabled={i === 0} onClick={() => setChosen(moved(chosen, i, -1))}><ArrowUp size={18} aria-hidden /></button>
              <button type="button" className={icon} aria-label={`Move ${d.name} down`} disabled={i === chosen.length - 1} onClick={() => setChosen(moved(chosen, i, 1))}><ArrowDown size={18} aria-hidden /></button>
              <button type="button" className={icon} aria-label={`Remove ${d.name}`} disabled={chosen.length === 1} onClick={() => setChosen(chosen.filter((c) => c.id !== d.id))}><X size={18} aria-hidden /></button>
            </span>
          </li>
        ))}
      </ul>
      {others.length > 0 && chosen.length < 12 && (
        <>
          <h3 className="m-0 mt-2 text-base font-semibold">Add a drill</h3>
          <ul className="m-0 flex list-none flex-col gap-1.5 p-0">
            {others.map((d) => (
              <li key={d.id}>
                <button type="button" aria-label={`Add ${d.name}`} onClick={() => setChosen([...chosen, d])}
                  className="flex w-full items-center gap-2 rounded-2xl border border-rule bg-transparent p-1.5 text-left text-ink">
                  <img src={photo(d.id, 1)} alt="" loading="lazy" className="h-11 w-14 rounded-[10px] object-cover" />
                  <span className="min-w-0 flex-1">
                    <span className="block font-medium leading-tight">{d.name}</span>
                    <span className="block text-sm text-soft">{d.feel}</span>
                  </span>
                  <Plus size={20} aria-hidden className="mr-2 shrink-0 text-accent-text" />
                </button>
              </li>
            ))}
          </ul>
        </>
      )}
      {error && <p role="alert" className="error m-0">{error}</p>}
      <div className="sticky -bottom-4 -mx-4 flex flex-col gap-1 bg-ground px-4 pb-4 pt-2">
        <Button look="primary" disabled={saving} onClick={() => save(() => training.saveRoutine(area, phase, chosen.map((d) => d.id)))}>Save routine</Button>
        {custom && <Button look="text" disabled={saving} onClick={() => save(() => training.resetRoutine(area, phase))}>Back to the suggested routine</Button>}
      </div>
    </Sheet>
  )
}
