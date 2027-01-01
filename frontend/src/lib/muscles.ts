// How the exercise list is browsed: by muscle, then by the part of it to emphasise.
// Parts without evidence that an exercise choice matters are left out on purpose, such as lower abs or the heads of
// the biceps. See docs/research/training-strategies.md, section 7.
import { humanize, muscleLabel } from './format'
import type { Exercise } from './training'

export interface Part {
  key: string
  label: string
  note: string
  /** Set when the part is a muscle of its own in the library. */
  muscle?: string
  /** True when the group's other exercises train this part too, only less. */
  othersToo?: boolean
}

export interface MuscleGroup {
  key: string
  label: string
  /** The photo file that stands for the group. */
  photo: string
  muscles: string[]
  parts: Part[]
}

export const muscleGroups: MuscleGroup[] = [
  { key: 'chest', label: 'Chest', photo: 'incline-dumbbell-press-0', muscles: ['CHEST'], parts: [
    { key: 'UPPER_CHEST', label: 'Upper chest', othersToo: true,
      note: 'Pressing on an incline grows the top of the chest more than pressing flat.' },
  ] },
  { key: 'back', label: 'Back', photo: 'lat-pulldown-0', muscles: ['LATS', 'UPPER_BACK', 'LOWER_BACK'], parts: [
    { key: 'LATS', muscle: 'LATS', label: 'Lats',
      note: 'The wide muscles at the sides of the back. Pulldowns, pull-ups and rows all train them.' },
    { key: 'UPPER_BACK', muscle: 'UPPER_BACK', label: 'Upper back',
      note: 'The muscles between the shoulder blades. Rows train them most directly.' },
    { key: 'TRAPS', label: 'Traps', note: 'The muscles from the neck to the shoulders, trained by shrugs.' },
    { key: 'LOWER_BACK', muscle: 'LOWER_BACK', label: 'Lower back',
      note: 'The muscles along the lower spine. Deadlifts and squats already work them hard.' },
  ] },
  { key: 'shoulders', label: 'Shoulders', photo: 'dumbbell-lateral-raise-1', muscles: ['FRONT_DELTS', 'SIDE_DELTS', 'REAR_DELTS'], parts: [
    { key: 'FRONT_DELTS', muscle: 'FRONT_DELTS', label: 'Front',
      note: 'Every chest and shoulder press works the front, so it rarely needs much extra.' },
    { key: 'SIDE_DELTS', muscle: 'SIDE_DELTS', label: 'Side', note: 'The side makes the shoulders look wider. Raises train it most directly.' },
    { key: 'REAR_DELTS', muscle: 'REAR_DELTS', label: 'Rear', note: 'The back of the shoulder, trained by reverse flies, face pulls and rows.' },
  ] },
  { key: 'biceps', label: 'Biceps', photo: 'concentration-curl-0', muscles: ['BICEPS'], parts: [] },
  { key: 'triceps', label: 'Triceps', photo: 'overhead-cable-extension-0', muscles: ['TRICEPS'], parts: [
    { key: 'TRICEPS_LONG_HEAD', label: 'Long head', othersToo: true,
      note: 'The big inner part at the back of the arm. It grows most when you extend the arm overhead, which also works the rest of the triceps well.' },
    { key: 'TRICEPS_OUTER_HEAD', label: 'Outer head', othersToo: true,
      note: 'The outer side of the arm. Close-grip presses, dips and pushdowns work it well.' },
  ] },
  { key: 'forearms', label: 'Forearms', photo: 'dumbbell-wrist-curl-0', muscles: ['FOREARMS'], parts: [] },
  { key: 'quads', label: 'Quads', photo: 'front-squat-0', muscles: ['QUADS'], parts: [
    { key: 'RECTUS_FEMORIS', label: 'Front of the thigh',
      note: 'The middle muscle that runs from hip to knee. Leg extensions grow it more reliably than squats.' },
  ] },
  { key: 'hamstrings', label: 'Hamstrings', photo: 'seated-leg-curl-0', muscles: ['HAMSTRINGS'], parts: [
    { key: 'HAMSTRINGS_HINGE', label: 'Hip hinge',
      note: 'Bending at the hips, as in a Romanian deadlift. It grows other parts of the hamstrings than curls do, so do some of both.' },
    { key: 'HAMSTRINGS_CURL', label: 'Knee curl',
      note: 'Bending the knee against a load. Seated curls grew the hamstrings more than lying ones.' },
  ] },
  { key: 'glutes', label: 'Glutes', photo: 'hip-thrust-0', muscles: ['GLUTES'], parts: [
    { key: 'SIDE_GLUTES', label: 'Side glutes', note: 'The muscle at the side of the hip that moves the leg outward and keeps the hips level.' },
  ] },
  { key: 'adductors', label: 'Inner thighs', photo: 'hip-adduction-machine-0', muscles: ['ADDUCTORS'], parts: [] },
  { key: 'calves', label: 'Calves', photo: 'standing-calf-raise-0', muscles: ['CALVES'], parts: [
    { key: 'GASTROCNEMIUS', label: 'Upper calf', note: 'The round part you can see. It needs a straight knee, so do standing raises.' },
    { key: 'SOLEUS', label: 'Lower calf', othersToo: true,
      note: 'The flat muscle underneath. Seated raises target it, but standing raises grow it about as much.' },
  ] },
  { key: 'abs', label: 'Abs', photo: 'cable-crunch-0', muscles: ['ABS'], parts: [
    { key: 'OBLIQUES', label: 'Obliques', note: 'The sides of the waist, trained by twisting, side bending and resisting both.' },
  ] },
]

export const groupOf = (muscle: string) => muscleGroups.find((g) => g.muscles.includes(muscle)) ?? null

/** The exercises for a muscle group, or for one part of it: the best ones first, then the ones that also work it. */
export function exercisesFor(all: Exercise[], group: MuscleGroup, part: Part | null): { best: Exercise[]; also: Exercise[] } {
  const inGroup = (e: Exercise) => group.muscles.includes(e.primaryMuscle)
  // A muscle of its own leaves out exercises that emphasise another listed part: shrugs are traps, not upper back.
  const isBest = (e: Exercise) => !part ? inGroup(e)
    : part.muscle ? e.primaryMuscle === part.muscle && !group.parts.some((p) => p.key === e.part)
    : e.part === part.key
  const alsoWorks = (e: Exercise) => !part ? e.secondaryMuscles.some((m) => group.muscles.includes(m))
    : part.muscle ? e.secondaryMuscles.includes(part.muscle)
    : Boolean(part.othersToo) && inGroup(e)
  return { best: all.filter(isBest), also: all.filter((e) => !isBest(e) && alsoWorks(e)) }
}

const plain = (s: string) => s.toLowerCase().normalize('NFD').replace(/\p{M}/gu, '').replace(/[^a-z0-9]+/g, ' ').trim()

/** Exercises where every typed word starts a word of the name, another name, the muscle or the equipment. */
export function searchExercises(all: Exercise[], query: string): Exercise[] {
  const q = plain(query)
  if (!q) return []
  const wanted = q.split(' ')
  return all
    .flatMap((e) => {
      const names = [e.name, ...e.aliases].map(plain)
      const words = [...names, plain(muscleLabel[e.primaryMuscle]), plain(humanize(e.equipment))].join(' ').split(' ')
      if (!wanted.every((w) => words.some((x) => x.startsWith(w)))) return []
      const rank = names.includes(q) ? 0 : names.some((n) => n.startsWith(q)) ? 1 : 2
      return [{ e, rank }]
    })
    .sort((a, b) => a.rank - b.rank)
    .map(({ e }) => e)
}
