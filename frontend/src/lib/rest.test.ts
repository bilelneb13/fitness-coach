import { beforeEach, describe, expect, it } from 'vitest'
import { clock, loadRest, restChoices, restTaken, saveRest, snapRest, type RestClock } from './rest'

const resting = (over: Partial<RestClock> = {}): RestClock =>
  ({ sessionId: 's1', startedAt: 1_000_000, target: 120, exerciseKey: 'a', extraTarget: null, ...over })

describe('restTaken', () => {
  it('leaves out the time of the set itself, with nothing to tap', () => {
    expect(restTaken(resting(), 1_152_000, 32)).toEqual({ restSeconds: 120, restEstimated: true })
  })
  it('is never lost when the next set is logged quickly', () => {
    expect(restTaken(resting(), 1_020_000, 40).restSeconds).toBe(10)
    expect(restTaken(resting(), 1_060_000, 40).restSeconds).toBe(30)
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
