import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { api, type BodyEntry, type Profile } from '../lib/api'
import { daysAgo, isoDate } from '../lib/dates'

function toNumber(s: string): number | null {
  const n = parseFloat(s.replace(',', '.'))
  return Number.isFinite(n) ? n : null
}

export function BodyLog({ me }: { me: Profile }) {
  const [date, setDate] = useState(isoDate())
  const [weight, setWeight] = useState('')
  const [waist, setWaist] = useState('')
  const [hips, setHips] = useState('')
  const [entries, setEntries] = useState<BodyEntry[]>([])
  const [message, setMessage] = useState<string | null>(null)

  const load = useCallback(async () => {
    const view = await api.bodyEntries(me.id, daysAgo(29), isoDate())
    setEntries(view.entries.slice().reverse())
  }, [me.id])

  useEffect(() => {
    load()
  }, [load])

  const save = async (e: FormEvent) => {
    e.preventDefault()
    setMessage(null)
    try {
      await api.logBody(date, { weightKg: toNumber(weight), waistCm: toNumber(waist), hipsCm: toNumber(hips) })
      setWeight('')
      setWaist('')
      setHips('')
      setMessage('Saved')
      await load()
    } catch (err) {
      setMessage(err instanceof Error ? err.message : 'Could not save')
    }
  }

  return (
    <section>
      <form className="card" onSubmit={save}>
        <h2>Log body data</h2>
        <p className="muted">Weigh in when you can. Skipping a day is fine: the trend handles gaps.</p>
        <label>
          Date
          <input type="date" value={date} max={isoDate()} onChange={(e) => setDate(e.target.value)} required />
        </label>
        <div className="row">
          <label>
            Weight (kg)
            <input inputMode="decimal" value={weight} onChange={(e) => setWeight(e.target.value)} />
          </label>
          <label>
            Waist (cm)
            <input inputMode="decimal" value={waist} onChange={(e) => setWaist(e.target.value)} />
          </label>
          <label>
            Hips (cm)
            <input inputMode="decimal" value={hips} onChange={(e) => setHips(e.target.value)} />
          </label>
        </div>
        <button className="primary" type="submit">Save</button>
        {message && <p className="muted">{message}</p>}
        <p className="muted small">Private to you unless you share it in Profile.</p>
      </form>
      <div className="card">
        <h2>Last 30 days</h2>
        {entries.length === 0 && <p className="muted">Nothing logged yet.</p>}
        <ul className="entries">
          {entries.map((e) => (
            <li key={e.date}>
              <span>{e.date}</span>
              <span>{e.weightKg != null ? `${e.weightKg} kg` : ''}</span>
              <span>{e.waistCm != null ? `waist ${e.waistCm}` : ''}</span>
              <span>{e.hipsCm != null ? `hips ${e.hipsCm}` : ''}</span>
            </li>
          ))}
        </ul>
      </div>
    </section>
  )
}
