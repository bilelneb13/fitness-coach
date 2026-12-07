// Types and calls for Phase 5: notifications, injury/illness/travel, the couple dashboard and the food AI.
import { request } from './api'
import type { Macros, ParsePreview } from './food'

// ---- notifications ----

export interface NotificationSettings {
  on: boolean
  quietStart: string
  quietEnd: string
  morningAt: string
  eveningAt: string
}

export interface PushConfig {
  publicKey: string
  devices: number
  settings: NotificationSettings
}

export const notifications = {
  config: () => request<PushConfig>('GET', '/api/notifications/config'),
  subscribe: (s: { endpoint: string; keys: { p256dh: string; auth: string } }) =>
    request<void>('POST', '/api/notifications/subscriptions', s),
  unsubscribe: (endpoint: string) => request<void>('POST', '/api/notifications/subscriptions/remove', { endpoint }),
  test: () => request<{ delivered: number }>('POST', '/api/notifications/test'),
  update: (s: NotificationSettings) => request<NotificationSettings>('PUT', '/api/notifications/settings', s),
}

/** The VAPID key comes as base64url; PushManager.subscribe wants bytes. */
export function base64UrlToBytes(s: string): Uint8Array<ArrayBuffer> {
  const padded = s.replace(/-/g, '+').replace(/_/g, '/') + '='.repeat((4 - (s.length % 4)) % 4)
  const raw = atob(padded)
  const out = new Uint8Array(new ArrayBuffer(raw.length))
  for (let i = 0; i < raw.length; i++) out[i] = raw.charCodeAt(i)
  return out
}

/** "07:45:00" from the API to "07:45" for a time input, and back. */
export const hhmm = (t: string) => t.slice(0, 5)

export type PushSupport = 'ok' | 'install-first' | 'unsupported'

/** iPhones only allow web push for apps added to the home screen. */
export function pushSupport(nav: Navigator = navigator, win: Window = window): PushSupport {
  const hasApis = 'serviceWorker' in nav && 'PushManager' in win && 'Notification' in win
  const ios = /iPad|iPhone|iPod/.test(nav.userAgent)
  const standalone = win.matchMedia?.('(display-mode: standalone)').matches || (nav as { standalone?: boolean }).standalone === true
  if (ios && !standalone) return 'install-first'
  return hasApis ? 'ok' : 'unsupported'
}

// ---- life events ----

export type LifeEventKind = 'INJURY' | 'ILLNESS' | 'TRAVEL'
export interface Option { key: string; label: string }
export interface LifeOptions { areas: Option[]; injuryAnswers: Option[]; illnessAnswers: Option[]; gyms: Option[] }

export interface StartLifeEvent {
  kind: LifeEventKind
  area?: string
  pain?: number
  painType?: 'SHARP' | 'DULL'
  answers?: string[]
  until?: string
  gym?: string
  note?: string
}

export interface LifeEvent {
  id: string | null
  kind: LifeEventKind
  startedOn: string
  until: string | null
  area: string | null
  areaLabel: string | null
  pain: number | null
  seeProfessional: boolean
  redFlags: string[]
  affected: { exerciseId: string; exerciseName: string; swaps: string[] }[]
  plan: string[]
  lightSessionOk: boolean
  canEatAtMaintenance: boolean
  eatingAtMaintenance: boolean
  coachNote: string | null
  note: string | null
}

export const lifeEvents = {
  options: () => request<LifeOptions>('GET', '/api/life-events/options'),
  active: () => request<LifeEvent[]>('GET', '/api/life-events/active'),
  preview: (e: StartLifeEvent) => request<LifeEvent>('POST', '/api/life-events/preview', e),
  start: (e: StartLifeEvent) => request<LifeEvent>('POST', '/api/life-events', e),
  maintenance: (id: string) => request<LifeEvent>('POST', `/api/life-events/${id}/maintenance`),
  end: (id: string) => request<{ message: string }>('POST', `/api/life-events/${id}/end`),
}

export function lifeEventTitle(e: LifeEvent): string {
  switch (e.kind) {
    case 'INJURY': return `${e.areaLabel ?? 'Injury'}${e.pain != null ? `, pain ${e.pain}/10` : ''}`
    case 'ILLNESS': return 'Ill'
    case 'TRAVEL': return e.until ? `Away until ${shortDate(e.until)}` : 'Away'
  }
}

export function shortDate(iso: string): string {
  const [y, m, d] = iso.split('-').map(Number)
  return new Date(Date.UTC(y, m - 1, d)).toLocaleDateString('en-GB', { weekday: 'short', day: 'numeric', month: 'short', timeZone: 'UTC' })
}

// ---- couple dashboard ----

export type WinKind = 'SESSION' | 'BEST' | 'WEEK_DONE' | 'STREAK'

export interface MemberWeek {
  id: string
  name: string
  me: boolean
  sessionsDone: number
  sessionsPlanned: number | null
  warmupsDone: number
  cardioDone: number
  cardioPlanned: number
  weekStreak: number
  checkinStreak: number
}

export interface FeedItem { date: string; memberId: string; memberName: string; me: boolean; kind: WinKind; text: string }

export interface Dashboard {
  weekStart: string
  members: MemberWeek[]
  goal: { done: number; target: number }
  feed: FeedItem[]
}

export const dashboard = () => request<Dashboard>('GET', '/api/household/dashboard')

/** "Today", "Yesterday" or "Mon 30 Nov". */
export function feedDay(iso: string, today: string): string {
  if (iso === today) return 'Today'
  const t = new Date(`${today}T00:00:00Z`)
  t.setUTCDate(t.getUTCDate() - 1)
  if (iso === t.toISOString().slice(0, 10)) return 'Yesterday'
  return shortDate(iso)
}

export function feedLine(f: FeedItem): string {
  return `${f.me ? 'You' : f.memberName} ${f.text}`
}

// ---- food AI ----

export interface MealEstimate {
  label: string
  lines: { name: string; amount: string; macros: Macros }[]
  total: Macros
  doubt: string | null
}

export interface RecipeImport {
  name: string
  sourceUrl: string
  servings: string | null
  ingredientsText: string
  steps: string | null
  byAi: boolean
  preview: ParsePreview
}

export const foodAi = {
  estimate: (b: { text?: string; image?: string; mediaType?: string }) =>
    request<MealEstimate>('POST', '/api/food/estimate', b),
  importRecipe: (url: string) => request<RecipeImport>('POST', '/api/recipes/import', { url }),
}

/** Shrink a phone photo to a JPEG of at most `max` px on its long side, as base64 without the data: prefix. */
export async function photoToJpeg(file: File, max = 1280): Promise<string> {
  const bitmap = await createImageBitmap(file)
  const scale = Math.min(1, max / Math.max(bitmap.width, bitmap.height))
  const canvas = document.createElement('canvas')
  canvas.width = Math.round(bitmap.width * scale)
  canvas.height = Math.round(bitmap.height * scale)
  canvas.getContext('2d')!.drawImage(bitmap, 0, 0, canvas.width, canvas.height)
  const url = canvas.toDataURL('image/jpeg', 0.82)
  return url.slice(url.indexOf(',') + 1)
}
