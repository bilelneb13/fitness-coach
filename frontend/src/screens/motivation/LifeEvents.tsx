import { useEffect, useState } from 'react'
import { isoDate } from '../../lib/dates'
import {
  lifeEvents, lifeEventTitle, shortDate,
  type LifeEvent, type LifeEventKind, type LifeOptions, type StartLifeEvent,
} from '../../lib/motivation'

const kindLabel: Record<LifeEventKind, string> = { INJURY: 'Something hurts', ILLNESS: "I'm ill", TRAVEL: "I'm away or busy" }

/** Today tab: what's going on now (injury, illness, travel) and a way to report something new. */
export function LifeEventsCard({ compact = false }: { compact?: boolean }) {
  const [active, setActive] = useState<LifeEvent[]>([])
  const [open, setOpen] = useState<LifeEventKind | null>(null)
  const [message, setMessage] = useState<string | null>(null)

  const load = () => lifeEvents.active().then(setActive).catch(() => setActive([]))
  useEffect(() => { load() }, [])

  const ended = (text: string) => { setMessage(text); load() }

  if (compact) {
    // Train tab: only the active events, so the swaps are right where the lifting happens.
    return <>{active.map((e) => <ActiveEvent key={e.id} event={e} compact onChange={load} onEnded={ended} />)}</>
  }

  return (
    <>
      {active.map((e) => <ActiveEvent key={e.id} event={e} onChange={load} onEnded={ended} />)}
      {message && <div className="card"><p className="small">{message}</p></div>}
      <div className="card">
        <div className="row spread wrap">
          <strong>Something came up?</strong>
          <div className="row wrap">
            {(['INJURY', 'ILLNESS', 'TRAVEL'] as LifeEventKind[]).map((k) => (
              <button key={k} className="chip" onClick={() => { setMessage(null); setOpen(k) }}>{kindLabel[k]}</button>
            ))}
          </div>
        </div>
      </div>
      {open && <LifeEventSheet kind={open} onClose={() => setOpen(null)} onStarted={() => { setOpen(null); load() }} />}
    </>
  )
}

function ActiveEvent({ event, compact, onChange, onEnded }: {
  event: LifeEvent; compact?: boolean; onChange: () => void; onEnded: (msg: string) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [expanded, setExpanded] = useState(!compact)

  const act = async (fn: () => Promise<void>) => {
    setBusy(true); setError(null)
    try { await fn() } catch (e) { setError(e instanceof Error ? e.message : 'Something went wrong') } finally { setBusy(false) }
  }

  const endLabel = event.kind === 'TRAVEL' ? "I'm back" : event.kind === 'ILLNESS' ? "I'm better" : 'It doesn’t hurt any more'

  return (
    <div className={event.seeProfessional ? 'card life danger' : 'card life'}>
      <div className="row spread">
        <div>
          <strong>{lifeEventTitle(event)}</strong>
          <p className="small muted">Since {shortDate(event.startedOn)}</p>
        </div>
        {compact && <button className="link" onClick={() => setExpanded(!expanded)}>{expanded ? 'Hide' : 'Show plan'}</button>}
      </div>
      {event.seeProfessional && (
        <p className="small danger-text">
          See a doctor or physio about this: {event.redFlags.join(', ').toLowerCase()}.
        </p>
      )}
      {expanded && <EventPlan event={event} />}
      <div className="row wrap">
        {event.canEatAtMaintenance && event.id && (
          <button disabled={busy} onClick={() => act(async () => { await lifeEvents.maintenance(event.id!); onChange() })}>
            Eat at maintenance while ill
          </button>
        )}
        {event.eatingAtMaintenance && <span className="badge">Eating at maintenance</span>}
        {event.id && (
          <button disabled={busy} onClick={() => act(async () => { onEnded((await lifeEvents.end(event.id!)).message) })}>
            {endLabel}
          </button>
        )}
      </div>
      {error && <p className="error small">{error}</p>}
    </div>
  )
}

function EventPlan({ event }: { event: LifeEvent }) {
  return (
    <div className="stack">
      {event.coachNote && <p className="note small">{event.coachNote}</p>}
      {event.affected.length > 0 && (
        <ul className="drills">
          {event.affected.map((a) => (
            <li key={a.exerciseId} className="small">
              <span><strong>{a.exerciseName}</strong></span>
              <span className="muted">
                {event.seeProfessional ? 'Leave out for now'
                  : a.swaps.length > 0 ? `Swap for ${a.swaps.join(' or ')}, or go lighter` : 'Go lighter, or leave out if it hurts'}
              </span>
            </li>
          ))}
        </ul>
      )}
      <ul className="plan small">
        {event.plan.map((p) => <li key={p}>{p}</li>)}
      </ul>
      <p className="small muted">The coach gives general guidance, not medical advice.</p>
    </div>
  )
}

function LifeEventSheet({ kind, onClose, onStarted }: { kind: LifeEventKind; onClose: () => void; onStarted: () => void }) {
  const [options, setOptions] = useState<LifeOptions | null>(null)
  const [area, setArea] = useState('')
  const [pain, setPain] = useState(3)
  const [painType, setPainType] = useState<'SHARP' | 'DULL'>('DULL')
  const [answers, setAnswers] = useState<string[]>([])
  const [until, setUntil] = useState(() => { const d = new Date(); d.setDate(d.getDate() + 6); return isoDate(d) })
  const [gym, setGym] = useState('HOTEL')
  const [note, setNote] = useState('')
  const [preview, setPreview] = useState<LifeEvent | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => { lifeEvents.options().then(setOptions).catch(() => setError('Could not load the questions')) }, [])

  const body = (): StartLifeEvent => kind === 'INJURY'
    ? { kind, area, pain, painType, answers, note: note || undefined }
    : kind === 'ILLNESS' ? { kind, answers, note: note || undefined } : { kind, until, gym, note: note || undefined }

  const run = async (fn: () => Promise<void>) => {
    setBusy(true); setError(null)
    try { await fn() } catch (e) { setError(e instanceof Error ? e.message : 'Something went wrong') } finally { setBusy(false) }
  }

  const toggle = (k: string) => { setPreview(null); setAnswers(answers.includes(k) ? answers.filter((a) => a !== k) : [...answers, k]) }
  const checks = kind === 'INJURY' ? options?.injuryAnswers : options?.illnessAnswers

  return (
    <div className="sheet" role="dialog" aria-label={kindLabel[kind]}>
      <div className="sheet-body card">
        <div className="row spread">
          <h2>{kindLabel[kind]}</h2>
          <button className="link" onClick={onClose}>Close</button>
        </div>
        {!options ? <p className="muted small">Loading…</p> : (
          <>
            {kind === 'INJURY' && (
              <>
                <label>
                  Where
                  <select value={area} onChange={(e) => { setArea(e.target.value); setPreview(null) }}>
                    <option value="">Pick an area</option>
                    {options.areas.map((a) => <option key={a.key} value={a.key}>{a.label}</option>)}
                  </select>
                </label>
                <label>
                  How much does it hurt: {pain}/10
                  <input type="range" min={0} max={10} value={pain} onChange={(e) => { setPain(Number(e.target.value)); setPreview(null) }} />
                </label>
                <div className="segmented" role="group" aria-label="Kind of pain">
                  <button type="button" className={painType === 'DULL' ? 'active' : ''} onClick={() => { setPainType('DULL'); setPreview(null) }}>Dull or achy</button>
                  <button type="button" className={painType === 'SHARP' ? 'active' : ''} onClick={() => { setPainType('SHARP'); setPreview(null) }}>Sharp or stabbing</button>
                </div>
              </>
            )}
            {kind === 'TRAVEL' && (
              <>
                <label>Last day<input type="date" value={until} min={isoDate()} onChange={(e) => setUntil(e.target.value)} /></label>
                <div className="stack">
                  {options.gyms.map((g) => (
                    <label key={g.key} className="check">
                      <input type="radio" name="gym" checked={gym === g.key} onChange={() => setGym(g.key)} />{g.label}
                    </label>
                  ))}
                </div>
              </>
            )}
            {checks && (
              <fieldset>
                <legend className="small muted">{kind === 'INJURY' ? 'Any of these?' : 'What do you have?'}</legend>
                {checks.map((a) => (
                  <label key={a.key} className="check small">
                    <input type="checkbox" checked={answers.includes(a.key)} onChange={() => toggle(a.key)} />{a.label}
                  </label>
                ))}
              </fieldset>
            )}
            <label>In your own words (optional)<textarea rows={2} maxLength={500} value={note} onChange={(e) => setNote(e.target.value)} /></label>

            {kind === 'INJURY' && !preview && (
              <button className="primary" disabled={!area || busy} onClick={() => run(async () => setPreview(await lifeEvents.preview(body())))}>
                See the plan
              </button>
            )}
            {kind === 'INJURY' && preview && (
              <div className="preview stack">
                {preview.seeProfessional && (
                  <p className="danger-text"><strong>See a doctor or physio.</strong> {preview.redFlags.join(', ')}.</p>
                )}
                <EventPlan event={preview} />
              </div>
            )}
            {(kind !== 'INJURY' || preview) && (
              <button className="primary" disabled={busy} onClick={() => run(async () => { await lifeEvents.start(body()); onStarted() })}>
                {kind === 'INJURY' ? 'Start this plan' : kind === 'ILLNESS' ? 'Pause training and show the plan' : 'Switch to the reduced plan'}
              </button>
            )}
          </>
        )}
        {error && <p className="error small">{error}</p>}
      </div>
    </div>
  )
}
