import { describe, expect, it } from 'vitest'
import { addDays, batchPortions, mondayOf, percent, quantityText } from './food'

describe('food helpers', () => {
  it('finds the Monday of a week', () => {
    expect(mondayOf('2026-11-04')).toBe('2026-11-02')
    expect(mondayOf('2026-11-02')).toBe('2026-11-02')
    expect(mondayOf('2026-11-08')).toBe('2026-11-02')
  })

  it('adds days across months', () => {
    expect(addDays('2026-11-30', 1)).toBe('2026-12-01')
  })

  it('shows shares as percentages', () => {
    expect(percent(0.147)).toBe('14.7%')
    expect(percent(0.4)).toBe('40%')
  })

  it('writes quantities people understand', () => {
    expect(quantityText(3, 'PIECE', 'egg')).toBe('3 eggs')
    expect(quantityText(1, 'PIECE', 'can')).toBe('1 can')
    expect(quantityText(0.5, 'PIECE', 'onion')).toBe('0.5 onion')
    expect(quantityText(300, 'G', null)).toBe('300 g')
  })

  it('builds batch portions for every person and day', () => {
    expect(batchPortions(['a', 'b'], ['2026-11-02', '2026-11-03'], 'LUNCH')).toEqual([
      { memberId: 'a', date: '2026-11-02', meal: 'LUNCH' },
      { memberId: 'b', date: '2026-11-02', meal: 'LUNCH' },
      { memberId: 'a', date: '2026-11-03', meal: 'LUNCH' },
      { memberId: 'b', date: '2026-11-03', meal: 'LUNCH' },
    ])
  })
})

describe('live recipe preview', () => {
  it('converts kitchen units like the server', async () => {
    const { gramsOf } = await import('./food')
    const oil = { gramsPerPiece: null, gramsPerMl: 0.92 }
    expect(gramsOf(oil, 1, 'TBSP')).toBeCloseTo(13.8)
    expect(gramsOf({ gramsPerPiece: 55, gramsPerMl: null }, 3, 'PIECE')).toBe(165)
    expect(gramsOf(oil, 2, 'PIECE')).toBeNull()
    expect(gramsOf(oil, 1.5, 'KG')).toBe(1500)
  })
})
