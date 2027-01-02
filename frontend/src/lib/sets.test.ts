import { describe, expect, it } from 'vitest'
import {
  addonsFor, draftFor, guideText, nextDrop, optionsText, platesText, setNotes, setsLine, setText, toDetails, toggleAddon, typeWeight, weightParts, workSeconds,
} from './sets'
import type { SessionExercise, SetView } from './training'

const set = (over: Partial<SetView> = {}): SetView => ({
  id: 's', setNumber: 1, weightKg: 65, addonKg: 0, reps: 8, rir: null, type: 'NORMAL', sides: 'BOTH', otherSideReps: null,
  pauseSeconds: null, holdSeconds: null, drops: [], machineId: null, restSeconds: null, restEstimated: false, ...over,
})
const exercise = (over: Partial<SessionExercise> = {}): SessionExercise => ({
  slotId: 'x', exercise: { id: 'lat-pulldown' } as SessionExercise['exercise'], plannedExercise: null, swapped: false,
  sets: 3, repMin: 8, repMax: 12, restSeconds: 120, weightStepKg: 5,
  target: { weightKg: 65, weights: [65, 65, 65], reps: [9, 8, 8], reason: 'ADD_REPS', advice: '' }, lastTime: null, slotLastTime: null, logged: [],
  timed: false, elsewhere: null, comparison: null, next: null, bestSetId: null,
  machine: { id: 'm', exerciseId: 'lat-pulldown', brand: 'Panatta', loading: 'CABLE_STACK', stepKg: 5, addonsKg: [1.75, 3.5], seatNote: null },
  ...over,
})
const stage = { weight: '65', addons: [], reps: '8' }

describe('a session in one line', () => {
  it('writes a repeated weight once and leaves warm-ups out', () => {
    expect(setsLine([set({ type: 'WARM_UP', weightKg: 30 }), set(), set({ reps: 7 }), set({ weightKg: 60, reps: 9 })])).toBe('65 kg × 8, 7, 60 kg × 9')
    expect(setsLine([set({ weightKg: 0 }), set({ weightKg: 0, holdSeconds: 40 })])).toBe('8 reps, 40 s')
  })
})

describe('add-on weights', () => {
  it('does the sum both ways', () => {
    const on = toggleAddon(toggleAddon(stage, 3.5), 1.75)
    expect(on.weight).toBe('70.25')
    expect(weightParts(on)).toBe('65 + 1.75 + 3.5')
    expect(toggleAddon(on, 3.5)).toEqual({ ...stage, weight: '66.75', addons: [1.75] })
  })
  it('finds which ones were on', () => {
    expect(addonsFor(5.25, [1.75, 3.5])).toEqual([1.75, 3.5])
    expect(addonsFor(2, [1.75, 3.5])).toEqual([])
    expect(addonsFor(0, [1.75])).toEqual([])
  })
  it('lets go of them when the typed weight is smaller', () => {
    const on = toggleAddon(stage, 3.5)
    expect(typeWeight(on, '70').addons).toEqual([3.5])
    expect(typeWeight(on, '2').addons).toEqual([])
  })
})

describe('draftFor', () => {
  it('does not count warm-ups, and keeps the style of the last set', () => {
    const d = draftFor(exercise({ logged: [set({ type: 'WARM_UP', weightKg: 40 })] }), null)
    expect(d.stages[0]).toEqual({ weight: '65', addons: [], reps: '9' })
    const next = draftFor(exercise({ logged: [set({ weightKg: 66.75, addonKg: 1.75, sides: 'ONE_SIDE', pauseSeconds: 2 })] }), null)
    expect(next).toMatchObject({ type: 'NORMAL', sides: 'ONE_SIDE', pause: 2, stages: [{ weight: '66.75', addons: [1.75], reps: '8' }] })
  })
  it('counts seconds for timed exercises', () => {
    const d = draftFor(exercise({ timed: true, target: { weightKg: 0, weights: [0, 0], reps: [40, 35], reason: 'ADD_REPS', advice: '' } }), null)
    expect(d.hold).toBe('40')
  })
  it('opens a drop set for correction with its drops', () => {
    const s = set({ type: 'DROP', drops: [{ weightKg: 50, addonKg: 0, reps: 6 }] })
    const d = draftFor(exercise(), s)
    expect(d.stages.map((x) => x.weight)).toEqual(['65', '50'])
    expect(toDetails(d)).toMatchObject({ type: 'DROP', weightKg: 65, drops: [{ weightKg: 50, reps: 6 }] })
  })
})

describe('toDetails', () => {
  const draft = draftFor(exercise(), null)
  it('says what is missing', () => {
    expect(toDetails({ ...draft, stages: [{ ...stage, reps: '' }] })).toBe('Enter the reps you did')
    expect(toDetails({ ...draft, hold: '' })).toBe('Enter the seconds you held')
    expect(toDetails({ ...draft, type: 'DROP' })).toBe('Add at least one drop')
  })
  it('drops what does not apply', () => {
    expect(toDetails({ ...draft, otherReps: '7' })).toMatchObject({ otherSideReps: null })
    expect(toDetails({ ...draft, hold: '30', pause: 2 })).toMatchObject({ reps: 1, holdSeconds: 30, pauseSeconds: null })
  })
})

describe('reading a set', () => {
  it('covers every kind', () => {
    expect(setText(set())).toBe('65 kg × 8')
    expect(setText(set({ drops: [{ weightKg: 50, addonKg: 0, reps: 6 }] }))).toBe('65 kg × 8 → 50 kg × 6')
    expect(setText(set({ weightKg: 0 }))).toBe('8 reps')
    expect(setText(set({ weightKg: 0, reps: 1, holdSeconds: 45 }))).toBe('45 s')
    expect(setText(set({ sides: 'ONE_SIDE', otherSideReps: 7 }))).toBe('65 kg × 8 / 7')
    expect(setNotes(set({ sides: 'ALTERNATING', pauseSeconds: 2 }))).toBe('alternating, 2 s pause')
  })
  it('estimates how long it took', () => {
    expect(workSeconds(set())).toBe(32)
    expect(workSeconds(set({ sides: 'ONE_SIDE', pauseSeconds: 1 }))).toBe(80)
    expect(workSeconds(set({ holdSeconds: 30 }))).toBe(30)
  })
})

describe('short texts on the workout screen', () => {
  it('only names options that were changed', () => {
    const d = draftFor(exercise(), null)
    expect(optionsText(d)).toBe('')
    expect(optionsText({ ...d, type: 'DROP', rir: 1, pause: 2 })).toBe('Drop set, 1 rep left, 2 s pause')
  })
  it('shows the same set of last time, or another machine as a guide', () => {
    const sets = [set({ reps: 10 }), set({ reps: 9 })]
    const last = { date: '2026-12-29', exerciseName: '', sets }
    expect(guideText(exercise({ lastTime: last }))).toBe('Last time 65 × 10')
    expect(guideText(exercise({ lastTime: last, logged: [set(), set(), set()] }))).toBe('Last time 65 × 9')
    expect(guideText(exercise({ elsewhere: { date: '2026-12-29', machineName: 'Cybex', sets } }))).toBe('On the Cybex 65 × 10')
    expect(guideText(exercise())).toBeNull()
  })
})

describe('helpers for weights', () => {
  it('drops about a quarter, on the stack', () => {
    expect(nextDrop(stage, 5).weight).toBe('50')
    expect(nextDrop({ ...stage, weight: '12' }, 2).weight).toBe('10')
  })
  it('loads a bar', () => {
    expect(platesText(65)).toBe('20 kg bar + 22.5 kg each side (20, 2.5)')
    expect(platesText(61)).toBe('20 kg bar + 20.5 kg each side')
    expect(platesText(20)).toBe('Empty 20 kg bar')
    expect(platesText(15)).toBeNull()
  })
})
