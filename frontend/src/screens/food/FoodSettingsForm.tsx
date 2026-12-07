import { useEffect, useState, type FormEvent } from 'react'
import { food, type FoodProfile } from '../../lib/food'
import { parseNumber } from '../../lib/format'

/** Food rules, dislikes, activity and daily targets. Private to you. */
export function FoodSettingsForm() {
  const [p, setP] = useState<FoodProfile | null>(null)
  const [dislikes, setDislikes] = useState('')
  const [pace, setPace] = useState('')
  const [manual, setManual] = useState({ kcal: '', protein: '', carbs: '', fat: '' })
  const [message, setMessage] = useState<string | null>(null)

  const take = (v: FoodProfile) => {
    setP(v)
    setDislikes(v.dislikes.join(', '))
    setPace(v.goalPacePct != null ? String(v.goalPacePct) : '')
    setManual({
      kcal: v.targets.kcal?.toString() ?? '', protein: v.targets.protein?.toString() ?? '',
      carbs: v.targets.carbs?.toString() ?? '', fat: v.targets.fat?.toString() ?? '',
    })
  }

  useEffect(() => { food.profile().then(take) }, [])
  if (!p) return null

  const run = async (f: () => Promise<FoodProfile>, ok: string) => {
    try {
      take(await f())
      setMessage(ok)
    } catch (e) {
      setMessage(e instanceof Error ? e.message : 'Could not save')
    }
  }

  const saveSettings = (e: FormEvent) => {
    e.preventDefault()
    run(() => food.saveProfile({
      rules: p.rules, dislikes: dislikes.split(',').map((s) => s.trim()).filter(Boolean),
      activityLevel: p.activityLevel, goalPacePct: parseNumber(pace),
    }), 'Saved')
  }

  const paceLabel = p.goal === 'FAT_LOSS' ? 'Fat-loss pace, % of body weight per week (0.25–1, default 0.5)'
    : p.goal === 'MUSCLE_GAIN' ? 'Lean-bulk surplus, % of calories (5–10, default 5)' : null
  const s = p.suggestion

  return (
    <>
      <form className="card" onSubmit={saveSettings}>
        <h2>Food rules</h2>
        <p className="small muted">Hard rules apply to every shared meal you eat. Dislikes only steer suggestions.</p>
        <div className="row wrap">
          {p.ruleOptions.map((o) => (
            <button type="button" key={o.key} className={p.rules.includes(o.key) ? 'chip on' : 'chip'}
              onClick={() => setP({ ...p, rules: p.rules.includes(o.key) ? p.rules.filter((r) => r !== o.key) : [...p.rules, o.key] })}>
              {o.label}
            </button>
          ))}
        </div>
        <label>Dislikes, comma-separated<input value={dislikes} onChange={(e) => setDislikes(e.target.value)} placeholder="mushrooms, olives" /></label>
        <label>
          Activity
          <select value={p.activityLevel} onChange={(e) => setP({ ...p, activityLevel: e.target.value })}>
            {p.activityOptions.map((o) => <option key={o.key} value={o.key}>{o.label}</option>)}
          </select>
        </label>
        {paceLabel && <label>{paceLabel}<input inputMode="decimal" value={pace} onChange={(e) => setPace(e.target.value)} /></label>}
        <button className="primary" type="submit">Save</button>
      </form>

      <div className="card">
        <h2>Daily targets</h2>
        {p.targets.kcal != null
          ? <p>{p.targets.kcal} kcal · {p.targets.protein} g protein · {p.targets.carbs} g carbs · {p.targets.fat} g fat</p>
          : <p className="muted">Not set yet. Portions use a default until you set them.</p>}
        {s ? (
          <div className="proposal">
            <strong>Calculated: {s.targets.kcal} kcal · {s.targets.protein} g protein · {s.targets.carbs} g carbs · {s.targets.fat} g fat</strong>
            <span className="small muted">
              From {s.weightKg} kg: resting {s.restingKcal} kcal, maintenance {s.maintenanceKcal} kcal
              {s.adjustmentKcal !== 0 ? `, ${s.adjustmentKcal > 0 ? '+' : ''}${s.adjustmentKcal} kcal for your goal` : ''}.
            </span>
            {s.notes.map((n) => <span key={n} className="small muted">{n}</span>)}
            <button className="left" onClick={() => run(food.acceptSuggested, 'Targets saved')}>Use these</button>
          </div>
        ) : (
          <p className="small muted">{p.suggestionMissing}</p>
        )}
        <details>
          <summary className="small">Set my own numbers</summary>
          <div className="row nums">
            {(['kcal', 'protein', 'carbs', 'fat'] as const).map((k) => (
              <label key={k}>{k === 'kcal' ? 'kcal' : `${k} g`}
                <input inputMode="numeric" value={manual[k]} onChange={(e) => setManual({ ...manual, [k]: e.target.value })} />
              </label>
            ))}
          </div>
          <button onClick={() => run(() => food.setTargets({
            kcal: parseNumber(manual.kcal), protein: parseNumber(manual.protein),
            carbs: parseNumber(manual.carbs), fat: parseNumber(manual.fat),
          }), 'Targets saved')}>Save my numbers</button>
        </details>
        {message && <p className="muted small">{message}</p>}
      </div>
    </>
  )
}
