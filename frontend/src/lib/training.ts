// Types and calls for training, check-ins and training settings (Phase 2).
import { request } from './api'

export type TimeSlot = 'FASTED_MORNING' | 'AFTER_BREAKFAST' | 'EVENING'
export type BlockStatus = 'DONE' | 'MINIMUM' | 'SKIPPED'
export type Block = 'MOBILITY' | 'CARDIO'
export type HabitState = 'ON_TRACK' | 'MISSED_ONCE' | 'MISSED_TWICE'
export type Confidence = 'EXACT' | 'GUESS' | 'NONE'

export interface Exercise {
  id: string
  name: string
  primaryMuscle: string
  secondaryMuscles: string[]
  pattern: string
  equipment: string
  compound: boolean
  custom: boolean
  aliases: string[]
}

export interface Slot {
  id: string
  exercise: Exercise
  sets: number
  repMin: number
  repMax: number
  restSeconds: number | null
  weightStepKg: number | null
  notes: string | null
}

export interface Day {
  id: string
  position: number
  name: string
  cardioFinisher: boolean
  slots: Slot[]
}

export interface Program {
  id: string
  name: string
  source: 'IMPORTED' | 'TEMPLATE'
  templateKey: string | null
  days: Day[]
  weeklySets: Record<string, number>
  pendingProposals: number
}

export interface SlotInput {
  id?: string
  exerciseId: string
  sets: number
  repMin: number
  repMax: number
  restSeconds?: number | null
  weightStepKg?: number | null
  notes?: string | null
}

export interface DayInput {
  id?: string
  name: string
  cardioFinisher: boolean
  slots: SlotInput[]
}

export interface ProgramInput {
  name: string
  days: DayInput[]
}

export interface Template {
  key: string
  name: string
  description: string
  daysPerWeek: number
  days: { name: string; cardioFinisher: boolean; exercises: string[] }[]
}

export interface ImportLine {
  line: string
  typedName: string
  match: Exercise | null
  confidence: Confidence
  sets: number
  repMin: number
  repMax: number
  restSeconds: number | null
}

export interface ImportPreview {
  name: string
  days: { name: string; cardioFinisher: boolean; exercises: ImportLine[] }[]
  skippedLines: string[]
}

export interface Proposal {
  id: string
  changeType: string
  title: string
  rationale: string
  status: 'PENDING' | 'ACCEPTED' | 'REJECTED'
}

export interface SetView {
  id: string
  setNumber: number
  weightKg: number
  reps: number
  rir: number | null
  /** Seconds rested before this set; null when unknown. */
  restSeconds: number | null
  restEstimated: boolean
}

export interface LastTime {
  date: string
  exerciseName: string
  sets: SetView[]
}

export interface Target {
  weightKg: number | null
  reps: number[]
  reason: 'FIRST_TIME' | 'ADD_REPS' | 'ADD_WEIGHT' | 'TOP_OF_RANGE_NO_STEP'
  advice: string
}

export interface SessionExercise {
  slotId: string | null
  exercise: Exercise
  plannedExercise: Exercise | null
  swapped: boolean
  sets: number
  repMin: number
  repMax: number
  restSeconds: number | null
  weightStepKg: number
  target: Target
  lastTime: LastTime | null
  slotLastTime: LastTime | null
  logged: SetView[]
}

export interface Drill {
  name: string
  seconds: number
  cue: string
  inMinimum: boolean
}

export interface Session {
  id: string
  date: string
  dayName: string
  programDayId: string | null
  timeSlot: TimeSlot
  finished: boolean
  startedAt: string
  finishedAt: string | null
  leadWith: Block | null
  together: { id: string; partners: string[] } | null
  mobility: { plan: { drills: Drill[]; fullSeconds: number; minimumSeconds: number }; status: BlockStatus | null }
  cardio: {
    planned: boolean
    plan: { fullMinutes: number; minimumMinutes: number; options: string[]; guidance: string }
    status: BlockStatus | null
  }
  exercises: SessionExercise[]
}

export interface SessionSummary {
  id: string
  date: string
  dayName: string
  timeSlot: TimeSlot
  finished: boolean
  setCount: number
  mobility: BlockStatus | null
  cardioPlanned: boolean
  cardio: BlockStatus | null
  together: boolean
}

export interface Checkin {
  date: string
  sleepHours: number | null
  sleepQuality: number | null
  steps: number | null
  stepTarget: number
  creatine: boolean
  creatineStreak: number
  caffeineAt: string | null
  caffeineWarning: string | null
  takesCreatine: boolean
  usesCaffeine: boolean
}

export interface CheckinInput {
  sleepHours: number | null
  sleepQuality: number | null
  steps: number | null
  creatine: boolean
  caffeineAt: string | null
}

export interface TrainingToday {
  date: string
  program: { id: string; name: string } | null
  days: { id: string; name: string; cardioFinisher: boolean }[]
  nextDayId: string | null
  openSession: SessionSummary | null
  recent: SessionSummary[]
  sessionsThisWeek: number
  mobility: HabitState
  cardio: HabitState
  nudges: string[]
  togetherInvites: { togetherId: string; partnerName: string; dayName: string }[]
  pendingProposals: number
  defaultTimeSlot: TimeSlot
  checkin: Checkin
}

export interface TrainingSettings {
  defaultTimeSlot: TimeSlot | null
  bedtime: string
  takesCreatine: boolean
  usesCaffeine: boolean
  dailyStepTarget: number
}

export interface HistoryEntry {
  date: string
  dayName: string
  sets: SetView[]
  estimatedOneRepMaxKg: number
}

/** Only what changed; the rest is left as it is. */
export interface SlotSettings {
  restSeconds?: number
  weightStepKg?: number
}

export interface NewSet {
  slotId: string | null
  exerciseId: string
  weightKg: number
  reps: number
  rir: number | null
  restSeconds: number | null
  restEstimated: boolean
}

/** Get without a body for 204: null means "nothing yet". */
async function optional<T>(path: string): Promise<T | null> {
  const result = await request<T | undefined>('GET', path)
  return result ?? null
}

export const training = {
  today: () => request<TrainingToday>('GET', '/api/training/today'),
  settings: () => request<TrainingSettings>('GET', '/api/training/settings'),
  saveSettings: (s: TrainingSettings) => request<TrainingSettings>('PUT', '/api/training/settings', s),

  exercises: () => request<Exercise[]>('GET', '/api/exercises'),
  createExercise: (e: { name: string; primaryMuscle: string; pattern: string; equipment: string }) =>
    request<Exercise>('POST', '/api/exercises', e),
  alternatives: (id: string) => request<Exercise[]>('GET', `/api/exercises/${id}/alternatives`),
  history: (id: string) => request<HistoryEntry[]>('GET', `/api/exercises/${id}/history`),

  templates: () => request<Template[]>('GET', '/api/program-templates'),
  activeProgram: () => optional<Program>('/api/programs/active'),
  adoptTemplate: (key: string) => request<Program>('POST', `/api/programs/from-template/${key}`),
  previewImport: (text: string) => request<ImportPreview>('POST', '/api/programs/import/preview', { text }),
  createProgram: (p: ProgramInput) => request<Program>('POST', '/api/programs', p),
  updateProgram: (id: string, p: ProgramInput) => request<Program>('PUT', `/api/programs/${id}`, p),
  proposals: (programId: string) => request<Proposal[]>('GET', `/api/programs/${programId}/proposals`),
  refreshProposals: (programId: string) => request<Proposal[]>('POST', `/api/programs/${programId}/proposals/refresh`),
  acceptProposal: (id: string) => request<Proposal>('POST', `/api/proposals/${id}/accept`),
  rejectProposal: (id: string) => request<Proposal>('POST', `/api/proposals/${id}/reject`),

  startSession: (body: { programDayId: string | null; timeSlot: TimeSlot; date?: string; togetherId?: string }) =>
    request<Session>('POST', '/api/sessions', body),
  session: (id: string) => request<Session>('GET', `/api/sessions/${id}`),
  sessions: (from: string, to: string) => request<SessionSummary[]>('GET', `/api/sessions?from=${from}&to=${to}`),
  finish: (id: string) => request<Session>('POST', `/api/sessions/${id}/finish`),
  discard: (id: string) => request<void>('DELETE', `/api/sessions/${id}`),
  setTimeSlot: (id: string, timeSlot: TimeSlot) => request<Session>('PUT', `/api/sessions/${id}/time-slot`, { timeSlot }),
  trainTogether: (id: string) => request<Session>('POST', `/api/sessions/${id}/together`),
  setBlocks: (id: string, blocks: { mobility?: BlockStatus; cardio?: BlockStatus }) =>
    request<Session>('PUT', `/api/sessions/${id}/blocks`, blocks),
  logSet: (id: string, set: NewSet) =>
    request<Session>('POST', `/api/sessions/${id}/sets`, set),
  updateSet: (id: string, setId: string, set: { weightKg: number; reps: number; rir: number | null }) =>
    request<Session>('PUT', `/api/sessions/${id}/sets/${setId}`, set),
  deleteSet: (id: string, setId: string) => request<Session>('DELETE', `/api/sessions/${id}/sets/${setId}`),
  slotSettings: (id: string, slotId: string, settings: SlotSettings) =>
    request<Session>('PUT', `/api/sessions/${id}/slots/${slotId}/settings`, settings),
  swap: (id: string, slotId: string, exerciseId: string, permanent: boolean) =>
    request<Session>('POST', `/api/sessions/${id}/swaps`, { slotId, exerciseId, permanent }),

  checkin: (date: string) => request<Checkin>('GET', `/api/checkins/${date}`),
  saveCheckin: (date: string, c: CheckinInput) => request<Checkin>('PUT', `/api/checkins/${date}`, c),
}
