import { useCallback, useEffect, useState } from 'react'
import { food, macroLine, mealLabel, quantityText, type Recipe, type RecipeSummary } from '../../lib/food'
import { RecipeEditor } from './RecipeEditor'
import { SuggestSheet } from './SuggestSheet'

type View = { kind: 'list' } | { kind: 'show'; id: string } | { kind: 'edit'; recipe: Recipe | null }

/** Your household's recipes first; AI ideas on top when you want variety. */
export function RecipesView() {
  const [view, setView] = useState<View>({ kind: 'list' })
  const [list, setList] = useState<RecipeSummary[] | null>(null)
  const [suggesting, setSuggesting] = useState(false)

  const load = useCallback(() => { food.recipes().then(setList) }, [])
  useEffect(() => { load() }, [load])

  if (view.kind === 'edit') {
    return <RecipeEditor recipe={view.recipe} onCancel={() => setView(view.recipe ? { kind: 'show', id: view.recipe.id } : { kind: 'list' })}
      onSaved={(r) => { load(); setView({ kind: 'show', id: r.id }) }} />
  }
  if (view.kind === 'show') {
    return <RecipeDetail id={view.id} onBack={() => { load(); setView({ kind: 'list' }) }} onEdit={(r) => setView({ kind: 'edit', recipe: r })} />
  }

  return (
    <>
      <div className="row">
        <button className="big primary" onClick={() => setView({ kind: 'edit', recipe: null })}>+ New recipe</button>
        <button className="big" onClick={() => setSuggesting(true)}>Suggest ideas</button>
      </div>
      {list == null && <p className="muted">Loading…</p>}
      {list?.length === 0 && <p className="muted">No recipes yet. Paste one you already cook: the app reads the ingredients and computes the macros.</p>}
      {list?.map((r) => (
        <button key={r.id} className="card recipe-row" onClick={() => setView({ kind: 'show', id: r.id })}>
          <div className="row spread">
            <strong>{r.name}</strong>
            <span className="row">
              {r.source === 'AI' && <span className="badge off">AI idea</span>}
              {r.batchFriendly && <span className="badge">Batch</span>}
            </span>
          </div>
          <span className="small muted">Whole pot {macroLine(r.total)} · {r.proteinPer100Kcal} g protein per 100 kcal</span>
          {r.ruleWarnings.map((w) => <span key={w} className="small danger-text">{w}</span>)}
          {r.unresolved > 0 && <span className="small warn">{r.unresolved} ingredient{r.unresolved > 1 ? 's' : ''} not matched</span>}
        </button>
      ))}
      {suggesting && <SuggestSheet onClose={() => setSuggesting(false)} onSaved={(r) => { setSuggesting(false); load(); setView({ kind: 'show', id: r.id }) }} />}
    </>
  )
}

function RecipeDetail({ id, onBack, onEdit }: { id: string; onBack: () => void; onEdit: (r: Recipe) => void }) {
  const [r, setR] = useState<Recipe | null>(null)
  const [error, setError] = useState<string | null>(null)
  useEffect(() => { food.recipe(id).then(setR).catch(() => setError('Could not load the recipe')) }, [id])
  if (error) return <p className="error">{error}</p>
  if (!r) return <p className="muted">Loading…</p>
  return (
    <div className="card">
      <div className="row spread">
        <button className="link" onClick={onBack}>‹ Recipes</button>
        <button onClick={() => onEdit(r)}>Edit</button>
      </div>
      <h2>{r.name}</h2>
      <p className="small muted">
        {r.mealTypes.map((m) => mealLabel[m]).join(', ') || 'Any meal'}{r.batchFriendly ? ' · keeps for batch lunches' : ''}
        {r.createdBy ? ` · added by ${r.createdBy}` : ''}
      </p>
      <p><strong>Whole pot:</strong> {Math.round(r.total.kcal)} kcal · {Math.round(r.total.protein)} g protein · {Math.round(r.total.carbs)} g carbs · {Math.round(r.total.fat)} g fat</p>
      <p className="small muted">Portions are split per person in the week plan, from each person's targets.</p>
      {r.ruleWarnings.map((w) => <p key={w} className="small danger-text">{w}</p>)}
      {r.dislikeNotes.map((w) => <p key={w} className="small warn">{w}</p>)}
      <ul className="entries ingredients">
        {r.ingredients.map((i, n) => (
          <li key={n}>
            <span>{quantityText(i.quantity, i.unit, i.pieceName)}</span>
            <span>{i.foodName ?? i.label}{i.problem && <span className="small warn"> · {i.problem}</span>}</span>
            <span className="small muted">{Math.round(i.macros.kcal)} kcal</span>
            <span className="small muted">{Math.round(i.macros.protein)} g P</span>
          </li>
        ))}
      </ul>
      {r.steps && <div><h2>Steps</h2><p className="pre">{r.steps}</p></div>}
      {r.notes && <p className="small muted pre">{r.notes}</p>}
      <button className="link left danger-text" onClick={async () => {
        try { await food.deleteRecipe(r.id); onBack() } catch (e) { setError(e instanceof Error ? e.message : 'Could not delete') }
      }}>Delete recipe</button>
    </div>
  )
}
