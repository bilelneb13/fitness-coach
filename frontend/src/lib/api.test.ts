import { describe, expect, it } from 'vitest'
import { readCookie } from './api'
import { daysAgo, isoDate } from './dates'

describe('readCookie', () => {
  it('finds a cookie among others', () => {
    expect(readCookie('XSRF-TOKEN', 'a=1; XSRF-TOKEN=abc%3D%3D; b=2')).toBe('abc==')
  })

  it('returns null when missing', () => {
    expect(readCookie('XSRF-TOKEN', 'a=1')).toBeNull()
  })
})

describe('dates', () => {
  it('formats local dates', () => {
    expect(isoDate(new Date(2026, 0, 5, 23, 30))).toBe('2026-01-05')
  })

  it('goes back across a month boundary', () => {
    expect(daysAgo(6, new Date(2026, 11, 3))).toBe('2026-11-27')
  })
})
