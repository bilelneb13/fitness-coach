import { useCallback, useEffect, useState } from 'react'
import { isoDate } from '../../lib/dates'
import {
  addDays, dayLabel, food, MEALS, mealLabel, mondayOf, percent, statusLabel,
  type CookMode, type CookSummary, type WeekView,
} from '../../lib/food'
import { parseNumber } from '../../lib/format'
import { CookForm } from './CookForm'

/** The household's week: who eats what, from which pot. Shared by both of you. */
export function WeekPlan() {
  const [start, setStart] = useState(mondayOf(isoDate()))
  const [week, setWeek] = useState<WeekView | null>(null)
  const [form, setForm] = useState<CookMode | null>(null)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(async () => {
    try {
      setWeek(await food.week(start))
      setError(null)
    } catch {
      setError('Could not load the plan')
    }
  }, [start])

  useEffect(() => { load() }, [load])

  if (error && !week) return <p className="error">{error}</p>
  if (!week) return <p className="muted">Loading…</p>

  const days = [0, 1, 2, 3, 4, 5, 6].map((n) => addDays(week.start, n))

  return (
    <>
      <div className="row spread">
        <button onClick={() => setStart(addDays(start, -7))} aria-label="Previous week">‹</button>
        <strong>Week of {dayLabel(week.start)}</strong>
        <button onClick={() => setStart(addDays(start, 7))} aria-label="Next week">›</button>
      </div>

      {form ? (
        <CookForm mode={form} members={week.members} weekStart={week.start} onCancel={() => setForm(null)}
          onDone={() => { setForm(null); load() }} />
      ) : (
        <div className="row">
          <button className="big" onClick={() => setForm('BATCH')}>Batch-cook lunches</button>
          <button className="big" onClick={() => setForm('TONIGHT')}>Cook tonight</button>
        </div>
      )}

      {days.map((d) => {
        const lines = week.portions.filter((p) => p.date === d)
        return (
          <div className="card" key={d}>
            <h2>{dayLabel(d)}</h2>
            {lines.length === 0 && <p className="small muted">Nothing planned.</p>}
            {MEALS.map((meal) => {
              const byMeal = lines.filter((p) => p.meal === meal)
              if (byMeal.length === 0) return null
              return (
                <div key={meal}>
                  <span className="small muted">{mealLabel[meal]}</span>
                  {byMeal.map((p) => (
                    <p key={p.id} className="small">
                      <strong>{p.memberName}</strong>: {p.recipeName} · {percent(p.share)}
                      {p.units != null ? ` (${p.units} ${p.unitName})` : ''} · {Math.round(p.planned.kcal)} kcal
                      {p.status !== 'PLANNED' && <span className="muted"> · {statusLabel[p.status].toLowerCase()}</span>}
                    </p>
                  ))}
                </div>
              )
            })}
          </div>
        )
      })}

      {week.cooks.length > 0 && (
        <div className="card">
          <h2>Pots this week</h2>
          {week.cooks.map((c) => <PotRow key={c.id} cook={c} onChanged={load} />)}
        </div>
      )}
      {error && <p className="error small">{error}</p>}
    </>
  )
}

function PotRow({ cook, onChanged }: { cook: CookSummary; onChanged: () => void }) {
  const [units, setUnits] = useState(cook.totalUnits != null ? String(cook.totalUnits) : '')
  const [unitName, setUnitName] = useState(cook.unitName ?? 'ladles')
  return (
    <div className="proposal">
      <div className="row spread">
        <strong>{cook.recipeName}</strong>
        <span className="badge">{cook.mode === 'BATCH' ? 'Batch' : 'Tonight'}</span>
      </div>
      <p className="small muted">
        {dayLabel(cook.cookDate)} · cook {cook.scale}× the recipe · {cook.portions.length} portions
        {cook.spare > 0.005 ? ` · ${percent(cook.spare)} spare` : ''}
      </p>
      <div className="row logrow">
        <label>Whole pot is
          <input inputMode="decimal" value={units} onChange={(e) => setUnits(e.target.value)} placeholder="e.g. 10" />
        </label>
        <label>
          Unit
          <input value={unitName} onChange={(e) => setUnitName(e.target.value)} />
        </label>
        <button onClick={async () => { await food.setUnits(cook.id, parseNumber(units), unitName); onChanged() }}>Set</button>
      </div>
      <p className="small muted">Count the pot once (ladles, plates, pieces) and portions show in that unit.</p>
      <button className="link left danger-text" onClick={async () => { await food.deleteCook(cook.id); onChanged() }}>
        Remove from the plan
      </button>
    </div>
  )
}
