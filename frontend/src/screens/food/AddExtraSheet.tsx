import { useState } from 'react'
import { food, MEALS, mealLabel, type Food, type MealType, type Unit } from '../../lib/food'
import { parseNumber } from '../../lib/format'
import { EstimateSheet } from './EstimateSheet'
import { FoodPicker } from './FoodPicker'

interface Props {
  date: string
  onAdded: () => void
  onClose: () => void
}

/** Something eaten on top of the plan: a food with a quantity, or a meal out. */
export function AddExtraSheet({ date, onAdded, onClose }: Props) {
  const [meal, setMeal] = useState<MealType>('SNACK')
  const [mode, setMode] = useState<'pick' | 'food' | 'out'>('pick')
  const [picked, setPicked] = useState<Food | null>(null)
  const [qty, setQty] = useState('')
  const [unit, setUnit] = useState<Unit>('G')
  const [error, setError] = useState<string | null>(null)

  const save = async (body: Parameters<typeof food.addExtra>[0]) => {
    try {
      await food.addExtra(body)
      onAdded()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save')
    }
  }

  if (mode === 'out') {
    return <EstimateSheet title="Meal out" onClose={() => setMode('pick')} onDone={(estimate) => save({ date, meal, estimate })} />
  }
  if (mode === 'food' && !picked) {
    return <FoodPicker onClose={() => setMode('pick')} onPick={(f) => { setPicked(f); setUnit(f.gramsPerPiece ? 'PIECE' : 'G'); setQty(f.gramsPerPiece ? '1' : '') }} />
  }

  return (
    <div className="sheet" role="dialog" aria-label="Add something">
      <div className="sheet-body card">
        <div className="row spread">
          <h2>Add something</h2>
          <button className="link" onClick={onClose}>Close</button>
        </div>
        <div className="segmented" role="group" aria-label="Meal">
          {MEALS.map((m) => (
            <button key={m} type="button" className={meal === m ? 'active' : ''} onClick={() => setMeal(m)}>{mealLabel[m]}</button>
          ))}
        </div>
        {picked ? (
          <div className="stack">
            <p><strong>{picked.name}</strong></p>
            <div className="row">
              <label>Quantity<input inputMode="decimal" value={qty} onChange={(e) => setQty(e.target.value)} autoFocus /></label>
              <label>
                Unit
                <select value={unit} onChange={(e) => setUnit(e.target.value as Unit)}>
                  <option value="G">g</option>
                  <option value="ML">ml</option>
                  <option value="TBSP">tbsp</option>
                  {picked.gramsPerPiece && <option value="PIECE">{picked.pieceName ?? 'piece'}</option>}
                </select>
              </label>
            </div>
            <button className="primary" disabled={parseNumber(qty) == null}
              onClick={() => save({ date, meal, foodId: picked.id, quantity: parseNumber(qty)!, unit })}>Add</button>
            <button className="link left" onClick={() => setPicked(null)}>Pick another food</button>
          </div>
        ) : (
          <div className="row">
            <button className="big" onClick={() => setMode('food')}>A food</button>
            <button className="big" onClick={() => setMode('out')}>A meal out</button>
          </div>
        )}
        {error && <p className="error small">{error}</p>}
      </div>
    </div>
  )
}
