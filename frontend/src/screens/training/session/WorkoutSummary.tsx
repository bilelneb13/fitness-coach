import { setsDone } from '../../../lib/sets'
import type { Session } from '../../../lib/training'

/** What the workout came to, shown once it is finished. The list below holds each exercise's verdict. */
export function WorkoutSummary({ session }: { session: Session }) {
  const sets = session.exercises.reduce((n, e) => n + setsDone(e), 0)
  const compared = session.exercises.flatMap((e) => e.comparison ?? [])
  const better = compared.filter((c) => c.verdict === 'BETTER').length
  return (
    <section aria-label="Workout summary" className="flex flex-col gap-1 rounded-[24px] bg-surface p-4">
      <h2 className="m-0 font-display text-[28px] font-semibold leading-tight">Workout done</h2>
      <p className="m-0 text-[15px] text-soft">{sets} {sets === 1 ? 'set' : 'sets'} logged.</p>
      <p className="m-0 text-[15px]">
        {compared.length === 0 ? 'Next time, each exercise is compared with today.'
          : better === 0 ? 'No step up today, and that is normal. Tap an exercise to see the numbers.'
          : `Better than last time on ${better} of ${compared.length} ${compared.length === 1 ? 'exercise' : 'exercises'}. Tap one to see the numbers.`}
      </p>
    </section>
  )
}
