import { describe, expect, it } from 'vitest'
import { scale, signed, ticks } from './progress'

describe('progress helpers', () => {
  it('signs changes', () => {
    expect(signed(0.4)).toBe('+0.4')
    expect(signed(-0.25)).toBe('-0.25')
    expect(signed(0)).toBe('0')
    expect(signed(null)).toBe('–')
  })

  it('scales with padding and copes with a flat series', () => {
    const s = scale([0, 10], [0, 120], 0)
    expect(s(5)).toBe(60)
    const flat = scale([70, 70], [100, 0], 0)
    expect(flat(70)).toBe(50)
  })

  it('picks round ticks', () => {
    expect(ticks([69.3, 71.8], 4)).toEqual([70, 71])
    expect(ticks([60, 100], 4)).toEqual([60, 70, 80, 90, 100])
    expect(ticks([70, 70])).toEqual([70])
    expect(ticks([])).toEqual([])
  })
})
