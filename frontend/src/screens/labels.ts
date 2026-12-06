import type { CoachTone, Goal } from '../lib/api'

export const goalLabel: Record<Goal, string> = {
  FAT_LOSS: 'Fat loss',
  RECOMP: 'Recomp',
  MUSCLE_GAIN: 'Muscle gain',
  MAINTENANCE: 'Maintenance',
}

export const toneLabel: Record<CoachTone, string> = {
  SUPPORTIVE: 'Supportive',
  DIRECT: 'Direct',
  TOUGH_LOVE: 'Tough love',
}
