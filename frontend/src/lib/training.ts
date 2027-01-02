// Types and calls for training, check-ins and training settings (Phase 2).
import { request } from './api'

export type TimeSlot = 'FASTED_MORNING' | 'AFTER_BREAKFAST' | 'EVENING'
export type DayPart = 'MORNING' | 'AFTERNOON' | 'EVENING'
export type LastMeal = 'FASTED' | 'ONE_HOUR' | 'TWO_HOURS' | 'THREE_HOURS'
export type BlockStatus = 'DONE' | 'MINIMUM' | 'SKIPPED'
export type Block = 'MOBILITY' | 'CARDIO'
export type HabitState = 'ON_TRACK' | 'MISSED_ONCE' | 'MISSED_TWICE'
export type Confidence = 'EXACT' | 'GUESS' | 'NONE'

export interface Exercise {
  id: string
  name: string
  primaryMuscle: string
  /** The part of the primary muscle it emphasises, such as UPPER_CHEST. */
  part: string | null
  secondaryMuscles: string[]
  pattern: string
  equipment: string
  compound: boolean
  custom: boolean
  /** True when the app has photos of it. */
  photo: boolean
  /** Held for time: its reps are seconds. */
  timed: boolean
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
  days: { name: string; cardioFinisher: boolean; exercises: Exercise[] }[]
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

export type SetType = 'NORMAL' | 'WARM_UP' | 'DROP'
export type Sides = 'BOTH' | 'ONE_SIDE' | 'ALTERNATING'
export type Loading = 'PLATE_LOADED' | 'CABLE_STACK' | 'WEIGHT_STACK'

/** One lighter stage of a drop set. */
export interface Drop {
  weightKg: number
  addonKg: number
  reps: number
}

/** What was done in one set. The weight is the whole load, add-on weight included. */
export interface SetDetails {
  weightKg: number
  addonKg: number
  reps: number
  rir: number | null
  type: SetType
  sides: Sides
  otherSideReps: number | null
  pauseSeconds: number | null
  /** A timed hold; reps is 1. */
  holdSeconds: number | null
  drops: Drop[]
}

export interface Machine {
  id: string
  exerciseId: string
  brand: string
  loading: Loading
  stepKg: number | null
  addonsKg: number[]
  seatNote: string | null
}

export interface MachineInput {
  brand: string
  loading: Loading
  stepKg: number | null
  addonsKg: number[]
  seatNote: string
}

export interface MachineChoice {
  machine: Machine
  bestKg: number | null
  bestReps: number | null
  lastUsed: string | null
}

export interface SetView extends SetDetails {
  id: string
  setNumber: number
  machineId: string | null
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
  /** The heaviest one. */
  weightKg: number | null
  /** Set by set. Empty the first time. */
  weights: number[]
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
  /** Measured in seconds: target reps are seconds. */
  timed: boolean
  machine: Machine | null
  /** The last session on another machine, a guide only. */
  elsewhere: { date: string; machineName: string | null; sets: SetView[] } | null
  /** Next to an earlier session on the same machine, once a set is logged. */
  comparison: Comparison | null
  /** Once finished: what to do next time. Null when it was done again since. */
  next: Target | null
  /** Once finished: the set that beat every session before. */
  bestSetId: string | null
}

export type MetricKind = 'STRENGTH' | 'TOP_WEIGHT' | 'TOTAL_REPS' | 'TOTAL_HOLD' | 'TOTAL_WEIGHT' | 'AVERAGE_REST' | 'TIME'

export interface Metric {
  kind: MetricKind
  before: number
  now: number
  /** Null when more or less is neither good nor bad. */
  change: 'BETTER' | 'SAME' | 'LOWER' | null
}

export interface Comparison {
  date: string
  dayPart: DayPart
  lastMeal: LastMeal | null
  sameConditions: boolean
  verdict: 'BETTER' | 'SAME' | 'MIXED' | 'LOWER'
  headline: string
  detail: string
  metrics: Metric[]
}

export type Phase = 'BEFORE' | 'AFTER'
export type Area = 'UPPER' | 'LOWER' | 'FULL_BODY' | 'CHEST' | 'BACK' | 'SHOULDERS' | 'ARMS'

/** A drill from the library, for choosing one. */
export interface DrillInfo {
  id: string
  name: string
  phase: Phase
  feel: string
}

/** A drill in today's routine. */
export interface PlannedDrill {
  id: string
  name: string
  cue: string
  steps: string[]
  feel: string
  /** Null when it is done for time. */
  reps: number | null
  /** One side. */
  holdSeconds: number
  perSide: boolean
  /** The whole drill, both sides. */
  seconds: number
  inMinimum: boolean
  done: boolean
}

export interface RoutineBlock {
  plan: { drills: PlannedDrill[]; fullSeconds: number; minimumSeconds: number; custom: boolean }
  status: BlockStatus | null
}

export interface Session {
  id: string
  date: string
  dayName: string
  programDayId: string | null
  timeSlot: TimeSlot
  dayPart: DayPart
  lastMeal: LastMeal | null
  finished: boolean
  startedAt: string
  finishedAt: string | null
  leadWith: Block | null
  together: { id: string; partners: string[] } | null
  area: Area
  mobility: RoutineBlock
  stretching: RoutineBlock
  cardio: {
    planned: boolean
    plan: { fullMinutes: number; minimumMinutes: number; options: string[]; guidance: string }
    status: BlockStatus | null
  }
  exercises: SessionExercise[]
  /** Once finished: weight times reps, without bodyweight and holds. */
  totalWeightKg: number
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

export interface ExerciseGuide {
  steps: string[]
  mistakes: string[]
}

export interface HistoryEntry {
  date: string
  dayName: string
  /** Null when the machine was not noted. */
  machineId: string | null
  machineName: string | null
  sets: SetView[]
  estimatedOneRepMaxKg: number
}

/** Only what changed; the rest is left as it is. */
export interface SlotSettings {
  restSeconds?: number
  weightStepKg?: number
}

export interface NewSet extends SetDetails {
  slotId: string | null
  exerciseId: string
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
  guide: (id: string) => request<ExerciseGuide>('GET', `/api/exercises/${id}/guide`),
  history: (id: string) => request<HistoryEntry[]>('GET', `/api/exercises/${id}/history`),

  templates: () => request<Template[]>('GET', '/api/program-templates'),
  recommended: () => request<{ templateKey: string; reason: string }>('GET', '/api/program-templates/recommended'),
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
  setLastMeal: (id: string, lastMeal: LastMeal) => request<Session>('PUT', `/api/sessions/${id}/last-meal`, { lastMeal }),
  trainTogether: (id: string) => request<Session>('POST', `/api/sessions/${id}/together`),
  setBlocks: (id: string, blocks: { mobility?: BlockStatus; stretching?: BlockStatus; cardio?: BlockStatus }) =>
    request<Session>('PUT', `/api/sessions/${id}/blocks`, blocks),
  logSet: (id: string, set: NewSet) =>
    request<Session>('POST', `/api/sessions/${id}/sets`, set),
  updateSet: (id: string, setId: string, set: SetDetails) =>
    request<Session>('PUT', `/api/sessions/${id}/sets/${setId}`, set),
  deleteSet: (id: string, setId: string) => request<Session>('DELETE', `/api/sessions/${id}/sets/${setId}`),
  /** Takes an exercise that is not in the program out of the workout, with its sets. */
  removeExercise: (id: string, exerciseId: string) =>
    request<Session>('DELETE', `/api/sessions/${id}/exercises/${exerciseId}`),
  slotSettings: (id: string, slotId: string, settings: SlotSettings) =>
    request<Session>('PUT', `/api/sessions/${id}/slots/${slotId}/settings`, settings),
  setDrills: (id: string, phase: Phase, done: string[]) =>
    request<Session>('PUT', `/api/sessions/${id}/drills`, { phase, done }),
  setArea: (id: string, area: Area) => request<Session>('PUT', `/api/sessions/${id}/area`, { area }),
  drills: () => request<DrillInfo[]>('GET', '/api/drills'),
  saveRoutine: (area: Area, phase: Phase, drillIds: string[]) =>
    request<unknown>('PUT', `/api/routines/${area}/${phase}`, { drillIds }),
  resetRoutine: (area: Area, phase: Phase) => request<unknown>('DELETE', `/api/routines/${area}/${phase}`),
  chooseMachine: (id: string, exerciseId: string, machineId: string | null) =>
    request<Session>('PUT', `/api/sessions/${id}/exercises/${exerciseId}/machine`, { machineId }),
  machines: (exerciseId: string) => request<MachineChoice[]>('GET', `/api/exercises/${exerciseId}/machines`),
  addMachine: (exerciseId: string, m: MachineInput) =>
    request<Machine>('POST', `/api/exercises/${exerciseId}/machines`, m),
  updateMachine: (id: string, m: MachineInput) => request<Machine>('PUT', `/api/machines/${id}`, m),
  swap: (id: string, slotId: string, exerciseId: string, permanent: boolean) =>
    request<Session>('POST', `/api/sessions/${id}/swaps`, { slotId, exerciseId, permanent }),

  checkin: (date: string) => request<Checkin>('GET', `/api/checkins/${date}`),
  saveCheckin: (date: string, c: CheckinInput) => request<Checkin>('PUT', `/api/checkins/${date}`, c),
}
