import { useState } from 'react'
import type { Profile } from '../lib/api'
import { BodyLog } from './BodyLog'
import { HouseholdView } from './HouseholdView'
import { ProfileForm } from './ProfileForm'

type Tab = 'today' | 'household' | 'profile'

interface Props {
  me: Profile
  onProfileChange: (p: Profile) => void
  onLogout: () => void
}

export function HomeScreen({ me, onProfileChange, onLogout }: Props) {
  const [tab, setTab] = useState<Tab>('today')
  return (
    <div className="shell">
      <header>
        <span>Hi {me.displayName}</span>
        <button className="link" onClick={onLogout}>Sign out</button>
      </header>
      <main>
        {tab === 'today' && <BodyLog me={me} />}
        {tab === 'household' && <HouseholdView />}
        {tab === 'profile' && <ProfileForm me={me} onSaved={onProfileChange} />}
      </main>
      <nav className="tabs">
        <button className={tab === 'today' ? 'active' : ''} onClick={() => setTab('today')}>Today</button>
        <button className={tab === 'household' ? 'active' : ''} onClick={() => setTab('household')}>Household</button>
        <button className={tab === 'profile' ? 'active' : ''} onClick={() => setTab('profile')}>Profile</button>
      </nav>
    </div>
  )
}
