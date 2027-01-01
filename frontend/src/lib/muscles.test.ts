import { describe, expect, it } from 'vitest'
import { exercisesFor, groupOf, muscleGroups, searchExercises } from './muscles'
import type { Exercise } from './training'

const ex = (id: string, primaryMuscle: string, more: Partial<Exercise> = {}): Exercise => ({
  id, name: id.replace(/-/g, ' '), primaryMuscle, part: null, secondaryMuscles: [], pattern: 'CORE', equipment: 'CABLE',
  compound: false, custom: false, photo: false, timed: false, aliases: [], ...more,
})
const all = [
  ex('triceps-pushdown', 'TRICEPS', { part: 'TRICEPS_OUTER_HEAD', aliases: ['rope pushdown'] }),
  ex('overhead-extension', 'TRICEPS', { part: 'TRICEPS_LONG_HEAD' }),
  ex('bench-press', 'CHEST', { secondaryMuscles: ['TRICEPS'], equipment: 'BARBELL' }),
  ex('barbell-row', 'UPPER_BACK', { secondaryMuscles: ['LATS'], equipment: 'BARBELL' }),
  ex('barbell-shrug', 'UPPER_BACK', { part: 'TRAPS', equipment: 'BARBELL' }),
  ex('lat-pulldown', 'LATS'),
  ex('pull-up', 'LATS', { aliases: ['pullup'] }),
]
const ids = (r: { best: Exercise[]; also: Exercise[] }) => [r.best.map((e) => e.id), r.also.map((e) => e.id)]
const find = (muscle: string, part?: string) => {
  const g = groupOf(muscle)!
  return ids(exercisesFor(all, g, g.parts.find((p) => p.key === part) ?? null))
}

describe('exercises by muscle', () => {
  it('lists the muscle first, then what also works it', () => {
    expect(find('TRICEPS')).toEqual([['triceps-pushdown', 'overhead-extension'], ['bench-press']])
  })

  it('narrows to a part', () => {
    expect(find('TRICEPS', 'TRICEPS_LONG_HEAD')).toEqual([['overhead-extension'], ['triceps-pushdown']])
    expect(find('LATS', 'LATS')).toEqual([['lat-pulldown', 'pull-up'], ['barbell-row']])
    expect(find('LATS', 'UPPER_BACK')[0]).toEqual(['barbell-row'])
    expect(find('LATS', 'TRAPS')).toEqual([['barbell-shrug'], []])
  })

  it('offers no parts where the evidence does not support them', () => {
    expect(groupOf('BICEPS')!.parts).toEqual([])
    expect(muscleGroups.flatMap((g) => g.parts.map((p) => p.label)).join(' ')).not.toMatch(/lower abs|upper abs|lower chest/i)
  })

  it('searches names, other names, muscles and equipment', () => {
    const q = (s: string) => searchExercises(all, s).map((e) => e.id)
    expect(q('rope push')).toEqual(['triceps-pushdown'])
    expect(q('Pull-up')[0]).toBe('pull-up')
    expect(q('barbell chest')).toEqual(['bench-press'])
    expect(q(' ')).toEqual([])
  })
})
