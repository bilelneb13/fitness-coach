import { useEffect, useRef, useState } from 'react'
import { training, type Checkin } from '../../lib/training'
import { isoDate } from '../../lib/dates'
import { parseNumber } from '../../lib/format'

/** The one-tap morning check-in: sleep, plus steps and supplement check-offs for the day. Private. */
export function CheckinCard() {
  const date = isoDate()
  const [c, setC] = useState<Checkin | null>(null)
  const [hours, setHours] = useState('')
  const [steps, setSteps] = useState('')
  const [error, setError] = useState<string | null>(null)
  // Taps can arrive faster than the server answers: keep the latest state and send saves one at a time.
  const latest = useRef<Checkin | null>(null)
  const queue = useRef<Promise<unknown>>(Promise.resolve())

  useEffect(() => {
    training.checkin(date).then((v) => {
      setC(v)
      latest.current = v
      setHours(v.sleepHours != null ? String(v.sleepHours) : '')
      setSteps(v.steps != null ? String(v.steps) : '')
    }).catch(() => setError('Could not load the check-in'))
  }, [date])

  if (!c) return error ? <p className="error">{error}</p> : null

  const save = (patch: Partial<Checkin>) => {
    const next = { ...(latest.current ?? c), ...patch }
    latest.current = next
    setC(next)
    queue.current = queue.current.then(async () => {
      const current = latest.current!
      try {
        const saved = await training.saveCheckin(date, {
          sleepHours: current.sleepHours, sleepQuality: current.sleepQuality, steps: current.steps,
          creatine: current.creatine, caffeineAt: current.caffeineAt,
        })
        // Only take the server's answer if nothing changed meanwhile (it carries the streak and warnings).
        if (latest.current === current) {
          latest.current = saved
          setC(saved)
        }
        setError(null)
      } catch (e) {
        setError(e instanceof Error ? e.message : 'Could not save')
      }
    })
  }

  const now = () => new Date().toTimeString().slice(0, 5)

  return (
    <div className="card">
      <h2>Morning check-in</h2>
      <div className="row">
        <label>
          Hours slept
          <input inputMode="decimal" value={hours} placeholder="7.5"
            onChange={(e) => setHours(e.target.value)}
            onBlur={() => save({ sleepHours: parseNumber(hours) })} />
        </label>
        <label>
          Steps today
          <input inputMode="numeric" value={steps} placeholder={`goal ${c.stepTarget.toLocaleString()}`}
            onChange={(e) => setSteps(e.target.value)}
            onBlur={() => save({ steps: parseNumber(steps) })} />
        </label>
      </div>
      <div>
        <span className="small muted">Sleep quality</span>
        <div className="segmented" role="group" aria-label="Sleep quality">
          {[1, 2, 3, 4, 5].map((q) => (
            <button key={q} type="button" className={c.sleepQuality === q ? 'active' : ''}
              onClick={() => save({ sleepQuality: c.sleepQuality === q ? null : q })}>{q}</button>
          ))}
        </div>
        <p className="muted small">1 is awful, 5 is great. Aim for 7–9 hours.</p>
      </div>
      <div className="row wrap">
        {c.takesCreatine && (
          <button type="button" className={c.creatine ? 'chip on' : 'chip'} onClick={() => save({ creatine: !c.creatine })}>
            {c.creatine ? '✓ ' : ''}Creatine 3–5 g{c.creatineStreak > 0 ? ` · ${c.creatineStreak} day streak` : ''}
          </button>
        )}
        {c.usesCaffeine && (
          c.caffeineAt ? (
            <button type="button" className="chip on" onClick={() => save({ caffeineAt: null })}>
              ✓ Caffeine at {c.caffeineAt.slice(0, 5)}
            </button>
          ) : (
            <button type="button" className="chip" onClick={() => save({ caffeineAt: now() })}>Caffeine (pre-workout)</button>
          )
        )}
      </div>
      {c.caffeineWarning && <p className="warn small">{c.caffeineWarning}</p>}
      {error && <p className="error small">{error}</p>}
    </div>
  )
}
