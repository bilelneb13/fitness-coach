import { setsDone, setText } from '../../../lib/sets'
import type { Session } from '../../../lib/training'

/** What the workout came to, shown once it is finished. The list below holds every set. */
export function WorkoutSummary({ session }: { session: Session }) {
  const sets = session.exercises.reduce((n, e) => n + setsDone(e), 0)
  const compared = session.exercises.flatMap((e) => e.comparison ?? [])
  const better = compared.filter((c) => c.verdict === 'BETTER').length
  const bests = session.exercises.flatMap((e) => {
    const set = e.logged.find((s) => s.id === e.bestSetId)
    return set ? [{ name: e.exercise.name, set }] : []
  })
  return (
    <section aria-label="Workout summary" className="flex flex-col gap-3 rounded-[24px] bg-surface p-4">
      <h2 className="m-0 font-display text-[28px] font-semibold leading-tight">Workout done</h2>
      <div className="flex gap-8">
        <Stat value={String(sets)} label={sets === 1 ? 'set' : 'sets'} />
        {session.totalWeightKg > 0 && <Stat value={`${session.totalWeightKg.toLocaleString('en-GB')} kg`} label="lifted in total" />}
      </div>
      {bests.length > 0 && (
        <div>
          <h3 className="m-0 text-[15px] font-semibold text-accent-text">{bests.length === 1 ? 'New best' : `${bests.length} new bests`}</h3>
          <ul className="m-0 mt-1 flex list-none flex-col gap-1 p-0 text-[15px]">
            {bests.map((b) => <li key={b.set.id} className="flex justify-between gap-3"><span>{b.name}</span><span className="shrink-0 font-semibold">{setText(b.set)}</span></li>)}
          </ul>
        </div>
      )}
      <p className="m-0 text-[15px] text-soft">
        {compared.length === 0 ? 'Next time, each exercise is compared with today.'
          : better === 0 ? 'No step up today, and that is normal. Tap a result below to see the numbers.'
          : `Better than last time on ${better} of ${compared.length} ${compared.length === 1 ? 'exercise' : 'exercises'}. Tap a result below to see the numbers.`}
      </p>
    </section>
  )
}

function Stat({ value, label }: { value: string; label: string }) {
  return (
    <div>
      <div className="font-display text-[32px] font-semibold leading-none tabular-nums">{value}</div>
      <div className="mt-1 text-sm text-soft">{label}</div>
    </div>
  )
}
