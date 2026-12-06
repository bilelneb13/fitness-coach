import { useEffect, useState } from 'react'
import { api, type EntriesView, type Household } from '../lib/api'
import { daysAgo, isoDate } from '../lib/dates'
import { goalLabel } from './labels'

export function HouseholdView() {
  const [household, setHousehold] = useState<Household | null>(null)
  const [shared, setShared] = useState<Record<string, EntriesView>>({})

  useEffect(() => {
    ;(async () => {
      const h = await api.household()
      setHousehold(h)
      const views: Record<string, EntriesView> = {}
      for (const m of h.members.filter((m) => !m.me)) {
        views[m.id] = await api.bodyEntries(m.id, daysAgo(29), isoDate())
      }
      setShared(views)
    })()
  }, [])

  if (!household) return <p className="muted">Loading…</p>

  const newCode = async () => setHousehold(await api.newInviteCode())

  return (
    <section>
      <div className="card">
        <h2>{household.name}</h2>
        <ul className="members">
          {household.members.map((m) => (
            <li key={m.id}>
              <strong>{m.displayName}</strong> {m.me && <span className="muted">(you)</span>}
              <span className="muted"> · {goalLabel[m.goal]}</span>
            </li>
          ))}
        </ul>
        {household.members.length < 2 && (
          <>
            <p>Invite your partner with this code:</p>
            <p className="code">{household.inviteCode}</p>
            <button onClick={newCode}>Make a new code</button>
          </>
        )}
      </div>
      {household.members
        .filter((m) => !m.me)
        .map((m) => {
          const view = shared[m.id]
          const latest = view?.entries.at(-1)
          return (
            <div className="card" key={m.id}>
              <h2>{m.displayName}'s progress</h2>
              {!view || (!view.visible.weight && !view.visible.measurements) ? (
                <p className="muted">{m.displayName} keeps body data private.</p>
              ) : latest ? (
                <p>
                  Latest ({latest.date}): {latest.weightKg != null && `${latest.weightKg} kg `}
                  {latest.waistCm != null && `· waist ${latest.waistCm} cm`}
                </p>
              ) : (
                <p className="muted">Nothing shared in the last 30 days.</p>
              )}
            </div>
          )
        })}
    </section>
  )
}
