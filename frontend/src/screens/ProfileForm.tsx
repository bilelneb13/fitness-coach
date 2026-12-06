import { useState, type FormEvent } from 'react'
import { api, type CoachTone, type Goal, type Profile, type Sex } from '../lib/api'
import { goalLabel, toneLabel } from './labels'

export function ProfileForm({ me, onSaved }: { me: Profile; onSaved: (p: Profile) => void }) {
  const [form, setForm] = useState(me)
  const [message, setMessage] = useState<string | null>(null)

  const set = <K extends keyof Profile>(key: K, value: Profile[K]) => setForm((f) => ({ ...f, [key]: value }))

  const save = async (e: FormEvent) => {
    e.preventDefault()
    setMessage(null)
    try {
      const { id: _id, email: _email, ...update } = form
      onSaved(await api.updateProfile(update))
      setMessage('Saved')
    } catch (err) {
      setMessage(err instanceof Error ? err.message : 'Could not save')
    }
  }

  return (
    <form className="card" onSubmit={save}>
      <h2>Profile</h2>
      <label>
        Name
        <input value={form.displayName} onChange={(e) => set('displayName', e.target.value)} required maxLength={60} />
      </label>
      <label>
        Goal
        <select value={form.goal} onChange={(e) => set('goal', e.target.value as Goal)}>
          {Object.entries(goalLabel).map(([k, v]) => (
            <option key={k} value={k}>{v}</option>
          ))}
        </select>
      </label>
      <div className="row">
        <label>
          Sex (for energy estimates)
          <select value={form.sex ?? ''} onChange={(e) => set('sex', (e.target.value || null) as Sex | null)}>
            <option value="">Not set</option>
            <option value="FEMALE">Female</option>
            <option value="MALE">Male</option>
          </select>
        </label>
        <label>
          Birth year
          <input
            inputMode="numeric"
            value={form.birthYear ?? ''}
            onChange={(e) => set('birthYear', e.target.value ? parseInt(e.target.value, 10) : null)}
          />
        </label>
        <label>
          Height (cm)
          <input
            inputMode="decimal"
            value={form.heightCm ?? ''}
            onChange={(e) => set('heightCm', e.target.value ? parseFloat(e.target.value) : null)}
          />
        </label>
      </div>
      <label>
        Coach tone
        <select value={form.coachTone} onChange={(e) => set('coachTone', e.target.value as CoachTone)}>
          {Object.entries(toneLabel).map(([k, v]) => (
            <option key={k} value={k}>{v}</option>
          ))}
        </select>
      </label>
      <label>
        Time zone
        <input value={form.timezone} onChange={(e) => set('timezone', e.target.value)} required />
      </label>
      <fieldset>
        <legend>Share with my household</legend>
        <label className="check">
          <input
            type="checkbox"
            checked={form.sharing.weight}
            onChange={(e) => set('sharing', { ...form.sharing, weight: e.target.checked })}
          />
          Weight
        </label>
        <label className="check">
          <input
            type="checkbox"
            checked={form.sharing.measurements}
            onChange={(e) => set('sharing', { ...form.sharing, measurements: e.target.checked })}
          />
          Waist and hips
        </label>
        <p className="muted small">Off by default. Your household only ever sees what you tick here.</p>
      </fieldset>
      <button className="primary" type="submit">Save</button>
      {message && <p className="muted">{message}</p>}
    </form>
  )
}
