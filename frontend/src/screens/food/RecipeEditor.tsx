import { useState } from 'react'
import {
  food, gramsOf, macroLine, macrosOf, MEALS, mealLabel, sumMacros, unitLabel,
  type Food, type IngredientInput, type MealType, type Recipe, type Unit,
} from '../../lib/food'
import { parseNumber } from '../../lib/format'
import { foodAi } from '../../lib/motivation'
import { FoodPicker } from './FoodPicker'

interface Row {
  food: Food | null
  label: string
  quantity: string
  unit: Unit
  problem?: string | null
}

interface Props {
  recipe: Recipe | null
  onSaved: (r: Recipe) => void
  onCancel: () => void
}

const UNITS: Unit[] = ['G', 'KG', 'ML', 'L', 'TSP', 'TBSP', 'CUP', 'PIECE']

/** Type or paste a recipe; ingredients are matched to the food table and macros computed for the whole pot. */
export function RecipeEditor({ recipe, onSaved, onCancel }: Props) {
  const [name, setName] = useState(recipe?.name ?? '')
  const [mealTypes, setMealTypes] = useState<MealType[]>(recipe?.mealTypes ?? ['LUNCH', 'DINNER'])
  const [batch, setBatch] = useState(recipe?.batchFriendly ?? false)
  const [steps, setSteps] = useState(recipe?.steps ?? '')
  const [paste, setPaste] = useState('')
  const [rows, setRows] = useState<Row[]>(() => recipe ? recipe.ingredients.map(fromView) : [])
  const [foodsById, setFoodsById] = useState<Record<string, Food>>({})
  const [picking, setPicking] = useState<number | null>(null)
  const [warnings, setWarnings] = useState<string[]>(recipe?.ruleWarnings ?? [])
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [link, setLink] = useState('')
  const [imported, setImported] = useState<string | null>(null)

  // Existing rows only know the food id: fetch full foods lazily so the live preview has values.
  function fromView(i: Recipe['ingredients'][number]): Row {
    return {
      food: i.foodId ? { id: i.foodId, name: i.foodName ?? i.label } as Food : null,
      label: i.label, quantity: String(i.quantity), unit: i.unit, problem: i.problem,
    }
  }

  const fullFood = (f: Food | null) => (f && foodsById[f.id]) || (f && 'kcal' in f ? f : null)

  const addPreview = async (preview: Awaited<ReturnType<typeof food.parse>>) => {
    const ids = preview.lines.map((l) => l.foodId).filter((x): x is string => !!x)
    const known = { ...foodsById }
    await Promise.all([...new Set(ids)].filter((id) => !known[id]).map(async (id) => {
      const found = (await food.foods(preview.lines.find((l) => l.foodId === id)!.foodName ?? id)).find((f) => f.id === id)
      if (found) known[id] = found
    }))
    setFoodsById(known)
    setRows([...rows, ...preview.lines.map((l) => ({
      food: l.foodId ? known[l.foodId] ?? ({ id: l.foodId, name: l.foodName } as Food) : null,
      label: l.text, quantity: String(l.quantity), unit: l.unit, problem: l.problem,
    }))])
    setWarnings(preview.warnings)
  }

  const readPaste = async () => {
    setBusy(true)
    try {
      await addPreview(await food.parse(paste))
      setPaste('')
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not read the ingredients')
    } finally {
      setBusy(false)
    }
  }

  const importLink = async () => {
    setBusy(true); setError(null); setImported(null)
    try {
      const r = await foodAi.importRecipe(link.trim())
      if (!name.trim()) setName(r.name)
      if (!steps.trim() && r.steps) setSteps(r.steps)
      await addPreview(r.preview)
      setImported(`Imported ${r.preview.lines.length} ingredients${r.servings ? ` (the page says ${r.servings} servings)` : ''}`
        + `${r.byAi ? '. The page had no recipe data, so AI read it: check the amounts' : ''}.`)
      setLink('')
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not import that page')
    } finally {
      setBusy(false)
    }
  }

  const update = (i: number, patch: Partial<Row>) => setRows(rows.map((r, n) => (n === i ? { ...r, ...patch, problem: null } : r)))

  const preview = sumMacros(rows.map((r) => {
    const f = fullFood(r.food)
    const q = parseNumber(r.quantity)
    const g = f && q != null ? gramsOf(f, q, r.unit) : null
    return f && g != null ? macrosOf(f, g) : { kcal: 0, protein: 0, carbs: 0, fat: 0 }
  }))

  const save = async () => {
    setError(null)
    const ingredients: IngredientInput[] = rows.map((r) => ({
      foodId: r.food?.id ?? null, quantity: parseNumber(r.quantity) ?? 0, unit: r.unit,
      label: r.food ? null : r.label,
    }))
    const body = { name, mealTypes, batchFriendly: batch, steps: steps || null, notes: recipe?.notes ?? null, ingredients }
    try {
      onSaved(recipe ? await food.updateRecipe(recipe.id, body) : await food.createRecipe(body))
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save')
    }
  }

  return (
    <div className="card">
      <div className="row spread">
        <h2>{recipe ? 'Edit recipe' : 'New recipe'}</h2>
        <button className="link" onClick={onCancel}>Cancel</button>
      </div>
      <label>Name<input value={name} onChange={(e) => setName(e.target.value)} placeholder="Chicken curry" /></label>
      <div className="row wrap">
        {MEALS.map((m) => (
          <button key={m} className={mealTypes.includes(m) ? 'chip on' : 'chip'}
            onClick={() => setMealTypes(mealTypes.includes(m) ? mealTypes.filter((x) => x !== m) : [...mealTypes, m])}>{mealLabel[m]}</button>
        ))}
      </div>
      <label className="check"><input type="checkbox" checked={batch} onChange={(e) => setBatch(e.target.checked)} />Keeps 3–4 days in the fridge (good for batch lunches)</label>

      {!recipe && (
        <div className="row logrow">
          <label>Import from a link<input type="url" inputMode="url" value={link} onChange={(e) => setLink(e.target.value)} placeholder="https://…" /></label>
          <button disabled={!link.trim() || busy} onClick={importLink}>Import</button>
        </div>
      )}
      {imported && <p className="small muted">{imported}</p>}

      <label>
        Paste ingredients, one per line
        <textarea rows={4} value={paste} onChange={(e) => setPaste(e.target.value)}
          placeholder={'600 g chicken breast\n300 g basmati rice\n1 tbsp olive oil\n2 onions'} />
      </label>
      <button className="left" disabled={!paste.trim() || busy} onClick={readPaste}>Read ingredients</button>

      {rows.length > 0 && (
        <ul className="slots">
          {rows.map((r, i) => (
            <li key={i}>
              <div className="row spread">
                <button className={r.food ? 'exname' : 'exname pick'} onClick={() => setPicking(i)}>
                  {r.food ? r.food.name : `Pick a food for "${r.label}"`}
                </button>
                <button className="link" aria-label="Remove ingredient" onClick={() => setRows(rows.filter((_, n) => n !== i))}>✕</button>
              </div>
              <div className="row logrow">
                <label>Quantity<input inputMode="decimal" value={r.quantity} onChange={(e) => update(i, { quantity: e.target.value })} /></label>
                <label>
                  Unit
                  <select value={r.unit} onChange={(e) => update(i, { unit: e.target.value as Unit })}>
                    {UNITS.map((u) => <option key={u} value={u}>{u === 'PIECE' ? (fullFood(r.food)?.pieceName ?? 'piece') : unitLabel[u]}</option>)}
                  </select>
                </label>
              </div>
              {r.problem && <span className="small warn">{r.problem}</span>}
            </li>
          ))}
        </ul>
      )}
      <button className="left" onClick={() => { setRows([...rows, { food: null, label: '', quantity: '', unit: 'G' }]); setPicking(rows.length) }}>
        + Add an ingredient
      </button>

      <p><strong>Whole pot:</strong> {macroLine(preview)}{rows.some((r) => r.food && !fullFood(r.food)) ? ' (updates on save)' : ''}</p>
      {warnings.map((w) => <p key={w} className="small danger-text">{w}</p>)}

      <label>Steps<textarea rows={4} value={steps} onChange={(e) => setSteps(e.target.value)} /></label>
      <button className="primary" disabled={!name.trim()} onClick={save}>Save recipe</button>
      {error && <p className="error small">{error}</p>}

      {picking != null && (
        <FoodPicker initialQuery={rows[picking]?.food ? '' : rows[picking]?.label ?? ''} onClose={() => setPicking(null)}
          onPick={(f) => {
            setFoodsById({ ...foodsById, [f.id]: f })
            update(picking, { food: f, unit: rows[picking]?.unit === 'PIECE' && !f.gramsPerPiece ? 'G' : rows[picking]?.unit ?? 'G' })
            setPicking(null)
          }} />
      )}
    </div>
  )
}
