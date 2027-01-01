// Thin client for the backend. The session lives in an HttpOnly cookie; for every
// state-changing request we echo the XSRF-TOKEN cookie back in the X-XSRF-TOKEN header.

import type { TimeSlot } from './training'

export type Goal = 'FAT_LOSS' | 'RECOMP' | 'MUSCLE_GAIN' | 'MAINTENANCE'
export type CoachTone = 'SUPPORTIVE' | 'DIRECT' | 'TOUGH_LOVE'
export type Experience = 'NEW' | 'SOME' | 'EXPERIENCED'
export type Sex = 'FEMALE' | 'MALE'

export interface Profile {
  id: string
  email: string
  displayName: string
  goal: Goal
  sex: Sex | null
  birthYear: number | null
  heightCm: number | null
  timezone: string
  coachTone: CoachTone
  sharing: { weight: boolean; measurements: boolean }
  experience: Experience | null
  /** Days a week they want to train. */
  trainingDays: number | null
  setupDone: boolean
}

export interface SetupAnswers {
  goal?: Goal
  experience?: Experience
  trainingDays?: number
  defaultTimeSlot?: TimeSlot
}

export interface MemberSummary {
  id: string
  displayName: string
  goal: Goal
  me: boolean
}

export interface Household {
  id: string
  name: string
  inviteCode: string
  members: MemberSummary[]
}

export interface BodyEntry {
  date: string
  weightKg: number | null
  waistCm: number | null
  hipsCm: number | null
}

export interface EntriesView {
  memberId: string
  visible: { weight: boolean; measurements: boolean }
  entries: BodyEntry[]
}

export class ApiError extends Error {
  constructor(
    public readonly status: number,
    message: string,
  ) {
    super(message)
  }
}

export function readCookie(name: string, cookieString: string = document.cookie): string | null {
  for (const part of cookieString.split(';')) {
    const [key, ...rest] = part.trim().split('=')
    if (key === name) return decodeURIComponent(rest.join('='))
  }
  return null
}

export async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (method !== 'GET') {
    const token = readCookie('XSRF-TOKEN')
    if (token) headers['X-XSRF-TOKEN'] = token
  }
  const res = await fetch(path, {
    method,
    headers,
    credentials: 'same-origin',
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  if (!res.ok) {
    let message = res.statusText || `Request failed (${res.status})`
    try {
      const problem = await res.json()
      if (problem?.detail) message = problem.detail
    } catch {
      // no JSON body
    }
    throw new ApiError(res.status, message)
  }
  if (res.status === 204) return undefined as T
  return (await res.json()) as T
}

export const api = {
  csrf: () => request<{ headerName: string }>('GET', '/api/auth/csrf'),
  me: () => request<Profile>('GET', '/api/me'),
  login: (email: string, password: string) => request<Profile>('POST', '/api/auth/login', { email, password }),
  register: (data: { email: string; password: string; displayName: string; householdName?: string; inviteCode?: string }) =>
    request<Profile>('POST', '/api/auth/register', data),
  logout: () => request<void>('POST', '/api/auth/logout'),
  household: () => request<Household>('GET', '/api/household'),
  newInviteCode: () => request<Household>('POST', '/api/household/invite-code'),
  updateProfile: (p: Omit<Profile, 'id' | 'email' | 'setupDone'>) => request<Profile>('PUT', '/api/profile', p),
  /** Answers to the first-run questions. What is left out stays as it is. */
  answerSetup: (a: SetupAnswers) => request<Profile>('PUT', '/api/setup', a),
  finishSetup: () => request<Profile>('POST', '/api/setup/done'),
  logBody: (date: string, entry: Omit<BodyEntry, 'date'>) => request<BodyEntry>('PUT', `/api/body-entries/${date}`, entry),
  deleteBody: (date: string) => request<void>('DELETE', `/api/body-entries/${date}`),
  bodyEntries: (memberId: string, from: string, to: string) =>
    request<EntriesView>('GET', `/api/members/${memberId}/body-entries?from=${from}&to=${to}`),
}
