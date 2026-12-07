// Types and calls for food: recipes, the weekly plan, logging, shopping list and food settings (Phase 3).
import { request } from './api'

export type MealType = 'BREAKFAST' | 'LUNCH' | 'DINNER' | 'SNACK'
export type Unit = 'G' | 'KG' | 'ML' | 'L' | 'TSP' | 'TBSP' | 'CUP' | 'PIECE'
export type CookMode = 'BATCH' | 'TONIGHT'
export type PortionStatus = 'PLANNED' | 'MORE' | 'LESS' | 'SKIPPED' | 'SWAPPED' | 'ATE_OUT'
export type ExtraKind = 'FOOD' | 'OUTSIDE' | 'WHEY'
export type OutsideMealKey = string
export type Size = 'LIGHT' | 'NORMAL' | 'BIG'

export const MEALS: MealType[] = ['BREAKFAST', 'LUNCH', 'DINNER', 'SNACK']

export interface Macros {
  kcal: number
  protein: number
  carbs: number
  fat: number
}

export interface Food {
  id: string
  name: string
  category: string
  kcal: number
  protein: number
  carbs: number
  fat: number
  tags: string[]
  gramsPerPiece: number | null
  pieceName: string | null
  gramsPerMl: number | null
  aliases: string[]
  custom: boolean
}

export interface IngredientInput {
  foodId: string | null
  quantity: number
  unit: Unit
  label?: string | null
}

export interface RecipeInput {
  name: string
  mealTypes: MealType[]
  batchFriendly: boolean
  steps: string | null
  notes: string | null
  source?: 'OWN' | 'AI'
  ingredients: IngredientInput[]
}

export interface IngredientView {
  foodId: string | null
  foodName: string | null
  label: string
  quantity: number
  unit: Unit
  pieceName: string | null
  grams: number | null
  macros: Macros
  problem: string | null
}

export interface Recipe {
  id: string
  name: string
  mealTypes: MealType[]
  batchFriendly: boolean
  steps: string | null
  notes: string | null
  source: 'OWN' | 'AI'
  ingredients: IngredientView[]
  total: Macros
  totalGrams: number
  unresolved: number
  ruleWarnings: string[]
  dislikeNotes: string[]
  createdBy: string | null
}

export interface RecipeSummary {
  id: string
  name: string
  mealTypes: MealType[]
  batchFriendly: boolean
  source: 'OWN' | 'AI'
  total: Macros
  proteinPer100Kcal: number
  ruleWarnings: string[]
  unresolved: number
}

export interface ParsedLine {
  text: string
  foodId: string | null
  foodName: string | null
  confidence: 'EXACT' | 'GUESS' | 'NONE'
  quantity: number
  unit: Unit
  pieceName: string | null
  grams: number | null
  macros: Macros
  problem: string | null
}

export interface ParsePreview {
  lines: ParsedLine[]
  total: Macros
  warnings: string[]
}

export interface Suggestion {
  name: string
  why: string | null
  meal: MealType
  batchFriendly: boolean
  ingredients: { foodId: string; foodName: string; quantity: number; unit: Unit; grams: number; macros: Macros }[]
  steps: string[]
  total: Macros
  dislikeNotes: string[]
}

export interface PortionRequest {
  memberId: string
  date: string
  meal: MealType
}

export interface CookRequest {
  recipeId: string
  mode: CookMode
  cookDate: string
  scale?: number | null
  portions: PortionRequest[]
}

export interface CookPreview {
  scale: number
  pot: Macros
  portions: { memberId: string; memberName: string; date: string; meal: MealType; share: number; macros: Macros; budgetKcal: number }[]
  spare: number
  potTooSmall: boolean
  blockers: string[]
  notes: string[]
}

export interface PortionLine {
  id: string
  cookId: string
  recipeId: string
  recipeName: string
  mode: CookMode
  memberId: string
  memberName: string
  date: string
  meal: MealType
  share: number
  units: number | null
  unitName: string | null
  planned: Macros
  status: PortionStatus
  counted: Macros
  replacementLabel: string | null
}

export interface CookSummary {
  id: string
  recipeId: string
  recipeName: string
  mode: CookMode
  cookDate: string
  scale: number
  spare: number
  totalUnits: number | null
  unitName: string | null
  portions: PortionLine[]
}

export interface MemberRef {
  id: string
  name: string
  me: boolean
}

export interface WeekView {
  start: string
  end: string
  members: MemberRef[]
  cooks: CookSummary[]
  portions: PortionLine[]
}

export interface ExtraLine {
  id: string
  meal: MealType
  kind: ExtraKind
  label: string
  macros: Macros
}

export interface Targets {
  kcal: number | null
  protein: number | null
  carbs: number | null
  fat: number | null
}

export interface Tip {
  meal: MealType
  text: string
  lowProtein: boolean
}

export interface DayView {
  date: string
  countsAsEaten: boolean
  targets: Targets
  portions: PortionLine[]
  extras: ExtraLine[]
  total: Macros
  remaining: Macros | null
  tips: Tip[]
  whey: { scoops: number; macros: Macros } | null
  onPlan: boolean
}

export interface Estimate {
  preset?: OutsideMealKey | null
  size?: Size | null
  label?: string | null
  kcal?: number | null
  protein?: number | null
  carbs?: number | null
  fat?: number | null
}

export interface Preset {
  key: OutsideMealKey
  label: string
  normal: Macros
}

export interface Option {
  key: string
  label: string
}

export interface FoodProfile {
  rules: string[]
  dislikes: string[]
  activityLevel: string
  goalPacePct: number | null
  goal: string
  targets: Targets
  suggestion: {
    targets: { kcal: number; protein: number; carbs: number; fat: number }
    restingKcal: number
    maintenanceKcal: number
    adjustmentKcal: number
    weightKg: number
    notes: string[]
  } | null
  suggestionMissing: string | null
  ruleOptions: Option[]
  activityOptions: Option[]
}

export interface ShoppingItem {
  key: string
  name: string
  category: string
  amount: string
  recipes: string[]
  note: string | null
  checked: boolean
}

export interface ShoppingListView {
  weekStart: string
  items: ShoppingItem[]
  extras: { id: string; label: string; checked: boolean }[]
  cooks: number
}

export const food = {
  foods: (q: string) => request<Food[]>('GET', `/api/foods?q=${encodeURIComponent(q)}`),
  addFood: (f: Omit<Food, 'id' | 'aliases' | 'custom' | 'gramsPerMl'>) => request<Food>('POST', '/api/foods', f),

  recipes: () => request<RecipeSummary[]>('GET', '/api/recipes'),
  recipe: (id: string) => request<Recipe>('GET', `/api/recipes/${id}`),
  createRecipe: (r: RecipeInput) => request<Recipe>('POST', '/api/recipes', r),
  updateRecipe: (id: string, r: RecipeInput) => request<Recipe>('PUT', `/api/recipes/${id}`, r),
  deleteRecipe: (id: string) => request<void>('DELETE', `/api/recipes/${id}`),
  parse: (text: string) => request<ParsePreview>('POST', '/api/recipes/parse', { text }),
  suggest: (meal: MealType, days: number, note: string) =>
    request<{ suggestions: Suggestion[]; dropped: number }>('POST', '/api/recipes/suggest', { meal, days, note }),

  week: (date: string) => request<WeekView>('GET', `/api/food/week?date=${date}`),
  previewCook: (c: CookRequest) => request<CookPreview>('POST', '/api/food/cooks/preview', c),
  createCook: (c: CookRequest) => request<CookSummary>('POST', '/api/food/cooks', c),
  deleteCook: (id: string) => request<void>('DELETE', `/api/food/cooks/${id}`),
  setUnits: (id: string, totalUnits: number | null, unitName: string | null) =>
    request<CookSummary>('PUT', `/api/food/cooks/${id}/units`, { totalUnits, unitName }),

  day: (date: string) => request<DayView>('GET', `/api/food/day/${date}`),
  declare: (portionId: string, status: PortionStatus, replacement?: Estimate) =>
    request<PortionLine>('PUT', `/api/food/portions/${portionId}`, { status, replacement }),
  addExtra: (e: { date: string; meal: MealType; foodId?: string; quantity?: number; unit?: Unit; estimate?: Estimate }) =>
    request<ExtraLine>('POST', '/api/food/extras', e),
  deleteExtra: (id: string) => request<void>('DELETE', `/api/food/extras/${id}`),
  addWhey: (date: string) => request<ExtraLine>('POST', `/api/food/day/${date}/whey`),
  presets: () => request<Preset[]>('GET', '/api/food/outside-meals'),

  profile: () => request<FoodProfile>('GET', '/api/food/profile'),
  saveProfile: (p: { rules: string[]; dislikes: string[]; activityLevel: string; goalPacePct: number | null }) =>
    request<FoodProfile>('PUT', '/api/food/profile', p),
  setTargets: (t: Targets) => request<FoodProfile>('PUT', '/api/food/targets', t),
  acceptSuggested: () => request<FoodProfile>('POST', '/api/food/targets/accept-suggested'),

  shopping: (week: string) => request<ShoppingListView>('GET', `/api/shopping?week=${week}`),
  check: (week: string, key: string, checked: boolean) => request<void>('PUT', '/api/shopping/checks', { week, key, checked }),
  addShoppingExtra: (week: string, label: string) =>
    request<{ id: string; label: string; checked: boolean }>('POST', '/api/shopping/extras', { week, label }),
  checkShoppingExtra: (id: string, checked: boolean) => request<unknown>('PUT', `/api/shopping/extras/${id}`, { checked }),
  deleteShoppingExtra: (id: string) => request<void>('DELETE', `/api/shopping/extras/${id}`),
}

// ---- display helpers (pure, unit-tested) ----

export const mealLabel: Record<MealType, string> = {
  BREAKFAST: 'Breakfast',
  LUNCH: 'Lunch',
  DINNER: 'Dinner',
  SNACK: 'Snack',
}

export const statusLabel: Record<PortionStatus, string> = {
  PLANNED: 'As planned',
  MORE: 'A bit more',
  LESS: 'A bit less',
  SKIPPED: 'Skipped',
  SWAPPED: 'Swapped',
  ATE_OUT: 'Ate out',
}

export const unitLabel: Record<Unit, string> = {
  G: 'g', KG: 'kg', ML: 'ml', L: 'l', TSP: 'tsp', TBSP: 'tbsp', CUP: 'cup', PIECE: 'pc',
}

/** "40%" or "14.7%" */
export function percent(share: number): string {
  return `${Number((share * 100).toFixed(1))}%`
}

/** "650 kcal · 45 g protein" */
export function macroLine(m: Macros): string {
  return `${Math.round(m.kcal)} kcal · ${Math.round(m.protein)} g protein`
}

/** "2 eggs", "1 can", "300 g" */
export function quantityText(quantity: number, unit: Unit, pieceName: string | null): string {
  const q = Number(quantity.toFixed(2))
  if (unit === 'PIECE') {
    const name = pieceName ?? 'piece'
    return `${q} ${q === 1 || q < 1 ? name : name.endsWith('s') ? name : `${name}s`}`
  }
  return `${q} ${unitLabel[unit]}`
}

/** Monday of the week containing the date, as YYYY-MM-DD (local time). */
export function mondayOf(iso: string): string {
  const [y, m, d] = iso.split('-').map(Number)
  const date = new Date(y, m - 1, d)
  const offset = (date.getDay() + 6) % 7
  date.setDate(date.getDate() - offset)
  return toIso(date)
}

export function addDays(iso: string, n: number): string {
  const [y, m, d] = iso.split('-').map(Number)
  const date = new Date(y, m - 1, d)
  date.setDate(date.getDate() + n)
  return toIso(date)
}

function toIso(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

/** "Mon 2" */
export function dayLabel(iso: string): string {
  const [y, m, d] = iso.split('-').map(Number)
  return new Date(y, m - 1, d).toLocaleDateString(undefined, { weekday: 'short', day: 'numeric' })
}

/** Portions for a batch: every chosen person, every chosen day, one meal. */
export function batchPortions(memberIds: string[], days: string[], meal: MealType): PortionRequest[] {
  return days.flatMap((date) => memberIds.map((memberId) => ({ memberId, date, meal })))
}

const SPOON_ML: Partial<Record<Unit, number>> = { TSP: 5, TBSP: 15, CUP: 240, ML: 1, L: 1000 }

/**
 * Grams of a food in a quantity, for the live preview while editing a recipe. The server repeats this
 * calculation (Unit.toGrams) and its numbers are the ones saved and shown everywhere else.
 */
export function gramsOf(f: Pick<Food, 'gramsPerPiece' | 'gramsPerMl'>, quantity: number, unit: Unit): number | null {
  if (unit === 'G') return quantity
  if (unit === 'KG') return quantity * 1000
  if (unit === 'PIECE') return f.gramsPerPiece ? quantity * f.gramsPerPiece : null
  return quantity * (SPOON_ML[unit] ?? 1) * (f.gramsPerMl ?? 1)
}

export function macrosOf(f: Food, grams: number): Macros {
  const k = grams / 100
  return { kcal: f.kcal * k, protein: f.protein * k, carbs: f.carbs * k, fat: f.fat * k }
}

export function sumMacros(list: Macros[]): Macros {
  return list.reduce((a, m) => ({ kcal: a.kcal + m.kcal, protein: a.protein + m.protein, carbs: a.carbs + m.carbs, fat: a.fat + m.fat }),
    { kcal: 0, protein: 0, carbs: 0, fat: 0 })
}

export const categoryLabel: Record<string, string> = {
  PRODUCE: 'Fruit and vegetables', MEAT_FISH: 'Meat and fish', DAIRY_EGGS: 'Dairy and eggs',
  GRAINS_BREAD: 'Grains and bread', LEGUMES: 'Beans and lentils', PANTRY: 'Cupboard', FROZEN: 'Frozen',
  SUPPLEMENTS: 'Supplements', OTHER: 'Other',
}
