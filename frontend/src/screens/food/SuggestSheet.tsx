import { useState } from 'react'
import { food, macroLine, mealLabel, type MealType, type Recipe, type Suggestion } from '../../lib/food'

interface Props {
  onClose: () => void
  onSaved: (r: Recipe) => void
}

/**
 * AI recipe ideas for both of you. The AI picks foods and grams; the app checks them against your food rules
 * and computes every number itself. Nothing is saved until you tap Save.
 */
export function SuggestSheet({ onClose, onSaved }: Props) {
  const [meal, setMeal] = useState<MealType>('DINNER')
  const [days, setDays] = useState(1)
  const [note, setNote] = useState('')
  const [results, setResults] = useState<Suggestion[] | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const ask = async () => {
    setBusy(true)
    setError(null)
    try {
      const r = await food.suggest(meal, days, note)
      setResults(r.suggestions)
      if (r.suggestions.length === 0) setError('No usable ideas this time. Try again or change the request.')
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not get ideas')
    } finally {
      setBusy(false)
    }
  }

  const save = async (s: Suggestion) => {
    try {
      onSaved(await food.createRecipe({
        name: s.name, mealTypes: [s.meal], batchFriendly: s.batchFriendly, steps: s.steps.join('\n'),
        notes: s.why, source: 'AI', ingredients: s.ingredients.map((i) => ({ foodId: i.foodId, quantity: i.grams, unit: 'G' })),
      }))
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save')
    }
  }

  return (
    <div className="sheet" role="dialog" aria-label="Recipe ideas">
      <div className="sheet-body card">
        <div className="row spread">
          <h2>Recipe ideas</h2>
          <button className="link" onClick={onClose}>Close</button>
        </div>
        <div className="row">
          <label>
            For
            <select value={meal} onChange={(e) => setMeal(e.target.value as MealType)}>
              {(['DINNER', 'LUNCH', 'BREAKFAST'] as MealType[]).map((m) => <option key={m} value={m}>{mealLabel[m]}</option>)}
            </select>
          </label>
          <label>
            Portions each
            <select value={days} onChange={(e) => setDays(Number(e.target.value))}>
              <option value={1}>1 (fresh)</option>
              <option value={3}>3 (batch)</option>
              <option value={4}>4 (batch)</option>
              <option value={5}>5 (batch)</option>
            </select>
          </label>
        </div>
        <label>Anything special<input value={note} onChange={(e) => setNote(e.target.value)} placeholder="quick, uses the salmon in the freezer" maxLength={300} /></label>
        <button className="primary" disabled={busy} onClick={ask}>{busy ? 'Thinking…' : 'Get 3 ideas'}</button>
        {error && <p className="error small">{error}</p>}
        {results?.map((s) => (
          <div key={s.name} className="proposal">
            <strong>{s.name}</strong>
            {s.why && <span className="small muted">{s.why}</span>}
            <span className="small">Whole pot {macroLine(s.total)}</span>
            <span className="small muted">{s.ingredients.map((i) => `${Math.round(i.grams)} g ${i.foodName.toLowerCase()}`).join(', ')}</span>
            {s.dislikeNotes.map((d) => <span key={d} className="small warn">{d}</span>)}
            <button className="left" onClick={() => save(s)}>Save to our recipes</button>
          </div>
        ))}
      </div>
    </div>
  )
}
