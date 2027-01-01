import { Dumbbell } from 'lucide-react'
import type { Exercise } from '../lib/training'

interface Props {
  exercise: Exercise
  /** Shows the start and the end of the movement in turn, a few times. */
  moving?: boolean
  className?: string
}

/** The exercise's photo, or a plain tile for the ones without. Decorative: the name is always next to it. */
export function ExercisePhoto({ exercise, moving = false, className = '' }: Props) {
  const layer = 'absolute inset-0 size-full object-cover object-[50%_30%]'
  return (
    <span aria-hidden className={`relative block overflow-hidden bg-raised ${className}`}>
      {exercise.photo ? (
        <>
          <img src={`/exercises/${exercise.id}-0.webp`} alt="" loading="lazy" className={layer} />
          {moving && <img src={`/exercises/${exercise.id}-1.webp`} alt="" className={`${layer} other-frame`} />}
        </>
      ) : <Dumbbell size={24} className="absolute inset-0 m-auto text-soft" />}
    </span>
  )
}
