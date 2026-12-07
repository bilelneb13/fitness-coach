import { useCallback, useEffect, useState } from 'react'
import { progress, signed, type Lift, type Progress } from '../../lib/progress'
import { parseNumber, slotLabel } from '../../lib/format'
import { LineChart } from './LineChart'
import { WeeklyCheckin } from './WeeklyCheckin'

// Chart inks, validated for the dark card surface (lightness band, colorblind separation, contrast).
const SERIES_1 = '#10b981'
const RAW = '#64748b'

const RANGES = [30, 90, 180] as const

export function ProgressTab() {
  const [days, setDays] = useState<number>(90)
  const [data, setData] = useState<Progress | null>(null)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(async () => {
    try {
      setData(await progress.get(days))
      setError(null)
    } catch {
      setError('Could not load your progress')
    }
  }, [days])

  useEffect(() => {
    load()
  }, [load])

  return (
    <section>
      <WeeklyCheckin onChanged={load} />
      <div className="segmented" role="tablist" aria-label="Range">
        {RANGES.map((r) => (
          <button key={r} role="tab" aria-selected={days === r} className={days === r ? 'active' : ''} onClick={() => setDays(r)}>
            {r} days
          </button>
        ))}
      </div>
      {error && <p className="error">{error}</p>}
      {data && (
        <>
          <WeightCard data={data} />
          <MeasurementCard data={data} />
          <StrengthCard data={data} onChanged={load} />
          <SleepCard data={data} />
          <SlotCard data={data} />
        </>
      )}
    </section>
  )
}

function WeightCard({ data }: { data: Progress }) {
  const w = data.weight
  const fatLoss = data.goal === 'FAT_LOSS'
  const aim = fatLoss
    ? `Aim: about ${signed(w.band.aimPct)}% a week (on track between ${signed(w.band.maxPct)}% and ${signed(w.band.minPct)}%).`
    : data.goal === 'MUSCLE_GAIN'
      ? `Aim: ${signed(w.band.minPct)}% to ${signed(w.band.maxPct)}% a week.`
      : 'Aim: steady weight. Waist and strength tell the story.'
  return (
    <div className="card">
      <h2>Weight</h2>
      {w.points.length === 0 ? (
        <p className="muted">No weigh-ins yet. Log them on the Today tab; skipping days is fine.</p>
      ) : (
        <>
          <div className="stats">
            <div className="stat"><b>{w.latestTrendKg} kg</b><span>trend weight</span></div>
            <div className="stat">
              <b>{w.weeklyChangeKg != null ? `${signed(w.weeklyChangeKg)} kg` : '–'}</b>
              <span>{w.weeklyChangePct != null ? `${signed(w.weeklyChangePct)}% a week` : `per week (needs 4 weigh-ins in 14 days, ${w.weighInsLast14Days} so far)`}</span>
            </div>
          </div>
          <LineChart
            ariaLabel="Weight: daily weigh-ins and smoothed trend"
            unit="kg"
            series={[
              { key: 'raw', label: 'Weigh-in', color: RAW, kind: 'dots', points: w.points.map((p) => ({ date: p.date, value: p.weightKg })) },
              { key: 'trend', label: 'Trend', color: SERIES_1, kind: 'line', points: w.points.map((p) => ({ date: p.date, value: p.trendKg })) },
            ]}
          />
          <p className="muted small">{aim} The trend smooths out water and salt, so read it rather than single days.</p>
        </>
      )}
    </div>
  )
}

function MeasurementCard({ data }: { data: Progress }) {
  const { waist, hips } = data
  if (waist.points.length === 0 && hips.points.length === 0) {
    return (
      <div className="card">
        <h2>Waist</h2>
        <p className="muted">Measure your waist once a week (same day, morning, at the navel) and log it on the Today tab.</p>
      </div>
    )
  }
  const series = [
    { key: 'waist', label: 'Waist', color: SERIES_1, kind: 'line' as const, points: waist.points },
    ...(hips.points.length > 0 ? [{ key: 'hips', label: 'Hips', color: SERIES_1, kind: 'line' as const, points: hips.points }] : []),
  ].filter((s) => s.points.length > 0)
  return (
    <div className="card">
      <h2>{hips.points.length > 0 ? 'Waist and hips' : 'Waist'}</h2>
      <div className="stats">
        {waist.latestCm != null && (
          <div className="stat"><b>{waist.latestCm} cm</b><span>waist{waist.change4wCm != null ? `, ${signed(waist.change4wCm, 1)} cm in 4 weeks` : ''}</span></div>
        )}
        {hips.latestCm != null && (
          <div className="stat"><b>{hips.latestCm} cm</b><span>hips{hips.change4wCm != null ? `, ${signed(hips.change4wCm, 1)} cm in 4 weeks` : ''}</span></div>
        )}
      </div>
      {series.map((x) => (
        <div key={x.key}>
          {series.length > 1 && <p className="muted small">{x.label}</p>}
          <LineChart ariaLabel={`${x.label} over time`} unit="cm" series={[{ ...x, color: SERIES_1 }]} height={100} />
        </div>
      ))}
      {data.goal === 'RECOMP' && <p className="muted small">On a recomp the waist is the main signal: down or steady while lifts go up means it's working.</p>}
    </div>
  )
}

function StrengthCard({ data, onChanged }: { data: Progress; onChanged: () => void }) {
  return (
    <div className="card">
      <h2>Strength</h2>
      {data.lifts.length === 0 && <p className="muted">Your main lifts show here once you've logged a few sessions.</p>}
      {data.lifts.map((l) => <LiftRow key={l.exerciseId} lift={l} onChanged={onChanged} />)}
      {data.lifts.length > 0 && (
        <p className="muted small">Estimated one-rep max from your best set each session (sets of 12 reps or fewer).</p>
      )}
    </div>
  )
}

function LiftRow({ lift, onChanged }: { lift: Lift; onChanged: () => void }) {
  const [editing, setEditing] = useState(false)
  const [value, setValue] = useState(lift.referenceKg != null ? String(lift.referenceKg) : '')
  const [error, setError] = useState<string | null>(null)

  const save = async (v: number | null) => {
    setError(null)
    try {
      await progress.setReference(lift.exerciseId, v)
      setEditing(false)
      onChanged()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save')
    }
  }

  const arrow = lift.direction === 'UP' ? '↑' : lift.direction === 'DOWN' ? '↓' : lift.direction === 'HOLDING' ? '→' : ''
  return (
    <div className="lift">
      <div className="row spread">
        <strong>{lift.name}</strong>
        <span className={`small dir-${lift.direction}`}>
          {lift.recentBestKg != null ? `${lift.recentBestKg} kg ` : ''}
          {arrow} {lift.change4wPct != null ? `${signed(lift.change4wPct, 1)}% in 4 weeks` : ''}
        </span>
      </div>
      {lift.backToReference && <p className="small dir-UP">Back to your pre-break best.</p>}
      {lift.points.length > 1 && (
        <LineChart
          ariaLabel={`${lift.name}: estimated one-rep max per session`}
          unit="kg"
          height={100}
          series={[{ key: 'e1rm', label: 'Estimated 1RM', color: SERIES_1, kind: 'line', points: lift.points.map((p) => ({ date: p.date, value: p.e1rmKg })) }]}
          reference={lift.referenceKg != null ? { value: lift.referenceKg, label: 'before the break' } : undefined}
        />
      )}
      {editing ? (
        <div className="row logrow">
          <label>
            Best before the break (est. 1RM, kg)
            <input inputMode="decimal" value={value} onChange={(e) => setValue(e.target.value)} />
          </label>
          <button className="primary" onClick={() => save(parseNumber(value))} disabled={parseNumber(value) == null}>Save</button>
          {lift.referenceKg != null && <button onClick={() => save(null)}>Clear</button>}
        </div>
      ) : (
        <button className="link left small" onClick={() => setEditing(true)}>
          {lift.referenceKg != null ? `Best before the break: ${lift.referenceKg} kg (edit)` : 'Add your best before the break'}
        </button>
      )}
      {error && <p className="error small">{error}</p>}
    </div>
  )
}

function SleepCard({ data }: { data: Progress }) {
  const s = data.sleep
  const hours = s.nights.filter((n) => n.hours != null).map((n) => ({ date: n.date, value: n.hours as number }))
  return (
    <div className="card">
      <h2>Sleep</h2>
      {s.nights.length === 0 ? (
        <p className="muted">Log last night's sleep in the morning check-in on the Today tab.</p>
      ) : (
        <>
          <div className="stats">
            <div className="stat"><b>{s.avgHours7 ?? '–'} h</b><span>average, last 7 nights{s.avgHoursPrevious7 != null ? ` (${s.avgHoursPrevious7} h the week before)` : ''}</span></div>
            <div className="stat"><b>{s.avgQuality7 ?? '–'} / 5</b><span>quality</span></div>
            <div className="stat"><b>{s.poorNights7}</b><span>poor nights this week</span></div>
          </div>
          {hours.length > 1 && <LineChart ariaLabel="Hours slept per night" unit="h" height={120} series={[{ key: 'h', label: 'Hours', color: SERIES_1, kind: 'line', points: hours }]} reference={{ value: 7, label: '7 h' }} />}
          <p className="muted small">Aim for 7–9 hours. With 2 or more poor nights in a week the coach won't propose a calorie cut.</p>
        </>
      )}
    </div>
  )
}

function SlotCard({ data }: { data: Progress }) {
  const s = data.slots
  return (
    <div className="card">
      <h2>Best training time</h2>
      {!s.enoughData ? (
        <p className="muted">
          Needs at least 3 sessions in two different time slots to compare. {s.slots.length === 1 ? `So far all your sessions are ${slotLabel[s.slots[0].slot].toLowerCase()}.` : ''}
        </p>
      ) : s.best ? (
        <p><strong>{slotLabel[s.best]}</strong> gives your strongest sessions, about {s.differencePct}% above your next best slot.</p>
      ) : (
        <p>No clear difference between your slots ({s.differencePct}%). Keep the one that fits your day best: the habit matters more.</p>
      )}
      {s.slots.length > 0 && (
        <ul className="entries">
          {s.slots.map((x) => (
            <li key={x.slot} className="slotrow">
              <span>{slotLabel[x.slot]}</span>
              <span>{signed(x.scorePct, 1)}% vs your trend</span>
              <span className="muted">{x.sessions} {x.sessions === 1 ? "session" : "sessions"}</span>
            </li>
          ))}
        </ul>
      )}
      <p className="muted small">Each session is compared with your own strength trend, so getting stronger over time doesn't favour one slot.</p>
    </div>
  )
}
