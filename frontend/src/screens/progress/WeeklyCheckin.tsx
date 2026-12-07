import { useCallback, useEffect, useState } from 'react'
import { progress, signed, weekRange, type CheckinWeek, type CoachProposal } from '../../lib/progress'

const verdictClass: Record<string, string> = { ON_TRACK: 'dir-UP', TOO_SLOW: 'dir-DOWN', TOO_FAST: 'dir-DOWN', NOT_ENOUGH_DATA: 'muted' }

/** The Sunday check-in: the week's numbers, the coach's note, and proposals that change nothing until accepted. */
export function WeeklyCheckin({ onChanged }: { onChanged?: () => void }) {
  const [week, setWeek] = useState<CheckinWeek | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [writing, setWriting] = useState(false)
  const [message, setMessage] = useState<string | null>(null)

  const load = useCallback(async () => {
    try {
      setWeek(await progress.checkin())
    } catch {
      setError('Could not load the weekly check-in')
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  if (error) return <p className="error">{error}</p>
  if (!week) return null

  const writeNote = async () => {
    setWriting(true)
    try {
      const note = await progress.note()
      setWeek((w) => (w ? { ...w, note } : w))
    } catch (e) {
      setMessage(e instanceof Error ? e.message : 'Could not write the note')
    } finally {
      setWriting(false)
    }
  }

  const decide = async (p: CoachProposal, accept: boolean) => {
    setMessage(null)
    try {
      const d = await (accept ? progress.accept(p.id) : progress.reject(p.id))
      setMessage(d.message)
      await load()
      if (accept) onChanged?.()
    } catch (e) {
      setMessage(e instanceof Error ? e.message : 'Could not save')
      await load()
    }
  }

  const s = week.stats
  const a = s.adherence
  const pending = week.proposals.filter((p) => p.status === 'PENDING')
  const decided = week.proposals.filter((p) => p.status !== 'PENDING')

  return (
    <div className="card">
      <div className="row spread">
        <h2>Weekly check-in</h2>
        <span className="muted small">{weekRange(week.weekStart, week.weekEnd)}</span>
      </div>
      <p className={verdictClass[week.verdict]}><strong>{week.headline}</strong></p>

      <div className="stats">
        <div className="stat">
          <b>{a.sessionsDone}{a.sessionsPlanned != null ? ` / ${a.sessionsPlanned}` : ''}</b>
          <span>sessions</span>
        </div>
        {s.weight.trendKg != null && (
          <div className="stat">
            <b>{s.weight.trendKg} kg</b>
            <span>trend{s.weight.weeklyChangePct != null ? `, ${signed(s.weight.weeklyChangePct)}%/week` : ''}</span>
          </div>
        )}
        {s.waistChange4wCm != null && (
          <div className="stat">
            <b>{signed(s.waistChange4wCm, 1)} cm</b>
            <span>waist, 4 weeks</span>
          </div>
        )}
        {a.mealsPlanned > 0 && (
          <div className="stat">
            <b>{a.mealsOnPlan} / {a.mealsPlanned}</b>
            <span>meals on plan</span>
          </div>
        )}
        {a.sessionsDone > 0 && (
          <div className="stat">
            <b>{a.mobilityDone} / {a.sessionsDone}</b>
            <span>warm-ups</span>
          </div>
        )}
        {a.cardioPlanned > 0 && (
          <div className="stat">
            <b>{a.cardioDone} / {a.cardioPlanned}</b>
            <span>cardio finishers</span>
          </div>
        )}
        {s.sleep.nightsLogged > 0 && (
          <div className="stat">
            <b>{s.sleep.avgHours ?? '–'} h</b>
            <span>sleep{s.sleep.poorNights > 0 ? `, ${s.sleep.poorNights} poor` : ''}</span>
          </div>
        )}
        {a.avgSteps != null && (
          <div className="stat">
            <b>{a.avgSteps.toLocaleString('en-GB')}</b>
            <span>steps a day (goal {a.stepTarget.toLocaleString('en-GB')})</span>
          </div>
        )}
        {a.takesCreatine && (
          <div className="stat">
            <b>{a.creatineDays} / 7</b>
            <span>creatine days</span>
          </div>
        )}
      </div>

      {s.lifts.some((l) => l.direction !== 'UNKNOWN') && (
        <p className="small">
          {s.lifts.filter((l) => l.direction !== 'UNKNOWN').map((l, i) => (
            <span key={l.name}>
              {i > 0 && ' · '}
              {l.name} <span className={`dir-${l.direction}`}>{l.direction === 'UP' ? '↑' : l.direction === 'DOWN' ? '↓' : '→'}</span>
            </span>
          ))}
        </p>
      )}

      {week.note ? (
        <p className="note">{week.note.message}</p>
      ) : (
        <button className="link left" onClick={writeNote} disabled={writing}>
          {writing ? 'Writing…' : "Get the coach's note"}
        </button>
      )}

      {week.notes.filter((n) => !week.note?.message.includes(n)).map((n) => <p key={n} className="muted small">{n}</p>)}

      {pending.length > 0 && (
        <div className="stack">
          <p className="muted small">Nothing changes unless you accept.</p>
          {pending.map((p) => (
            <div key={p.id} className="proposal">
              <strong>{p.title}</strong>
              <p className="muted small">{p.rationale}</p>
              <div className="row">
                <button className="primary" onClick={() => decide(p, true)}>Accept</button>
                <button onClick={() => decide(p, false)}>No thanks</button>
              </div>
            </div>
          ))}
        </div>
      )}
      {decided.map((p) => (
        <p key={p.id} className="muted small">{p.status === 'ACCEPTED' ? '✓ Accepted' : '✗ Declined'}: {p.title}</p>
      ))}
      {message && <p className="small">{message}</p>}
    </div>
  )
}
