import type { CoachTone, Experience, Goal } from '../lib/api'

export const goalLabel: Record<Goal, string> = {
  FAT_LOSS: 'Fat loss',
  RECOMP: 'Recomp',
  MUSCLE_GAIN: 'Muscle gain',
  MAINTENANCE: 'Maintenance',
}

export const experienceLabel: Record<Experience, string> = {
  NEW: 'New to the gym',
  SOME: 'Some experience',
  EXPERIENCED: 'Experienced',
}

export const toneLabel: Record<CoachTone, string> = {
  SUPPORTIVE: 'Supportive',
  DIRECT: 'Direct',
  TOUGH_LOVE: 'Tough love',
}
