import { useEffect, useState, type FormEvent } from 'react'
import { training, type TimeSlot, type TrainingSettings } from '../../lib/training'
import { slotLabel } from '../../lib/format'

export function TrainingSettingsForm() {
  const [s, setS] = useState<TrainingSettings | null>(null)
  const [message, setMessage] = useState<string | null>(null)

  useEffect(() => {
    training.settings().then(setS)
  }, [])

  if (!s) return null

  const save = async (e: FormEvent) => {
    e.preventDefault()
    try {
      setS(await training.saveSettings({ ...s, bedtime: s.bedtime.slice(0, 5) }))
      setMessage('Saved')
    } catch (err) {
      setMessage(err instanceof Error ? err.message : 'Could not save')
    }
  }

  return (
    <form className="card" onSubmit={save}>
      <h2>Training and supplements</h2>
      <label>
        Usual training time
        <select value={s.defaultTimeSlot ?? ''} onChange={(e) => setS({ ...s, defaultTimeSlot: (e.target.value || null) as TimeSlot | null })}>
          <option value="">Guess from the clock</option>
          {(Object.keys(slotLabel) as TimeSlot[]).map((k) => <option key={k} value={k}>{slotLabel[k]}</option>)}
        </select>
      </label>
      <div className="row">
        <label>
          Usual bedtime
          <input type="time" value={s.bedtime.slice(0, 5)} onChange={(e) => setS({ ...s, bedtime: e.target.value })} required />
        </label>
        <label>
          Daily step goal
          <input inputMode="numeric" value={s.dailyStepTarget}
            onChange={(e) => setS({ ...s, dailyStepTarget: parseInt(e.target.value, 10) || 0 })} />
        </label>
      </div>
      <label className="check">
        <input type="checkbox" checked={s.takesCreatine} onChange={(e) => setS({ ...s, takesCreatine: e.target.checked })} />
        Creatine monohydrate, 3–5 g a day (daily check-off)
      </label>
      <label className="check">
        <input type="checkbox" checked={s.usesCaffeine} onChange={(e) => setS({ ...s, usesCaffeine: e.target.checked })} />
        Caffeine before training (warns within 8 hours of bedtime)
      </label>
      <button className="primary" type="submit">Save</button>
      {message && <p className="muted">{message}</p>}
    </form>
  )
}
