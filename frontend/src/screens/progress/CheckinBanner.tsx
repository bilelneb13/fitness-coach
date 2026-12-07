import { useEffect, useState } from 'react'
import { progress, type CoachSummary } from '../../lib/progress'

/** On the Today tab: points to the weekly check-in on Sundays and Mondays, or when a proposal waits for a tap. */
export function CheckinBanner({ onOpen }: { onOpen: () => void }) {
  const [summary, setSummary] = useState<CoachSummary | null>(null)

  useEffect(() => {
    progress.summary().then(setSummary).catch(() => setSummary(null))
  }, [])

  if (!summary) return null
  const day = new Date().getDay() // 0 Sunday, 1 Monday
  const fresh = (day === 0 || day === 1) && !summary.noteWritten
  if (summary.pendingProposals === 0 && !fresh) return null

  return (
    <div className="card checkin-banner">
      <div className="row spread">
        <div>
          <strong>Weekly check-in</strong>
          <p className="muted small">
            {summary.pendingProposals > 0
              ? `${summary.pendingProposals === 1 ? 'One change' : `${summary.pendingProposals} changes`} to accept or decline.`
              : 'Your week in numbers, and a note from the coach.'}
          </p>
        </div>
        <button className="primary" onClick={onOpen}>Open</button>
      </div>
    </div>
  )
}
