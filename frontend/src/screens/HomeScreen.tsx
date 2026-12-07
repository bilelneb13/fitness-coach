import { useState } from 'react'
import type { Profile } from '../lib/api'
import { BodyLog } from './BodyLog'
import { HouseholdView } from './HouseholdView'
import { ProfileForm } from './ProfileForm'
import { FoodSettingsForm } from './food/FoodSettingsForm'
import { FoodTab } from './food/FoodTab'
import { CheckinBanner } from './progress/CheckinBanner'
import { ProgressTab } from './progress/ProgressTab'
import { CheckinCard } from './training/CheckinCard'
import { TrainingSettingsForm } from './training/TrainingSettingsForm'
import { TrainingTab } from './training/TrainingTab'

type Tab = 'today' | 'food' | 'train' | 'progress' | 'profile'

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
        {tab === 'today' && (
          <>
            <CheckinBanner onOpen={() => setTab('progress')} />
            <CheckinCard />
            <BodyLog me={me} />
          </>
        )}
        {tab === 'food' && <FoodTab />}
        {tab === 'train' && <TrainingTab />}
        {tab === 'progress' && <ProgressTab />}
        {tab === 'profile' && (
          <>
            <ProfileForm me={me} onSaved={onProfileChange} />
            <FoodSettingsForm />
            <TrainingSettingsForm />
            <HouseholdView />
          </>
        )}
      </main>
      <nav className="tabs">
        <button className={tab === 'today' ? 'active' : ''} onClick={() => setTab('today')}>Today</button>
        <button className={tab === 'food' ? 'active' : ''} onClick={() => setTab('food')}>Food</button>
        <button className={tab === 'train' ? 'active' : ''} onClick={() => setTab('train')}>Train</button>
        <button className={tab === 'progress' ? 'active' : ''} onClick={() => setTab('progress')}>Progress</button>
        <button className={tab === 'profile' ? 'active' : ''} onClick={() => setTab('profile')}>Profile</button>
      </nav>
    </div>
  )
}
