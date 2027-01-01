import { ArrowRight, ChevronRight, Equal, TrendingDown, TrendingUp } from 'lucide-react'
import { Sheet } from '../../../components/ui/Sheet'
import { changeText, comparedWith, metricLabel, metricValue, nextSteps } from '../../../lib/compare'
import { dayLabel } from '../../../lib/dates'
import type { Comparison, SessionExercise } from '../../../lib/training'

const icons = { BETTER: TrendingUp, SAME: Equal, MIXED: Equal, LOWER: TrendingDown }

/** The verdict in one line. Tapping it opens the numbers. */
export function VerdictRow({ comparison: c, onOpen }: { comparison: Comparison; onOpen: () => void }) {
  const Icon = icons[c.verdict]
  return (
    <button type="button" onClick={onOpen}
      className="flex min-h-13 w-full items-center gap-3 rounded-2xl border-0 bg-raised px-3.5 py-2 text-left text-ink">
      <Icon size={20} aria-hidden className={`shrink-0 ${c.verdict === 'BETTER' ? 'text-accent-text' : 'text-soft'}`} />
      <span className="min-w-0 flex-1">
        <span className="block text-[15px] font-semibold leading-tight">{c.headline}</span>
        <span className="block text-sm text-soft">{c.detail}</span>
      </span>
      <ChevronRight size={18} aria-hidden className="shrink-0 text-soft" />
    </button>
  )
}

/** Today next to the earlier session, number by number. */
export function CompareSheet({ ex, comparison: c, onClose }: { ex: SessionExercise; comparison: Comparison; onClose: () => void }) {
  const steps = nextSteps(ex)
  return (
    <Sheet title={c.headline} description={c.detail} onClose={onClose}>
      <p className="m-0 text-[15px]">{comparedWith(c, dayLabel(c.date))}</p>
      <ul className="m-0 flex list-none flex-col rounded-[20px] bg-surface p-0">
        {c.metrics.map((m, i) => (
          <li key={m.kind} className={`flex items-center justify-between gap-3 px-3.5 py-3 ${i ? 'border-0 border-t border-solid border-rule' : ''}`}>
            <span>
              <span className="block text-[15px] font-semibold">{metricLabel[m.kind]}</span>
              <span className={`block text-sm ${m.change === 'BETTER' ? 'text-accent-text' : 'text-soft'}`}>{changeText(m)}</span>
            </span>
            <span className="flex items-center gap-2 font-display text-xl font-semibold tabular-nums">
              <span className="sr-only">Before:</span><span className="text-soft">{metricValue(m.kind, m.before)}</span>
              <ArrowRight size={16} aria-hidden className="text-soft" />
              <span className="sr-only">Today:</span><span>{metricValue(m.kind, m.now)}</span>
            </span>
          </li>
        ))}
      </ul>
      {c.metrics.some((m) => m.kind === 'STRENGTH') && (
        <p className="m-0 text-sm text-soft">Strength is the estimated most you could lift once. Changes under 4% count as the same, because it moves that much from day to day.</p>
      )}
      {steps.length > 0 && (
        <section className="flex flex-col gap-2">
          <h3 className="m-0 text-[15px] font-semibold">Next time, any one of these is progress</h3>
          <ul className="m-0 flex list-none flex-col gap-1.5 p-0 text-[15px]">
            {steps.map((s) => (
              <li key={s.label} className="flex justify-between gap-3"><span className="text-soft">{s.label}</span><span className="text-right font-semibold">{s.value}</span></li>
            ))}
          </ul>
        </section>
      )}
    </Sheet>
  )
}
