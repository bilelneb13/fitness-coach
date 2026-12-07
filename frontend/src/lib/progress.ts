// Types and calls for progress and the weekly check-in (Phase 4).
import { request } from './api'
import type { TimeSlot } from './training'

export type Direction = 'UP' | 'HOLDING' | 'DOWN' | 'UNKNOWN'
export type Verdict = 'ON_TRACK' | 'TOO_SLOW' | 'TOO_FAST' | 'NOT_ENOUGH_DATA'
export type ProposalKind = 'KCAL_CHANGE' | 'SWITCH_GOAL'
export type ProposalStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'EXPIRED'

export interface Band { aimPct: number; minPct: number; maxPct: number }
export interface WeightPoint { date: string; weightKg: number; trendKg: number }
export interface DatedValue { date: string; value: number }

export interface Lift {
  exerciseId: string
  name: string
  points: { date: string; e1rmKg: number }[]
  bestKg: number | null
  recentBestKg: number | null
  change4wPct: number | null
  direction: Direction
  referenceKg: number | null
  backToReference: boolean
}

export interface Measurement { points: DatedValue[]; latestCm: number | null; change4wCm: number | null }

export interface Progress {
  from: string
  to: string
  goal: string
  goalStartedOn: string
  weeksOnGoal: number
  weight: {
    points: WeightPoint[]
    latestTrendKg: number | null
    weeklyChangeKg: number | null
    weeklyChangePct: number | null
    weighInsLast14Days: number
    band: Band
  }
  waist: Measurement
  hips: Measurement
  lifts: Lift[]
  sleep: {
    nights: { date: string; hours: number | null; quality: number | null }[]
    avgHours7: number | null
    avgQuality7: number | null
    poorNights7: number
    nightsLogged7: number
    avgHoursPrevious7: number | null
  }
  slots: {
    slots: { slot: TimeSlot; sessions: number; scorePct: number }[]
    best: TimeSlot | null
    differencePct: number | null
    enoughData: boolean
  }
}

export interface CoachProposal {
  id: string
  kind: ProposalKind
  title: string
  rationale: string
  status: ProposalStatus
}

export interface CheckinWeek {
  weekStart: string
  weekEnd: string
  goal: string
  weeksOnGoal: number
  verdict: Verdict
  headline: string
  stats: {
    weight: { trendKg: number | null; weeklyChangeKg: number | null; weeklyChangePct: number | null; weighIns: number; band: Band }
    waistCm: number | null
    waistChange4wCm: number | null
    hipsChange4wCm: number | null
    lifts: { name: string; direction: Direction; change4wPct: number | null; recentBestKg: number | null; backToReference: boolean }[]
    sleep: { avgHours: number | null; avgQuality: number | null; poorNights: number; nightsLogged: number }
    adherence: {
      sessionsDone: number
      sessionsPlanned: number | null
      mobilityDone: number
      cardioDone: number
      cardioPlanned: number
      mealsOnPlan: number
      mealsPlanned: number
      creatineDays: number
      takesCreatine: boolean
      avgSteps: number | null
      stepTarget: number
    }
  }
  notes: string[]
  proposals: CoachProposal[]
  note: CoachNote | null
}

export interface CoachNote { message: string; byAi: boolean }
export interface CoachSummary { weekStart: string; pendingProposals: number; noteWritten: boolean }
export interface Decision { proposal: CoachProposal; message: string | null }

export const progress = {
  get: (days: number) => request<Progress>('GET', `/api/progress?days=${days}`),
  setReference: (exerciseId: string, e1rmKg: number | null) =>
    request<void>('PUT', `/api/progress/lift-references/${exerciseId}`, { e1rmKg }),
  checkin: () => request<CheckinWeek>('GET', '/api/coach/checkin'),
  summary: () => request<CoachSummary>('GET', '/api/coach/summary'),
  note: () => request<CoachNote>('POST', '/api/coach/checkin/note'),
  accept: (id: string) => request<Decision>('POST', `/api/coach/proposals/${id}/accept`),
  reject: (id: string) => request<Decision>('POST', `/api/coach/proposals/${id}/reject`),
}

/** +0.4, -0.25, 0: a signed number for changes. */
export function signed(n: number | null | undefined, digits = 2): string {
  if (n == null) return '–'
  const v = Number(n.toFixed(digits))
  return v > 0 ? `+${v}` : `${v}`
}

/** "Mon 30 Nov – Sun 6 Dec" */
export function weekRange(start: string, end: string): string {
  const f = (iso: string) =>
    new Date(`${iso}T12:00:00`).toLocaleDateString('en-GB', { weekday: 'short', day: 'numeric', month: 'short' })
  return `${f(start)} – ${f(end)}`
}

/** Linear scale from a domain to a pixel range, with a little padding so lines don't touch the edges. */
export function scale(values: number[], range: [number, number], padRatio = 0.1): (v: number) => number {
  let min = Math.min(...values)
  let max = Math.max(...values)
  if (!Number.isFinite(min) || !Number.isFinite(max)) return () => (range[0] + range[1]) / 2
  if (max === min) {
    min -= 1
    max += 1
  }
  const pad = (max - min) * padRatio
  min -= pad
  max += pad
  return (v: number) => range[0] + ((v - min) / (max - min)) * (range[1] - range[0])
}

/** Up to n evenly spaced "nice" tick values covering the data. */
export function ticks(values: number[], n = 4): number[] {
  if (values.length === 0) return []
  const min = Math.min(...values)
  const max = Math.max(...values)
  if (max === min) return [min]
  const raw = (max - min) / n
  const mag = 10 ** Math.floor(Math.log10(raw))
  const step = [1, 2, 2.5, 5, 10].map((m) => m * mag).find((s) => s >= raw) ?? raw
  const out: number[] = []
  for (let t = Math.ceil(min / step) * step; t <= max + 1e-9; t += step) out.push(Number(t.toFixed(6)))
  return out
}
