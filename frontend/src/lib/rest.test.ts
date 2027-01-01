import { beforeEach, describe, expect, it } from 'vitest'
import { clock, loadRest, restChoices, restTaken, saveRest, snapRest, type RestClock } from './rest'

const resting = (over: Partial<RestClock> = {}): RestClock =>
  ({ sessionId: 's1', startedAt: 1_000_000, endedAt: null, target: 120, exerciseKey: 'a', ...over })

describe('restTaken', () => {
  it('is exact when the next set was started with a tap', () => {
    expect(restTaken(resting({ endedAt: 1_125_000 }), 1_170_000, 8)).toEqual({ restSeconds: 125, restEstimated: false })
  })
  it('leaves out the time of the set itself when nobody tapped', () => {
    expect(restTaken(resting(), 1_152_000, 32)).toEqual({ restSeconds: 120, restEstimated: true })
  })
  it('never goes below zero', () => {
    expect(restTaken(resting(), 1_010_000, 80).restSeconds).toBe(0)
  })
  it('is unknown before the first set and after a long gap', () => {
    expect(restTaken(null, 0, 8).restSeconds).toBeNull()
    expect(restTaken(resting(), 1_000_000 + 2 * 3600_000, 8).restSeconds).toBeNull()
  })
})

describe('rest wheel', () => {
  it('goes from 0:30 to 5:00 in quarter minutes', () => {
    expect(restChoices.map(clock).slice(0, 2)).toEqual(['0:30', '0:45'])
    expect(clock(restChoices[restChoices.length - 1])).toBe('5:00')
  })
  it('snaps odd values onto the wheel', () => {
    expect([snapRest(100), snapRest(10), snapRest(600)]).toEqual([105, 30, 300])
  })
})

describe('saved clock', () => {
  beforeEach(() => localStorage.clear())
  it('survives a reload, for the same session only', () => {
    saveRest(resting())
    expect(loadRest('s1')?.target).toBe(120)
    expect(loadRest('s2')).toBeNull()
  })
})
