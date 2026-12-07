import { useEffect, useState } from 'react'
import {
  base64UrlToBytes, hhmm, notifications, pushSupport,
  type NotificationSettings, type PushConfig,
} from '../../lib/motivation'

/** Profile: turn on push on this device, pick the times, send a test. At most 3 a day, never in quiet hours. */
export function NotificationSettingsCard() {
  const [config, setConfig] = useState<PushConfig | null>(null)
  const [form, setForm] = useState<NotificationSettings | null>(null)
  const [thisDevice, setThisDevice] = useState<PushSubscription | null>(null)
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const support = pushSupport()

  const load = async () => {
    const c = await notifications.config()
    setConfig(c)
    setForm({ ...c.settings, quietStart: hhmm(c.settings.quietStart), quietEnd: hhmm(c.settings.quietEnd),
      morningAt: hhmm(c.settings.morningAt), eveningAt: hhmm(c.settings.eveningAt) })
    if (support === 'ok') {
      const reg = await navigator.serviceWorker.getRegistration()
      setThisDevice((await reg?.pushManager.getSubscription()) ?? null)
    }
  }

  useEffect(() => { load().catch(() => setError('Could not load notification settings')) }, [])

  const run = async (fn: () => Promise<void>) => {
    setBusy(true); setError(null); setMessage(null)
    try { await fn() } catch (e) { setError(e instanceof Error ? e.message : 'Something went wrong') } finally { setBusy(false) }
  }

  const enable = () => run(async () => {
    if (!config) return
    const permission = await Notification.requestPermission()
    if (permission !== 'granted') {
      throw new Error('Notifications are blocked for this site. Allow them in your browser settings, then try again.')
    }
    const reg = await navigator.serviceWorker.ready
    const sub = await reg.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: base64UrlToBytes(config.publicKey) })
    const json = sub.toJSON()
    await notifications.subscribe({ endpoint: sub.endpoint, keys: { p256dh: json.keys!.p256dh, auth: json.keys!.auth } })
    setThisDevice(sub)
    setMessage('This device will get notifications.')
    await load()
  })

  const disable = () => run(async () => {
    if (!thisDevice) return
    await notifications.unsubscribe(thisDevice.endpoint)
    await thisDevice.unsubscribe()
    setThisDevice(null)
    await load()
  })

  const test = () => run(async () => {
    const r = await notifications.test()
    setMessage(r.delivered > 0 ? `Sent to ${r.delivered} device${r.delivered === 1 ? '' : 's'}.` : 'No device took it. Turn notifications off and on again on this device.')
  })

  const save = () => run(async () => {
    if (!form) return
    await notifications.update(form)
    setMessage('Saved.')
  })

  if (!config || !form) return error ? <div className="card"><p className="error small">{error}</p></div> : null
  const set = (patch: Partial<NotificationSettings>) => setForm({ ...form, ...patch })

  return (
    <div className="card">
      <h2>Notifications</h2>
      <p className="small muted">
        At most 3 a day: your plan in the morning, an evening nudge only if something's missing, a never-miss-twice
        reminder and the Sunday check-in. Nothing in quiet hours.
      </p>
      {support === 'install-first' && (
        <p className="small warn">On iPhone, add the app to your home screen first (Share, then Add to Home Screen), then open it from there to turn notifications on.</p>
      )}
      {support === 'unsupported' && <p className="small warn">This browser can't receive notifications.</p>}
      {support === 'ok' && (
        <div className="row wrap">
          {thisDevice
            ? <button disabled={busy} onClick={disable}>Turn off on this device</button>
            : <button className="primary" disabled={busy} onClick={enable}>Turn on for this device</button>}
          {config.devices > 0 && <button disabled={busy} onClick={test}>Send a test</button>}
        </div>
      )}
      <p className="small muted">
        {config.devices === 0 ? 'No device signed up yet.' : `${config.devices} device${config.devices === 1 ? '' : 's'} signed up.`}
      </p>
      <label className="check"><input type="checkbox" checked={form.on} onChange={(e) => set({ on: e.target.checked })} />Send me notifications</label>
      <div className="row">
        <label>Morning plan<input type="time" value={form.morningAt} onChange={(e) => set({ morningAt: e.target.value })} /></label>
        <label>Evening nudge<input type="time" value={form.eveningAt} onChange={(e) => set({ eveningAt: e.target.value })} /></label>
      </div>
      <div className="row">
        <label>Quiet from<input type="time" value={form.quietStart} onChange={(e) => set({ quietStart: e.target.value })} /></label>
        <label>Quiet until<input type="time" value={form.quietEnd} onChange={(e) => set({ quietEnd: e.target.value })} /></label>
      </div>
      <p className="small muted">The wording follows your coach tone in the profile above.</p>
      <button className="primary left" disabled={busy} onClick={save}>Save times</button>
      {message && <p className="small">{message}</p>}
      {error && <p className="error small">{error}</p>}
    </div>
  )
}
