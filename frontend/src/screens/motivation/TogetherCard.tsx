import { useEffect, useState } from 'react'
import { isoDate } from '../../lib/dates'
import { dashboard, feedDay, feedLine, type Dashboard } from '../../lib/motivation'

const winIcon = { SESSION: '✓', BEST: '★', WEEK_DONE: '◎', STREAK: '↑' } as const

/** Today tab: the household's week, completion only (never body data), and a feed of wins. No pokes. */
export function TogetherCard() {
  const [data, setData] = useState<Dashboard | null>(null)

  useEffect(() => { dashboard().then(setData).catch(() => setData(null)) }, [])

  if (!data || data.members.length < 2) return null
  const today = isoDate()
  const goalPct = data.goal.target > 0 ? Math.min(100, Math.round((data.goal.done / data.goal.target) * 100)) : 0

  return (
    <div className="card">
      <h2>This week together</h2>
      {data.goal.target > 0 && (
        <div className="meter">
          <div className="row spread small">
            <span>Shared goal: {data.goal.target} sessions</span>
            <span>{data.goal.done} of {data.goal.target}</span>
          </div>
          <div className="bar" role="progressbar" aria-valuenow={data.goal.done} aria-valuemin={0} aria-valuemax={data.goal.target}>
            <span style={{ width: `${goalPct}%` }} />
          </div>
        </div>
      )}
      <div className="stats">
        {data.members.map((m) => (
          <div key={m.id} className="stat">
            <span>{m.me ? 'You' : m.name}</span>
            <b>{m.sessionsDone}{m.sessionsPlanned ? ` / ${m.sessionsPlanned}` : ''} sessions</b>
            <span>
              Warm-ups {m.warmupsDone}
              {m.cardioPlanned > 0 ? ` · cardio ${m.cardioDone}/${m.cardioPlanned}` : ''}
            </span>
            {(m.weekStreak > 1 || m.checkinStreak > 2) && (
              <span>
                {m.weekStreak > 1 ? `${m.weekStreak} full weeks in a row` : ''}
                {m.weekStreak > 1 && m.checkinStreak > 2 ? ' · ' : ''}
                {m.checkinStreak > 2 ? `${m.checkinStreak}-day check-in streak` : ''}
              </span>
            )}
          </div>
        ))}
      </div>
      {data.feed.length > 0 ? (
        <ul className="feed">
          {data.feed.slice(0, 8).map((f, i) => (
            <li key={i} className={`win-${f.kind}`}>
              <span aria-hidden="true" className="icon">{winIcon[f.kind]}</span>
              <span>{feedLine(f)}</span>
              <span className="muted small">{feedDay(f.date, today)}</span>
            </li>
          ))}
        </ul>
      ) : <p className="small muted">Finished sessions and new bests show up here.</p>}
    </div>
  )
}
