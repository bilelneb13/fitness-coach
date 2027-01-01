import { describe, expect, it } from 'vitest'
import { changeText, comparedWith, conditionsText, metricValue, nextSteps } from './compare'
import type { Comparison, SessionExercise } from './training'

const comparison: Comparison = {
  date: '2026-12-29', dayPart: 'AFTERNOON', lastMeal: 'TWO_HOURS', sameConditions: false, verdict: 'BETTER', headline: '', detail: '',
  metrics: [{ kind: 'STRENGTH', before: 40, now: 40, change: 'SAME' }, { kind: 'TOTAL_REPS', before: 27, now: 28, change: 'BETTER' }],
}

describe('comparison texts', () => {
  it('says the conditions', () => {
    expect(conditionsText({ dayPart: 'MORNING', lastMeal: 'FASTED' })).toBe('morning, fasted')
    expect(conditionsText({ dayPart: 'EVENING', lastMeal: null })).toBe('evening')
    expect(comparedWith(comparison, 'Tue 29 Dec')).toBe('Compared with Tue 29 Dec, afternoon, about 2 h after eating. The conditions were different, so take it lightly.')
  })

  it('writes values and changes', () => {
    expect(metricValue('TOTAL_WEIGHT', 1680)).toBe('1,680 kg')
    expect(metricValue('TIME', 345)).toBe('5:45')
    expect(changeText({ kind: 'TOTAL_REPS', before: 27, now: 28, change: 'BETTER' })).toBe('+1')
    expect(changeText({ kind: 'STRENGTH', before: 42, now: 41, change: 'SAME' })).toBe('Same')
    expect(changeText({ kind: 'AVERAGE_REST', before: 170, now: 105, change: null })).toBe('1:05 shorter')
    expect(changeText({ kind: 'TOTAL_WEIGHT', before: 870, now: 800, change: 'LOWER' })).toBe('−70 kg')
  })

  it('suggests steps that hold the strength estimate', () => {
    const ex = { comparison, weightStepKg: 2, logged: [{ type: 'NORMAL', weightKg: 30, reps: 10, otherSideReps: null }] } as unknown as SessionExercise
    // 30 × 10 and 32 × 8 both come to about 40 kg for one rep.
    expect(nextSteps(ex).map((s) => s.value)).toEqual(['29 reps', '32 kg × 8', 'with more reps left'])
  })
})
