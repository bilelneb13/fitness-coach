import { describe, expect, it } from 'vitest'
import { humanize, nextSetDefaults, parseNumber, targetText } from './format'
import type { Target } from './training'

const target = (weightKg: number | null, reps: number[]): Target => ({ weightKg, reps, reason: 'ADD_REPS', advice: '' })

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
  it('repeats the last set after the planned ones', () => {
    expect(nextSetDefaults(target(40, [12]), 3, { weightKg: 40, reps: 9 })).toEqual({ weight: '40', reps: '9' })
  })
})

describe('helpers', () => {
  it('humanizes enums', () => {
    expect(humanize('HORIZONTAL_PUSH')).toBe('Horizontal push')
  })
  it('parses decimal commas', () => {
    expect(parseNumber('62,5')).toBe(62.5)
    expect(parseNumber('')).toBeNull()
  })
})
