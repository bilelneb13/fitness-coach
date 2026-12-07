import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { isoDate } from '../../lib/dates'
import { addDays, categoryLabel, dayLabel, food, mondayOf, type ShoppingListView } from '../../lib/food'

/** The week's shared shopping list, built from the planned pots. Ticks are shared too. */
export function ShoppingView() {
  const [week, setWeek] = useState(mondayOf(isoDate()))
  const [list, setList] = useState<ShoppingListView | null>(null)
  const [extra, setExtra] = useState('')

  const load = useCallback(() => { food.shopping(week).then(setList) }, [week])
  useEffect(() => { load() }, [load])

  if (!list) return <p className="muted">Loading…</p>

  const toggle = async (key: string, checked: boolean) => {
    setList({ ...list, items: list.items.map((i) => (i.key === key ? { ...i, checked } : i)) })
    await food.check(week, key, checked)
  }

  const add = async (e: FormEvent) => {
    e.preventDefault()
    if (!extra.trim()) return
    await food.addShoppingExtra(week, extra)
    setExtra('')
    load()
  }

  const categories = [...new Set(list.items.map((i) => i.category))]

  return (
    <>
      <div className="row spread">
        <button onClick={() => setWeek(addDays(week, -7))} aria-label="Previous week">‹</button>
        <strong>Week of {dayLabel(list.weekStart)}</strong>
        <button onClick={() => setWeek(addDays(week, 7))} aria-label="Next week">›</button>
      </div>
      {list.cooks === 0 && <p className="muted">Nothing planned for this week yet. The list fills in from the week plan.</p>}
      {categories.map((c) => (
        <div className="card" key={c}>
          <h2>{categoryLabel[c] ?? c}</h2>
          {list.items.filter((i) => i.category === c).map((i) => (
            <label key={i.key} className={i.checked ? 'check done' : 'check'}>
              <input type="checkbox" checked={i.checked} onChange={(e) => toggle(i.key, e.target.checked)} />
              <span>
                <strong>{i.name}</strong>{i.amount ? ` · ${i.amount}` : ''}{i.note ? <span className="badge off"> {i.note}</span> : null}
                <br /><span className="small muted">{i.recipes.join(', ')}</span>
              </span>
            </label>
          ))}
        </div>
      ))}
      <form className="card" onSubmit={add}>
        <h2>Also buy</h2>
        {list.extras.map((x) => (
          <div key={x.id} className="row spread">
            <label className={x.checked ? 'check done' : 'check'}>
              <input type="checkbox" checked={x.checked} onChange={async (e) => { await food.checkShoppingExtra(x.id, e.target.checked); load() }} />
              {x.label}
            </label>
            <button type="button" className="link" onClick={async () => { await food.deleteShoppingExtra(x.id); load() }}>Remove</button>
          </div>
        ))}
        <div className="row">
          <input value={extra} onChange={(e) => setExtra(e.target.value)} placeholder="Coffee, washing-up liquid…" aria-label="Add an item" />
          <button type="submit">Add</button>
        </div>
      </form>
    </>
  )
}
