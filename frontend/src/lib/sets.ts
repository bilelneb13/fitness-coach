// A set being entered: what it starts from, how it reads, and what is sent to the server.
import { effortLabel, kg, nextSetDefaults, nudge, parseNumber } from './format'
import type { Loading, SessionExercise, SetDetails, SetType, SetView, Sides } from './training'

export const typeLabel: Record<SetType, string> = { NORMAL: 'Normal set', WARM_UP: 'Warm-up', DROP: 'Drop set' }
export const sidesLabel: Record<Sides, string> = {
  BOTH: 'Both sides', ONE_SIDE: 'One side at a time', ALTERNATING: 'Alternating',
}
export const loadingLabel: Record<Loading, string> = {
  PLATE_LOADED: 'Plate-loaded', CABLE_STACK: 'Cable stack', WEIGHT_STACK: 'Weight stack',
}

/** One weight and its reps, as typed. The weight includes the add-ons that are switched on. */
export interface Stage {
  weight: string
  addons: number[]
  reps: string
}

export interface Draft {
  type: SetType
  /** The set itself, then its drops. */
  stages: Stage[]
  rir: number | null
  sides: Sides
  /** Reps of the other side when the two differ. */
  otherReps: string | null
  pause: number | null
  /** Seconds, for a timed hold. */
  hold: string | null
}

const sum = (list: number[]) => list.reduce((a, b) => a + b, 0)
const round = (n: number) => Math.round(n * 100) / 100

export const working = (sets: SetView[]) => sets.filter((s) => s.type !== 'WARM_UP')
export const setsDone = (ex: SessionExercise) => working(ex.logged).length

/** Which of the machine's add-on weights make up this amount; none when nothing fits. */
export function addonsFor(amount: number, options: number[]): number[] {
  for (let mask = 1; mask < 1 << options.length; mask++) {
    const picked = options.filter((_, i) => mask & (1 << i))
    if (round(sum(picked)) === round(amount)) return picked
  }
  return []
}

export function toggleAddon(stage: Stage, addon: number): Stage {
  const on = stage.addons.includes(addon)
  return {
    ...stage,
    weight: nudge(stage.weight, on ? -addon : addon, 0),
    addons: on ? stage.addons.filter((a) => a !== addon) : [...stage.addons, addon].sort((a, b) => a - b),
  }
}

/** Typing a weight keeps the add-ons, unless the number is too small to contain them. */
export function typeWeight(stage: Stage, weight: string): Stage {
  const n = parseNumber(weight)
  return { ...stage, weight, addons: n != null && n >= sum(stage.addons) ? stage.addons : [] }
}

/** "65 + 1.75" when add-ons are on. */
export function weightParts(stage: Stage): string | null {
  const n = parseNumber(stage.weight)
  if (!stage.addons.length || n == null) return null
  return [round(n - sum(stage.addons)), ...stage.addons].map(kg).join(' + ')
}

/** About a quarter lighter, on a weight the machine has. */
export function nextDrop(from: Stage, step: number): Stage {
  const n = parseNumber(from.weight) ?? 0
  return { weight: kg(Math.max(0, Math.round((n * 0.75) / step) * step)), addons: [], reps: from.reps }
}

/** What to prefill: the set being corrected, or the next one in the style of the last. */
export function draftFor(ex: SessionExercise, editing: SetView | null): Draft {
  const options = ex.machine?.addonsKg ?? []
  if (editing) {
    return {
      type: editing.type,
      stages: [editing, ...editing.drops].map((s) => ({
        weight: kg(s.weightKg), addons: addonsFor(s.addonKg, options), reps: String(s.reps),
      })),
      rir: editing.rir,
      sides: editing.sides,
      otherReps: editing.otherSideReps == null ? null : String(editing.otherSideReps),
      pause: editing.pauseSeconds,
      hold: editing.holdSeconds == null ? null : String(editing.holdSeconds),
    }
  }
  const done = working(ex.logged)
  const last = done[done.length - 1]
  const next = nextSetDefaults(ex.target, done.length, last)
  const like = last ?? ex.lastTime?.sets[0]
  // The add-ons used the last time this weight was lifted.
  const same = [last, ...(ex.lastTime?.sets ?? [])].find((s) => s != null && kg(s.weightKg) === next.weight)
  return {
    type: 'NORMAL',
    stages: [{ weight: next.weight, addons: same ? addonsFor(same.addonKg, options) : [], reps: ex.timed ? '1' : next.reps }],
    rir: null,
    sides: like?.sides ?? 'BOTH',
    otherReps: null,
    pause: like?.pauseSeconds ?? null,
    hold: ex.timed ? (ex.target.reps[done.length] ?? last?.holdSeconds ?? ex.repMin).toString()
      : like?.holdSeconds?.toString() ?? null,
  }
}

/** The set to send, or a message about what is missing. */
export function toDetails(d: Draft): SetDetails | string {
  const stages = (d.type === 'DROP' ? d.stages : d.stages.slice(0, 1)).map((s) => ({
    weightKg: s.weight.trim() === '' ? 0 : parseNumber(s.weight),
    addonKg: round(sum(s.addons)),
    reps: d.hold == null ? parseNumber(s.reps) : 1,
  }))
  const hold = d.hold == null ? null : parseNumber(d.hold)
  if (stages.some((s) => s.weightKg == null)) return 'Check the weight'
  if (d.hold != null && !hold) return 'Enter the seconds you held'
  if (stages.some((s) => s.reps == null)) return 'Enter the reps you did'
  if (d.type === 'DROP' && stages.length < 2) return 'Add at least one drop'
  const other = d.sides === 'BOTH' || d.hold != null || d.otherReps == null ? null : parseNumber(d.otherReps)
  const [first, ...drops] = stages.map((s) => ({ weightKg: s.weightKg!, addonKg: s.addonKg, reps: Math.round(s.reps!) }))
  return {
    ...first, rir: d.rir, type: d.type, sides: d.sides, otherSideReps: other == null ? null : Math.round(other),
    pauseSeconds: d.hold == null ? d.pause : null, holdSeconds: hold == null ? null : Math.round(hold), drops,
  }
}

/** Roughly how long the set took, to leave it out of the rest before it. */
export function workSeconds(s: SetDetails): number {
  const sides = s.sides === 'BOTH' ? 1 : 2
  if (s.holdSeconds != null) return s.holdSeconds * sides
  return (s.reps + sum(s.drops.map((d) => d.reps))) * (4 + (s.pauseSeconds ?? 0)) * sides
}

/** "65 kg × 8", "65 kg × 8 → 50 kg × 8" for drops, "20 kg, 45 s" for holds, "10 reps" with no weight. */
export function setText(s: SetDetails): string {
  const reps = s.otherSideReps == null ? String(s.reps) : `${s.reps} / ${s.otherSideReps}`
  if (s.holdSeconds != null) return `${s.weightKg ? `${kg(s.weightKg)} kg, ` : ''}${s.holdSeconds} s`
  if (s.weightKg === 0 && !s.drops.length) return `${reps} reps`
  return [`${kg(s.weightKg)} kg × ${reps}`, ...s.drops.map((d) => `${kg(d.weightKg)} kg × ${d.reps}`)].join(' → ')
}

/** The working sets of a session in one line, with a repeated weight written once: "65 kg × 8, 8, 7". */
export function setsLine(sets: SetDetails[]): string {
  const working = sets.filter((s) => s.type !== 'WARM_UP')
  return working.map((s, i) => {
    const before = working[i - 1]
    const plain = (x: SetDetails) => x.holdSeconds == null && !x.drops.length && x.weightKg !== 0
    const same = before && plain(s) && plain(before) && before.weightKg === s.weightKg
    return same ? setText(s).split(' × ')[1] : setText(s)
  }).join(', ')
}

/** The details worth a second line: what differs from a plain set. */
export function setNotes(s: SetDetails): string {
  return [
    s.type === 'DROP' ? 'drop set' : null,
    s.sides === 'ONE_SIDE' ? 'one side at a time' : s.sides === 'ALTERNATING' ? 'alternating' : null,
    s.pauseSeconds ? `${s.pauseSeconds} s pause` : null,
  ].filter(Boolean).join(', ')
}

/** The chosen options that differ from a plain set, for the button that opens them. Empty when there are none. */
export function optionsText(d: Draft): string {
  const text = [
    d.type === 'NORMAL' ? null : typeLabel[d.type],
    d.rir == null ? null : effortLabel(d.rir),
    d.sides === 'BOTH' ? null : sidesLabel[d.sides],
    d.hold != null ? 'Timed hold' : d.pause ? `${d.pause} s pause` : null,
  ].filter(Boolean).join(', ').toLowerCase()
  return text.charAt(0).toUpperCase() + text.slice(1)
}

/** What this set was last time, or the closest thing to it. Null the first time. */
export function guideText(ex: SessionExercise): string | null {
  const nth = (sets: SetView[]) => sets[Math.min(setsDone(ex), sets.length - 1)]
  const short = (s: SetView) => setText(s).replaceAll(' kg', '')
  if (ex.lastTime?.sets.length) return `Last time ${short(nth(ex.lastTime.sets))}`
  if (ex.elsewhere?.sets.length) return `${ex.elsewhere.machineName ? `On the ${ex.elsewhere.machineName}` : 'Without a machine'} ${short(nth(ex.elsewhere.sets))}`
  return null
}

const PLATES = [25, 20, 15, 10, 5, 2.5, 1.25]
export const BAR_KG = 20

/** What to put on each side of a 20 kg bar: "20 kg bar + 22.5 kg each side (20, 2.5)". */
export function platesText(total: number | null): string | null {
  if (total == null || total < BAR_KG) return null
  if (total === BAR_KG) return 'Empty 20 kg bar'
  const side = round((total - BAR_KG) / 2)
  const plates: number[] = []
  let left = side
  for (const p of PLATES) {
    while (left >= p - 0.001) {
      plates.push(p)
      left = round(left - p)
    }
  }
  return `20 kg bar + ${kg(side)} kg each side${left === 0 ? ` (${plates.join(', ')})` : ''}`
}
