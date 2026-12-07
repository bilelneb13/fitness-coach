import { describe, expect, it } from 'vitest'
import { base64UrlToBytes, feedDay, feedLine, hhmm, lifeEventTitle, pushSupport, type LifeEvent } from './motivation'

describe('motivation helpers', () => {
  it('decodes base64url VAPID keys', () => {
    expect(Array.from(base64UrlToBytes('AQID_-8'))).toEqual([1, 2, 3, 255, 239])
  })

  it('trims API times for time inputs', () => {
    expect(hhmm('07:45:00')).toBe('07:45')
  })

  it('labels feed days', () => {
    expect(feedDay('2026-12-07', '2026-12-07')).toBe('Today')
    expect(feedDay('2026-12-06', '2026-12-07')).toBe('Yesterday')
    expect(feedDay('2026-11-30', '2026-12-07')).toBe('Mon 30 Nov')
    expect(feedLine({ date: '', memberId: '', memberName: 'Sam', me: false, kind: 'BEST', text: 'set a new best on Squat' }))
      .toBe('Sam set a new best on Squat')
  })

  it('titles life events', () => {
    const base = { id: '1', startedOn: '2026-12-07', until: null, area: null, areaLabel: null, pain: null } as LifeEvent
    expect(lifeEventTitle({ ...base, kind: 'INJURY', areaLabel: 'Knee', pain: 3 })).toBe('Knee, pain 3/10')
    expect(lifeEventTitle({ ...base, kind: 'TRAVEL', until: '2026-12-12' })).toBe('Away until Sat 12 Dec')
  })

  it('asks iPhone users to install the app first', () => {
    const win = { matchMedia: () => ({ matches: false }), PushManager: {}, Notification: {} } as unknown as Window
    const iphone = { userAgent: 'Mozilla/5.0 (iPhone; CPU iPhone OS 18_0)', serviceWorker: {} } as unknown as Navigator
    expect(pushSupport(iphone, win)).toBe('install-first')
    const android = { userAgent: 'Mozilla/5.0 (Linux; Android 15)', serviceWorker: {} } as unknown as Navigator
    expect(pushSupport(android, win)).toBe('ok')
  })
})
