import { useEffect, useState } from 'react'
import { training, type Program, type SessionSummary, type TimeSlot, type TrainingToday } from '../../lib/training'
import { slotLabel } from '../../lib/format'
import { dayLabel } from '../../lib/dates'
import { ChevronRight, Trash2 } from 'lucide-react'
import { ConfirmSheet } from '../../components/ui/ConfirmSheet'
import { ProposalList } from './ProposalList'

interface Props {
  today: TrainingToday
  onStarted: (sessionId: string) => void
  /** Opens a past workout. */
  onOpen: (sessionId: string) => void
  onSetup: () => void
  onEdit: (p: Program) => void
  onChanged: () => void
}

export function TrainingHome({ today, onStarted, onOpen, onSetup, onEdit, onChanged }: Props) {
  const [dayId, setDayId] = useState(today.nextDayId ?? '')
  const [slot, setSlot] = useState<TimeSlot>(today.defaultTimeSlot)
  const [program, setProgram] = useState<Program | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [deleting, setDeleting] = useState<SessionSummary | null>(null)
  const [deleteError, setDeleteError] = useState<string | null>(null)

  useEffect(() => {
    setDayId(today.nextDayId ?? '')
    if (today.program) training.activeProgram().then(setProgram)
  }, [today])

  const start = async (togetherId?: string) => {
    setError(null)
    try {
      const s = await training.startSession({ programDayId: dayId || null, timeSlot: slot, togetherId })
      onStarted(s.id)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not start')
    }
  }

  const remove = async (s: SessionSummary) => {
    setDeleteError(null)
    try {
      await training.discard(s.id)
      setDeleting(null)
      onChanged()
    } catch (e) {
      setDeleteError(e instanceof Error ? e.message : 'Could not delete the workout')
    }
  }

  if (!today.program) {
    return (
      <section>
        <div className="card">
          <h2>Set up your training</h2>
          <p className="muted">Import the program you already follow, or start from a template you can edit.</p>
          <button className="primary" onClick={onSetup}>Choose a program</button>
        </div>
      </section>
    )
  }

  return (
    <section>
      {today.nudges.map((n) => <p key={n} className="card nudge">{n}</p>)}

      {today.togetherInvites.map((inv) => (
        <div key={inv.togetherId} className="card together">
          <p><strong>{inv.partnerName}</strong> is training now{inv.dayName ? ` (${inv.dayName})` : ''}. Join for a shared warm-up and finisher?</p>
          <button className="primary" onClick={() => start(inv.togetherId)}>Join with my {today.days.find((d) => d.id === dayId)?.name ?? 'session'}</button>
        </div>
      ))}

      <div className="card">
        <div className="row spread">
          <h2>Train</h2>
          <span className="muted small">{today.sessionsThisWeek} this week</span>
        </div>
        <label>
          Day
          <select value={dayId} onChange={(e) => setDayId(e.target.value)}>
            {today.days.map((d) => (
              <option key={d.id} value={d.id}>
                {d.name}{d.id === today.nextDayId ? ' (next)' : ''}{d.cardioFinisher ? ' · cardio finisher' : ''}
              </option>
            ))}
            <option value="">Free session (no program day)</option>
          </select>
        </label>
        <div className="segmented" role="group" aria-label="Time slot">
          {(Object.keys(slotLabel) as TimeSlot[]).map((k) => (
            <button key={k} className={slot === k ? 'active' : ''} onClick={() => setSlot(k)}>{slotLabel[k]}</button>
          ))}
        </div>
        <button className="primary big" onClick={() => start()}>Start session</button>
        {error && <p className="error">{error}</p>}
      </div>

      {program && (
        <div className="card">
          <div className="row spread">
            <h2>{program.name}</h2>
            <span className="row">
              <button className="link" onClick={() => onEdit(program)}>Edit</button>
              <button className="link" onClick={onSetup}>Change</button>
            </span>
          </div>
          <ProposalList program={program} onChanged={() => { onChanged() }} />
          <details>
            <summary className="muted small">Weekly sets per muscle</summary>
            <ul className="volume">
              {Object.entries(program.weeklySets).map(([m, v]) => <li key={m}><span>{m}</span><span>{v}</span></li>)}
            </ul>
            <p className="muted small">One rotation of your days counted as a week; secondary work counts half.</p>
          </details>
        </div>
      )}

      {today.recent.length > 0 && (
        <div className="card">
          <div className="row spread">
            <h2>Recent</h2>
            <span className="muted small">Deleting is in beta</span>
          </div>
          <ul className="m-0 flex list-none flex-col p-0">
            {today.recent.map((s) => (
              <li key={s.id} className="flex items-center gap-1 border-0 border-b border-rule last:border-b-0">
                <button type="button" onClick={() => onOpen(s.id)} className="flex min-h-15 min-w-0 flex-1 items-center gap-2 border-0 bg-transparent px-0 py-2 text-left">
                  <span className="min-w-0 flex-1">
                    <span className="block font-semibold">{s.dayName}{s.together ? ', together' : ''}</span>
                    <span className="block text-sm text-soft">{dayLabel(s.date)}, {s.setCount} {s.setCount === 1 ? 'set' : 'sets'}</span>
                  </span>
                  <ChevronRight size={18} aria-hidden className="shrink-0 text-soft" />
                </button>
                <button type="button" aria-label={`Delete ${s.dayName}, ${dayLabel(s.date)}`} onClick={() => { setDeleteError(null); setDeleting(s) }}
                  className="grid size-11 shrink-0 place-items-center rounded-full border-0 bg-transparent p-0 text-soft">
                  <Trash2 size={18} aria-hidden />
                </button>
              </li>
            ))}
          </ul>
        </div>
      )}
      {deleting && (
        <ConfirmSheet title={`Delete ${deleting.dayName}?`} action="Delete workout" error={deleteError}
          text={`${dayLabel(deleting.date)}, ${deleting.setCount === 1 ? '1 set' : `${deleting.setCount} sets`}. Its sets also disappear from your progress and comparisons. This can't be undone.`}
          onConfirm={() => remove(deleting)} onClose={() => setDeleting(null)} />
      )}
    </section>
  )
}
