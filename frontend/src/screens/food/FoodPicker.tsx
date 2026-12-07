import { useEffect, useState, type FormEvent } from 'react'
import { categoryLabel, food, type Food } from '../../lib/food'
import { humanize } from '../../lib/format'

interface Props {
  initialQuery?: string
  onPick: (f: Food) => void
  onClose: () => void
}

const CATEGORIES = ['PRODUCE', 'MEAT_FISH', 'DAIRY_EGGS', 'GRAINS_BREAD', 'LEGUMES', 'PANTRY', 'FROZEN', 'SUPPLEMENTS', 'OTHER']
const TAGS = ['MEAT', 'PORK', 'FISH', 'SHELLFISH', 'EGGS', 'LACTOSE', 'GLUTEN', 'NUTS', 'ALCOHOL']

/** Search the food table (built-in plus your household's own), or add a food from its label. */
export function FoodPicker({ initialQuery = '', onPick, onClose }: Props) {
  const [query, setQuery] = useState(initialQuery)
  const [results, setResults] = useState<Food[]>([])
  const [creating, setCreating] = useState(false)

  useEffect(() => {
    const t = setTimeout(() => { food.foods(query).then(setResults).catch(() => setResults([])) }, 200)
    return () => clearTimeout(t)
  }, [query])

  return (
    <div className="sheet" role="dialog" aria-label="Pick a food">
      <div className="sheet-body card">
        <div className="row spread">
          <h2>Pick a food</h2>
          <button className="link" onClick={onClose}>Close</button>
        </div>
        <input placeholder="Search: chicken, riz, skyr…" value={query} onChange={(e) => setQuery(e.target.value)} autoFocus />
        <ul className="picklist">
          {results.map((f) => (
            <li key={f.id}>
              <button onClick={() => onPick(f)}>
                <span>{f.name}{f.custom ? ' · yours' : ''}</span>
                <span className="muted small">per 100 g: {Math.round(f.kcal)} kcal · {f.protein} g protein</span>
              </button>
            </li>
          ))}
          {results.length === 0 && <li className="muted">Nothing found.</li>}
        </ul>
        {creating ? (
          <CustomFoodForm initialName={query} onCreated={onPick} />
        ) : (
          <button onClick={() => setCreating(true)}>Not in the list? Add it from the label</button>
        )}
      </div>
    </div>
  )
}

function CustomFoodForm({ initialName, onCreated }: { initialName: string; onCreated: (f: Food) => void }) {
  const [name, setName] = useState(initialName)
  const [category, setCategory] = useState('OTHER')
  const [values, setValues] = useState({ kcal: '', protein: '', carbs: '', fat: '' })
  const [piece, setPiece] = useState({ grams: '', name: '' })
  const [tags, setTags] = useState<string[]>([])
  const [error, setError] = useState<string | null>(null)

  const num = (s: string) => parseFloat(s.replace(',', '.'))

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    try {
      onCreated(await food.addFood({
        name, category, kcal: num(values.kcal), protein: num(values.protein), carbs: num(values.carbs), fat: num(values.fat),
        tags, gramsPerPiece: piece.grams ? num(piece.grams) : null, pieceName: piece.name || null,
      }))
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not save')
    }
  }

  return (
    <form className="stack" onSubmit={submit}>
      <label>Name<input value={name} onChange={(e) => setName(e.target.value)} required /></label>
      <label>
        Aisle
        <select value={category} onChange={(e) => setCategory(e.target.value)}>
          {CATEGORIES.map((c) => <option key={c} value={c}>{categoryLabel[c]}</option>)}
        </select>
      </label>
      <p className="small muted">Values per 100 g, from the label.</p>
      <div className="row nums">
        {(['kcal', 'protein', 'carbs', 'fat'] as const).map((k) => (
          <label key={k}>{k === 'kcal' ? 'kcal' : `${k} g`}
            <input inputMode="decimal" value={values[k]} onChange={(e) => setValues({ ...values, [k]: e.target.value })} required />
          </label>
        ))}
      </div>
      <div className="row">
        <label>One piece weighs (g)<input inputMode="decimal" value={piece.grams} onChange={(e) => setPiece({ ...piece, grams: e.target.value })} placeholder="optional" /></label>
        <label>Piece is called<input value={piece.name} onChange={(e) => setPiece({ ...piece, name: e.target.value })} placeholder="pot, bar…" /></label>
      </div>
      <div>
        <span className="small muted">Contains (so food rules can check it)</span>
        <div className="row wrap">
          {TAGS.map((t) => (
            <button type="button" key={t} className={tags.includes(t) ? 'chip on' : 'chip'}
              onClick={() => setTags(tags.includes(t) ? tags.filter((x) => x !== t) : [...tags, t])}>{humanize(t)}</button>
          ))}
        </div>
      </div>
      <button className="primary" type="submit">Add food</button>
      {error && <p className="error small">{error}</p>}
    </form>
  )
}
