import { useCallback, useEffect, useState } from 'react'
import { isoDate } from '../../lib/dates'
import {
  addDays, dayLabel, food, macroLine, MEALS, mealLabel, percent, statusLabel,
  type DayView, type PortionLine, type PortionStatus,
} from '../../lib/food'
import { AddExtraSheet } from './AddExtraSheet'
import { EstimateSheet } from './EstimateSheet'

const QUICK: PortionStatus[] = ['PLANNED', 'MORE', 'LESS', 'SKIPPED']

/** Your day: the plan counts as eaten, you only tap what changed. Private to you. */
export function FoodToday() {
  const [date, setDate] = useState(isoDate())
  const [day, setDay] = useState<DayView | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [replacing, setReplacing] = useState<{ portion: PortionLine; status: PortionStatus } | null>(null)
  const [adding, setAdding] = useState(false)

  const load = useCallback(async () => {
    try {
      setDay(await food.day(date))
      setError(null)
    } catch {
      setError('Could not load your day')
    }
  }, [date])

  useEffect(() => { load() }, [load])

  const declare = async (p: PortionLine, status: PortionStatus) => {
    if (status === 'SWAPPED' || status === 'ATE_OUT') {
      setReplacing({ portion: p, status })
      return
    }
    try {
      await food.declare(p.id, status)
      load()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save')
    }
  }

  if (error && !day) return <p className="error">{error}</p>
  if (!day) return <p className="muted">Loading…</p>

  const t = day.targets
  const today = date === isoDate()

  return (
    <>
      <div className="row spread">
        <button onClick={() => setDate(addDays(date, -1))} aria-label="Previous day">‹</button>
        <strong>{today ? 'Today' : dayLabel(date)}</strong>
        <button onClick={() => setDate(addDays(date, 1))} aria-label="Next day">›</button>
      </div>

      <div className="card">
        <div className="row spread">
          <h2>{day.countsAsEaten ? 'Eaten' : 'Planned'}</h2>
          {day.portions.length > 0 && <span className={day.onPlan ? 'badge' : 'badge off'}>{day.onPlan ? 'On plan' : 'Changed'}</span>}
        </div>
        <Meter label="Calories" value={day.total.kcal} target={t.kcal} unit="kcal" />
        <Meter label="Protein" value={day.total.protein} target={t.protein} unit="g" />
        <p className="small muted">Carbs {Math.round(day.total.carbs)} g{t.carbs ? ` of ${t.carbs}` : ''} · Fat {Math.round(day.total.fat)} g{t.fat ? ` of ${t.fat}` : ''}</p>
        {t.kcal == null && <p className="small warn">No targets yet: set them in Profile, under Food.</p>}
      </div>

      {day.tips.map((tip, i) => (
        <p key={i} className={tip.lowProtein ? 'card nudge small' : 'card small'}>{tip.text}</p>
      ))}

      {day.whey && (
        <div className="card nudge">
          <p>{Math.round(day.remaining?.protein ?? 0)} g short of your protein target. A whey shake ({day.whey.scoops} scoop{day.whey.scoops > 1 ? 's' : ''}) adds {Math.round(day.whey.macros.protein)} g.</p>
          <button className="left" onClick={async () => { await food.addWhey(date); load() }}>Add the shake</button>
        </div>
      )}

      {MEALS.map((meal) => {
        const portions = day.portions.filter((p) => p.meal === meal)
        const extras = day.extras.filter((e) => e.meal === meal)
        if (portions.length === 0 && extras.length === 0) return null
        return (
          <div className="card" key={meal}>
            <h2>{mealLabel[meal]}</h2>
            {portions.map((p) => (
              <div key={p.id} className="stack">
                <div>
                  <strong>{p.recipeName}</strong>
                  <p className="small muted">
                    {percent(p.share)} of the pot{p.units != null ? ` · ${p.units} ${p.unitName}` : ''} · {macroLine(p.planned)}
                  </p>
                  {p.status !== 'PLANNED' && (
                    <p className="small">{p.replacementLabel ?? statusLabel[p.status]}: {macroLine(p.counted)}</p>
                  )}
                </div>
                <div className="row wrap">
                  {QUICK.map((s) => (
                    <button key={s} className={p.status === s ? 'chip on' : 'chip'} onClick={() => declare(p, s)}>{statusLabel[s]}</button>
                  ))}
                  <button className={p.status === 'SWAPPED' ? 'chip on' : 'chip'} onClick={() => declare(p, 'SWAPPED')}>Swapped</button>
                  <button className={p.status === 'ATE_OUT' ? 'chip on' : 'chip'} onClick={() => declare(p, 'ATE_OUT')}>Ate out</button>
                </div>
              </div>
            ))}
            {extras.map((e) => (
              <div key={e.id} className="row spread">
                <span>{e.label} <span className="small muted">· {macroLine(e.macros)}</span></span>
                <button className="link" aria-label={`Remove ${e.label}`} onClick={async () => { await food.deleteExtra(e.id); load() }}>Remove</button>
              </div>
            ))}
          </div>
        )
      })}

      {day.portions.length === 0 && day.extras.length === 0 && (
        <p className="muted">Nothing planned for this day. Plan meals in Week plan, or add what you ate.</p>
      )}

      <button className="big" onClick={() => setAdding(true)}>+ Add something (snack, meal out)</button>
      {error && <p className="error small">{error}</p>}

      {replacing && (
        <EstimateSheet
          title={replacing.status === 'ATE_OUT' ? 'What did you eat out?' : 'What did you have instead?'}
          onClose={() => setReplacing(null)}
          onDone={async (estimate) => {
            try {
              await food.declare(replacing.portion.id, replacing.status, estimate)
              setReplacing(null)
              load()
            } catch (e) {
              setError(e instanceof Error ? e.message : 'Could not save')
            }
          }}
        />
      )}
      {adding && <AddExtraSheet date={date} onClose={() => setAdding(false)} onAdded={() => { setAdding(false); load() }} />}
    </>
  )
}

function Meter({ label, value, target, unit }: { label: string; value: number; target: number | null; unit: string }) {
  const pct = target ? Math.min(100, (value / target) * 100) : 0
  return (
    <div className="meter">
      <div className="row spread small">
        <span>{label}</span>
        <span>{Math.round(value)}{target ? ` / ${target}` : ''} {unit}</span>
      </div>
      {target != null && (
        <div className="bar" role="progressbar" aria-label={label} aria-valuenow={Math.round(value)} aria-valuemax={target}>
          <span style={{ width: `${pct}%` }} className={value > target * 1.05 ? 'over' : ''} />
        </div>
      )}
    </div>
  )
}
