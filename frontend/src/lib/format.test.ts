import { describe, expect, it } from 'vitest'
import { effortLabel, muscleAndEquipment, humanize, nextSetDefaults, nudge, parseNumber, targetText } from './format'
import type { Target } from './training'

const target = (weightKg: number | null, reps: number[]): Target => ({ weightKg, weights: weightKg == null ? [] : reps.map(() => weightKg), reps, reason: 'ADD_REPS', advice: '' })

describe('targetText', () => {
  it('collapses equal reps', () => {
    expect(targetText(target(42.5, [8, 8, 8]))).toBe('42.5 kg × 3 × 8')
  })
  it('lists different reps set by set', () => {
    expect(targetText(target(40, [12, 11, 10]))).toBe('40 kg × 12, 11, 10')
  })
  it('has no weight the first time', () => {
    expect(targetText(target(null, [8, 8]))).toBe('2 × 8 reps')
  })
})

describe('nextSetDefaults', () => {
  it('uses the target for the next set number', () => {
    expect(nextSetDefaults(target(40, [12, 11, 10]), 1)).toEqual({ weight: '40', reps: '11' })
  })
  it('keeps the weight actually used in the last set', () => {
    expect(nextSetDefaults(target(40, [12, 11, 10]), 1, { weightKg: 37.5, reps: 12 })).toEqual({ weight: '37.5', reps: '11' })
  })
  it('follows a plan with a weight per set, from the weight really used', () => {
    const t = { ...target(60, [8, 8, 10]), weights: [42.5, 52.5, 60] }
    expect(targetText(t)).toBe('42.5 × 8, 52.5 × 8, 60 × 10')
    expect(nextSetDefaults(t, 0)).toEqual({ weight: '42.5', reps: '8' })
    expect(nextSetDefaults(t, 1, { weightKg: 42.5, reps: 8 }).weight).toBe('52.5')
    expect(nextSetDefaults(t, 1, { weightKg: 45, reps: 8 }).weight).toBe('55')
  })
  it('repeats the last set after the planned ones', () => {
    expect(nextSetDefaults(target(40, [12]), 3, { weightKg: 40, reps: 9 })).toEqual({ weight: '40', reps: '9' })
  })
})

describe('helpers', () => {
  it('steps typed weights by small amounts', () => {
    expect(nudge('66.75', 0.5, 0)).toBe('67.25')
    expect(nudge('', 2.5, 0)).toBe('2.5')
    expect(nudge('1', -2.5, 0)).toBe('0')
  })
  it('names the muscle and the equipment', () => {
    expect(muscleAndEquipment({ primaryMuscle: 'TRICEPS', equipment: 'EZ_BAR' })).toBe('Triceps, EZ bar')
    expect(muscleAndEquipment({ primaryMuscle: 'CHEST', equipment: 'CABLE' })).toBe('Chest, cable')
  })

  it('says how hard a set was', () => {
    expect([0, 2, 4].map(effortLabel)).toEqual(['To failure', '2 reps left', '3+ reps left'])
  })
  it('humanizes enums', () => {
    expect(humanize('HORIZONTAL_PUSH')).toBe('Horizontal push')
  })
  it('parses decimal commas', () => {
    expect(parseNumber('62,5')).toBe(62.5)
    expect(parseNumber('')).toBeNull()
  })
})
