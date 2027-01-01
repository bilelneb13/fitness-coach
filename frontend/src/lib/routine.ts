// Words and small helpers for the warm-up and stretching routines.
import type { Area, Phase, PlannedDrill } from './training'

export const areaLabel: Record<Area, string> = {
  UPPER: 'Upper body', LOWER: 'Lower body', FULL_BODY: 'Full body', CHEST: 'Chest', BACK: 'Back',
  SHOULDERS: 'Shoulders', ARMS: 'Arms',
}

export const partTitle: Record<Phase, string> = { BEFORE: 'Warm-up and mobility', AFTER: 'Stretching' }

/** "10 reps each side" or "30 s each side". */
export function doseText(d: Pick<PlannedDrill, 'reps' | 'holdSeconds' | 'perSide'>): string {
  return `${d.reps == null ? `${d.holdSeconds} s` : `${d.reps} reps`}${d.perSide ? ' each side' : ''}`
}

/** The list with one item moved up (-1) or down (1). */
export function moved<T>(list: T[], index: number, by: -1 | 1): T[] {
  const to = index + by
  if (to < 0 || to >= list.length) return list
  const copy = [...list]
  ;[copy[index], copy[to]] = [copy[to], copy[index]]
  return copy
}
