import { useState } from 'react'
import { Check, ChevronRight } from 'lucide-react'
import { areaLabel, partTitle } from '../../../lib/routine'
import type { Phase, Session } from '../../../lib/training'
import { RoutineSheet } from './RoutineSheet'

interface Props {
  session: Session
  phase: Phase
  /** Outlined, because it is what comes next. */
  lead: boolean
  run: (fn: () => Promise<Session>) => Promise<Session | null>
}

/** One row of the workout for the warm-up or the stretches. It opens the routine. */
export function RoutineRow({ session, phase, lead, run }: Props) {
  const [open, setOpen] = useState(false)
  const { plan, status } = phase === 'BEFORE' ? session.mobility : session.stretching
  const done = plan.drills.filter((d) => d.done).length
  const summary = status === 'SKIPPED' ? 'Skipped'
    : status === 'DONE' ? 'Done'
      : status === 'MINIMUM' && done === 0 ? 'Short version done'
        : done > 0 ? `${done} of ${plan.drills.length} done`
          : session.finished ? 'Not done'
          : `${areaLabel[session.area]}, ${Math.round(plan.fullSeconds / 60)} min`
  return (
    <>
      <button type="button" aria-haspopup="dialog" onClick={() => setOpen(true)}
        className={`flex min-h-15 w-full items-center justify-between gap-3 rounded-[20px] border-0 bg-surface px-3.5 py-2 text-left ${lead && !status ? 'outline-2 outline-accent' : ''}`}>
        <span>
          <span className="block text-[17px] font-semibold">{partTitle[phase]}</span>
          <span className="block text-sm text-soft">{summary}</span>
        </span>
        {status && status !== 'SKIPPED'
          ? <span role="img" aria-label="Done" className="grid size-8 place-items-center rounded-full bg-accent text-accent-ink"><Check size={18} strokeWidth={3} /></span>
          : <ChevronRight size={22} aria-hidden className="text-soft" />}
      </button>
      {open && <RoutineSheet session={session} phase={phase} run={run} onClose={() => setOpen(false)} />}
    </>
  )
}
