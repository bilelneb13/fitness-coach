// How an exercise did next to an earlier session: how the server's numbers read, and what to try next.
import { kg } from './format'
import { clock } from './rest'
import type { Comparison, DayPart, LastMeal, Metric, MetricKind, SessionExercise } from './training'

export const mealLabel: Record<LastMeal, string> = {
  FASTED: 'Fasted', ONE_HOUR: 'About 1 h ago', TWO_HOURS: 'About 2 h ago', THREE_HOURS: '3 h ago or more',
}
const afterMeal: Record<LastMeal, string> = {
  FASTED: 'fasted', ONE_HOUR: 'about 1 h after eating', TWO_HOURS: 'about 2 h after eating', THREE_HOURS: '3 h or more after eating',
}

/** "afternoon, about 2 h after eating" */
export function conditionsText(c: { dayPart: DayPart; lastMeal: LastMeal | null }): string {
  return [c.dayPart.toLowerCase(), c.lastMeal && afterMeal[c.lastMeal]].filter(Boolean).join(', ')
}

export const metricLabel: Record<MetricKind, string> = {
  STRENGTH: 'Strength', TOP_WEIGHT: 'Heaviest set', TOTAL_REPS: 'Total reps', TOTAL_HOLD: 'Total hold time',
  TOTAL_WEIGHT: 'Total weight', AVERAGE_REST: 'Average rest', TIME: 'Time, rest included',
}

/** A number of a metric with its unit: "42 kg", "1,680 kg", "28", "2:50". */
export function metricValue(kind: MetricKind, v: number): string {
  if (kind === 'AVERAGE_REST' || kind === 'TIME') return clock(v)
  if (kind === 'TOTAL_HOLD') return `${v} s`
  if (kind === 'TOTAL_REPS') return String(v)
  return `${v >= 1000 ? Math.round(v).toLocaleString('en-GB') : kg(v)} kg`
}

/** What changed, in words: "+1", "Same", "1:05 shorter". */
export function changeText(m: Metric): string {
  if (m.change === 'SAME' || m.before === m.now) return 'Same'
  const size = Math.abs(m.now - m.before)
  if (m.kind === 'AVERAGE_REST') return `${clock(size)} ${m.now < m.before ? 'shorter' : 'longer'}`
  if (m.kind === 'TIME') return `${clock(size)} ${m.now < m.before ? 'faster' : 'longer'}`
  return `${m.now > m.before ? '+' : '−'}${metricValue(m.kind, size)}`
}

export function comparedWith(c: Comparison, day: string): string {
  const when = `${day}, ${conditionsText(c)}`
  return c.sameConditions ? `Compared with ${when}.` : `Compared with ${when}. The conditions were different, so take it lightly.`
}

/** Small steps that would count as progress next time, based on today's sets. */
export function nextSteps(ex: SessionExercise): { label: string; value: string }[] {
  const working = ex.logged.filter((s) => s.type !== 'WARM_UP')
  const reps = ex.comparison?.metrics.find((m) => m.kind === 'TOTAL_REPS')
  const hold = ex.comparison?.metrics.find((m) => m.kind === 'TOTAL_HOLD')
  const steps: { label: string; value: string }[] = []
  if (reps) steps.push({ label: 'One more rep in total', value: `${reps.now + 1} reps` })
  if (hold) steps.push({ label: '5 more seconds in total', value: `${hold.now + 5} s` })
  // Heavier for as many reps as keep the strength estimate: weight × (1 + reps / 30).
  const first = working[0]
  const strength = ex.comparison?.metrics.some((m) => m.kind === 'STRENGTH')
  if (strength && first && ex.weightStepKg > 0) {
    const weight = first.weightKg + ex.weightStepKg
    const done = Math.min(first.reps, first.otherSideReps ?? first.reps)
    const needed = Math.ceil(((first.weightKg * (1 + done / 30)) / weight - 1) * 30)
    if (needed >= 3) steps.push({ label: 'A heavier first set', value: `${kg(weight)} kg × ${needed}` })
  }
  if (reps) steps.push({ label: 'The same sets', value: 'with more reps left' })
  return steps
}
