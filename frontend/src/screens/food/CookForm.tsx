import { useEffect, useMemo, useState } from 'react'
import { isoDate } from '../../lib/dates'
import {
  addDays, batchPortions, dayLabel, food, macroLine, mealLabel, percent,
  type CookMode, type CookPreview, type MealType, type MemberRef, type PortionRequest, type RecipeSummary,
} from '../../lib/food'
import { parseNumber } from '../../lib/format'

interface Props {
  mode: CookMode
  members: MemberRef[]
  weekStart: string
  onDone: () => void
  onCancel: () => void
}

/**
 * Plan one pot. Batch: lunch boxes for chosen days. Tonight: dinner now, plus an optional box for tomorrow's
 * lunch. The server decides how much to cook and each person's share from their targets.
 */
export function CookForm({ mode, members, weekStart, onDone, onCancel }: Props) {
  const today = isoDate()
  const defaultCook = mode === 'TONIGHT' ? (today >= weekStart && today <= addDays(weekStart, 6) ? today : weekStart)
    : addDays(weekStart, -1) // batch on Sunday for the week ahead
  const [recipes, setRecipes] = useState<RecipeSummary[]>([])
  const [recipeId, setRecipeId] = useState('')
  const [cookDate, setCookDate] = useState(defaultCook)
  const [people, setPeople] = useState<string[]>(members.map((m) => m.id))
  const [meal, setMeal] = useState<MealType>(mode === 'BATCH' ? 'LUNCH' : 'DINNER')
  const [days, setDays] = useState<string[]>(() => mode === 'BATCH' ? [1, 2, 3, 4].map((n) => addDays(defaultCook, n)) : [])
  const [boxes, setBoxes] = useState<string[]>([])
  const [scale, setScale] = useState('')
  const [preview, setPreview] = useState<CookPreview | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    food.recipes().then((r) => {
      const fit = r.filter((x) => mode === 'BATCH' ? x.batchFriendly || x.mealTypes.includes('LUNCH') : true)
      setRecipes(r)
      if (fit[0] ?? r[0]) setRecipeId((fit[0] ?? r[0]).id)
    })
  }, [mode])

  const portions: PortionRequest[] = useMemo(() => {
    if (mode === 'BATCH') return batchPortions(people, days, meal)
    const dinner = people.map((memberId) => ({ memberId, date: cookDate, meal }))
    const lunch = boxes.map((memberId) => ({ memberId, date: addDays(cookDate, 1), meal: 'LUNCH' as MealType }))
    return [...dinner, ...lunch]
  }, [mode, people, days, meal, cookDate, boxes])

  const request = useMemo(() => recipeId && portions.length > 0
    ? { recipeId, mode, cookDate, scale: parseNumber(scale), portions } : null, [recipeId, mode, cookDate, scale, portions])

  useEffect(() => {
    if (!request) { setPreview(null); return }
    const t = setTimeout(() => {
      food.previewCook(request).then((p) => { setPreview(p); setError(null) })
        .catch((e) => { setPreview(null); setError(e instanceof Error ? e.message : 'Could not preview') })
    }, 250)
    return () => clearTimeout(t)
  }, [request])

  const toggle = (list: string[], v: string, set: (l: string[]) => void) =>
    set(list.includes(v) ? list.filter((x) => x !== v) : [...list, v])

  const save = async () => {
    if (!request) return
    try {
      await food.createCook(request)
      onDone()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save')
    }
  }

  const name = (id: string) => members.find((m) => m.id === id)?.name ?? ''

  return (
    <div className="card">
      <div className="row spread">
        <h2>{mode === 'BATCH' ? 'Batch-cook lunches' : 'Cook tonight'}</h2>
        <button className="link" onClick={onCancel}>Cancel</button>
      </div>
      {recipes.length === 0 ? (
        <p className="muted">Add a recipe first, in Recipes.</p>
      ) : (
        <>
          <label>
            Recipe
            <select value={recipeId} onChange={(e) => setRecipeId(e.target.value)}>
              {recipes.map((r) => <option key={r.id} value={r.id}>{r.name} · {Math.round(r.total.kcal)} kcal</option>)}
            </select>
          </label>
          <div className="row">
            <label>Cooking on<input type="date" value={cookDate} onChange={(e) => setCookDate(e.target.value)} /></label>
            {mode === 'BATCH' && (
              <label>
                For
                <select value={meal} onChange={(e) => setMeal(e.target.value as MealType)}>
                  {(['LUNCH', 'DINNER', 'BREAKFAST'] as MealType[]).map((m) => <option key={m} value={m}>{mealLabel[m]}</option>)}
                </select>
              </label>
            )}
          </div>
          <div>
            <span className="small muted">Who eats it</span>
            <div className="row wrap">
              {members.map((m) => (
                <button key={m.id} className={people.includes(m.id) ? 'chip on' : 'chip'} onClick={() => toggle(people, m.id, setPeople)}>{m.name}</button>
              ))}
            </div>
          </div>
          {mode === 'BATCH' ? (
            <div>
              <span className="small muted">Days</span>
              <div className="row wrap">
                {[0, 1, 2, 3, 4, 5, 6].map((n) => {
                  const d = addDays(cookDate, n)
                  return <button key={d} className={days.includes(d) ? 'chip on' : 'chip'} onClick={() => toggle(days, d, setDays)}>{dayLabel(d)}</button>
                })}
              </div>
            </div>
          ) : (
            <div>
              <span className="small muted">Box for tomorrow's lunch</span>
              <div className="row wrap">
                {members.map((m) => (
                  <button key={m.id} className={boxes.includes(m.id) ? 'chip on' : 'chip'} onClick={() => toggle(boxes, m.id, setBoxes)}>{m.name}</button>
                ))}
              </div>
            </div>
          )}
          <label>
            How much to cook (1 = the recipe as written)
            <input inputMode="decimal" value={scale} onChange={(e) => setScale(e.target.value)} placeholder="Leave empty: the app picks" />
          </label>

          {preview && (
            <div className="stack preview">
              <p><strong>Cook {preview.scale}× the recipe</strong> · whole pot {macroLine(preview.pot)}</p>
              <ul className="entries">
                {preview.portions.map((p, i) => (
                  <li key={i} className="split">
                    <span>{p.memberName}</span>
                    <span className="small">{dayLabel(p.date)} {mealLabel[p.meal].toLowerCase()}</span>
                    <span><strong>{percent(p.share)}</strong></span>
                    <span className="small muted">{macroLine(p.macros)}</span>
                  </li>
                ))}
              </ul>
              {preview.spare > 0.005 && <p className="small muted">{percent(preview.spare)} left in the pot.</p>}
              {preview.notes.map((n) => <p key={n} className="small warn">{n}</p>)}
              {preview.blockers.map((b) => <p key={b} className="small danger-text">{b}</p>)}
            </div>
          )}
          {error && <p className="error small">{error}</p>}
          <button className="primary" disabled={!preview || preview.blockers.length > 0} onClick={save}>
            Add to the plan
          </button>
          {mode === 'TONIGHT' && boxes.length > 0 && (
            <p className="small muted">Boxes: {boxes.map(name).join(', ')} on {dayLabel(addDays(cookDate, 1))}.</p>
          )}
        </>
      )}
    </div>
  )
}
