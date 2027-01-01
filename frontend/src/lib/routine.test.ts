import { expect, it } from 'vitest'
import { doseText, moved } from './routine'

it('says how much to do', () => {
  expect(doseText({ reps: 10, holdSeconds: 30, perSide: true })).toBe('10 reps each side')
  expect(doseText({ reps: null, holdSeconds: 45, perSide: false })).toBe('45 s')
})

it('moves a drill and stops at the ends', () => {
  expect(moved(['a', 'b', 'c'], 2, -1)).toEqual(['a', 'c', 'b'])
  expect(moved(['a', 'b'], 1, 1)).toEqual(['a', 'b'])
})
