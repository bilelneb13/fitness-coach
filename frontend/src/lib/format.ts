import type { Target, TimeSlot } from './training'

export const slotLabel: Record<TimeSlot, string> = {
  FASTED_MORNING: 'Morning, fasted',
  AFTER_BREAKFAST: 'After breakfast',
  EVENING: 'Evening',
}

export const muscleLabel: Record<string, string> = {
  CHEST: 'Chest', LATS: 'Lats', UPPER_BACK: 'Upper back', FRONT_DELTS: 'Front delts', SIDE_DELTS: 'Side delts',
  REAR_DELTS: 'Rear delts', BICEPS: 'Biceps', TRICEPS: 'Triceps', FOREARMS: 'Forearms', QUADS: 'Quads',
  HAMSTRINGS: 'Hamstrings', GLUTES: 'Glutes', ADDUCTORS: 'Adductors', CALVES: 'Calves', ABS: 'Abs',
  LOWER_BACK: 'Lower back',
}

export const patterns = [
  'HORIZONTAL_PUSH', 'VERTICAL_PUSH', 'CHEST_FLY', 'LATERAL_RAISE', 'ELBOW_EXTENSION', 'HORIZONTAL_PULL',
  'VERTICAL_PULL', 'REAR_DELT_FLY', 'ELBOW_FLEXION', 'SHRUG', 'WRIST', 'SQUAT', 'HINGE', 'LUNGE', 'HIP_THRUST', 'KNEE_EXTENSION',
  'KNEE_FLEXION', 'HIP_ADDUCTION', 'CALF_RAISE', 'CORE', 'CARRY',
]

export const equipment = ['BARBELL', 'EZ_BAR', 'DUMBBELL', 'MACHINE', 'CABLE', 'SMITH', 'KETTLEBELL', 'BODYWEIGHT', 'BAND']

/** HORIZONTAL_PUSH -> Horizontal push */
export function humanize(enumValue: string): string {
  if (enumValue === 'EZ_BAR') return 'EZ bar'
  const s = enumValue.toLowerCase().replace(/_/g, ' ')
  return s.charAt(0).toUpperCase() + s.slice(1)
}

/** "Triceps, EZ bar" */
export function muscleAndEquipment(e: { primaryMuscle: string; equipment: string }): string {
  return `${muscleLabel[e.primaryMuscle]}, ${humanize(e.equipment).replace(/^[A-Z](?![A-Z])/, (c) => c.toLowerCase())}`
}

export function kg(n: number | null | undefined): string {
  if (n == null) return ''
  return `${Number(n.toFixed(2))}`
}

/** "40 kg × 12, 11, 10" or "8, 8, 8 reps" when there is no weight yet. Timed exercises count seconds. */
export function targetText(t: Target, timed = false): string {
  if (t.weights.some((w) => w !== t.weights[0])) {
    return t.weights.map((w, i) => `${kg(w)} × ${t.reps[i]}`).join(', ') + (timed ? ' s' : '')
  }
  const reps = t.reps.every((r) => r === t.reps[0]) ? `${t.reps.length} × ${t.reps[0]}` : t.reps.join(', ')
  if (timed) return `${t.weightKg ? `${kg(t.weightKg)} kg, ` : ''}${reps} s`
  return t.weightKg == null ? `${reps} reps` : `${kg(t.weightKg)} kg × ${reps}`
}

/** What to prefill for the next set: the target for that set number, else the last logged set. */
export function nextSetDefaults(t: Target, loggedCount: number, lastLogged?: { weightKg: number; reps: number }) {
  const reps = t.reps[loggedCount] ?? lastLogged?.reps ?? t.reps[t.reps.length - 1]
  // Follows the steps between the planned sets, from the weight really used in the last one.
  const planned = t.weights[loggedCount]
  const before = t.weights[loggedCount - 1]
  const step = planned != null && before != null ? planned - before : 0
  const weight = lastLogged ? lastLogged.weightKg + step : planned ?? t.weightKg
  return { weight: weight == null ? '' : kg(weight), reps: String(reps) }
}

export function parseNumber(s: string): number | null {
  const n = parseFloat(s.replace(',', '.'))
  return Number.isFinite(n) ? n : null
}

/** Reps in reserve in plain words. */
export function effortLabel(rir: number): string {
  return rir === 0 ? 'To failure' : rir >= 3 ? '3+ reps left' : `${rir} rep${rir === 1 ? '' : 's'} left`
}

/** Adds a step to a typed number, without floating point noise ("66.75" + 0.5 is "67.25"). */
export function nudge(value: string, by: number, min: number): string {
  return kg(Math.max(min, (parseNumber(value) ?? 0) + by))
}
