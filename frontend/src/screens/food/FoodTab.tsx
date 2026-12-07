import { useState } from 'react'
import { FoodToday } from './FoodToday'
import { RecipesView } from './RecipesView'
import { ShoppingView } from './ShoppingView'
import { WeekPlan } from './WeekPlan'

type View = 'today' | 'plan' | 'recipes' | 'shop'

export function FoodTab() {
  const [view, setView] = useState<View>('today')
  const tabs: [View, string][] = [['today', 'My day'], ['plan', 'Week plan'], ['recipes', 'Recipes'], ['shop', 'Shopping']]
  return (
    <>
      <div className="segmented" role="tablist" aria-label="Food">
        {tabs.map(([k, label]) => (
          <button key={k} role="tab" aria-selected={view === k} className={view === k ? 'active' : ''} onClick={() => setView(k)}>
            {label}
          </button>
        ))}
      </div>
      {view === 'today' && <FoodToday />}
      {view === 'plan' && <WeekPlan />}
      {view === 'recipes' && <RecipesView />}
      {view === 'shop' && <ShoppingView />}
    </>
  )
}
