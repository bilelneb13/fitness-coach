// The rest clock: how long since the last set, kept on the phone so a reload does not lose it.

export const REST_MIN = 30
export const REST_MAX = 300
export const REST_STEP = 15
export const DEFAULT_REST = 120
/** Longer gaps are not rest (a break, or a forgotten session), and are not recorded. */
const LONGEST_REST = 3600

export interface RestClock {
  sessionId: string
  /** When the last set was logged (ms). */
  startedAt: number
  target: number
  /** The exercise the chosen rest time belongs to. Empty after a warm-up, whose rest is not kept. */
  exerciseKey: string
  /** The rest time last chosen for an exercise outside the program, which has nowhere else to keep it. */
  extraTarget: number | null
}

/** Seconds as m:ss. */
export function clock(seconds: number): string {
  const s = Math.max(0, Math.round(seconds))
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`
}

export const restChoices = Array.from(
  { length: (REST_MAX - REST_MIN) / REST_STEP + 1 }, (_, i) => REST_MIN + i * REST_STEP)

/** The closest time on the wheel. */
export function snapRest(seconds: number): number {
  return Math.min(REST_MAX, Math.max(REST_MIN, Math.round(seconds / REST_STEP) * REST_STEP))
}

/**
 * The rest taken before a set that is being logged now: the time since the last one, without the set itself, which
 * took about `workSeconds`. Sets logged quickly one after the other still count some rest, never zero.
 */
export function restTaken(rest: RestClock | null, now: number, workSeconds: number):
{ restSeconds: number | null; restEstimated: boolean } {
  if (!rest) return { restSeconds: null, restEstimated: false }
  const gap = Math.max(0, (now - rest.startedAt) / 1000)
  const seconds = Math.round(gap - Math.min(workSeconds, gap / 2))
  if (seconds > LONGEST_REST) return { restSeconds: null, restEstimated: false }
  return { restSeconds: seconds, restEstimated: true }
}

const KEY = 'coach.rest'

export function loadRest(sessionId: string): RestClock | null {
  try {
    const r = JSON.parse(localStorage.getItem(KEY) ?? 'null') as RestClock | null
    return r?.sessionId === sessionId ? r : null
  } catch {
    return null
  }
}

export function saveRest(rest: RestClock | null) {
  try {
    if (rest) localStorage.setItem(KEY, JSON.stringify(rest))
    else localStorage.removeItem(KEY)
  } catch {
    // Private browsing: the clock still works until the page is reloaded.
  }
}
