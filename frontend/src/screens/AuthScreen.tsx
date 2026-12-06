import { useState, type FormEvent } from 'react'
import { api, type Profile } from '../lib/api'

type Mode = 'login' | 'create' | 'join'

export function AuthScreen({ onSignedIn }: { onSignedIn: (p: Profile) => void }) {
  const [mode, setMode] = useState<Mode>('login')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [displayName, setDisplayName] = useState('')
  const [householdName, setHouseholdName] = useState('')
  const [inviteCode, setInviteCode] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const profile =
        mode === 'login'
          ? await api.login(email, password)
          : await api.register({
              email,
              password,
              displayName,
              householdName: mode === 'create' ? householdName : undefined,
              inviteCode: mode === 'join' ? inviteCode : undefined,
            })
      await api.csrf() // the token rotates with the new session
      onSignedIn(profile)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong')
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="auth">
      <h1>Coach</h1>
      <div className="segmented">
        <button className={mode === 'login' ? 'active' : ''} onClick={() => setMode('login')}>Sign in</button>
        <button className={mode === 'create' ? 'active' : ''} onClick={() => setMode('create')}>New household</button>
        <button className={mode === 'join' ? 'active' : ''} onClick={() => setMode('join')}>Join with code</button>
      </div>
      <form onSubmit={submit} className="card">
        {mode !== 'login' && (
          <label>
            Your name
            <input value={displayName} onChange={(e) => setDisplayName(e.target.value)} required maxLength={60} />
          </label>
        )}
        {mode === 'create' && (
          <label>
            Household name (optional)
            <input value={householdName} onChange={(e) => setHouseholdName(e.target.value)} maxLength={80} />
          </label>
        )}
        {mode === 'join' && (
          <label>
            Invite code
            <input value={inviteCode} onChange={(e) => setInviteCode(e.target.value)} required autoCapitalize="characters" />
          </label>
        )}
        <label>
          Email
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required autoComplete="email" />
        </label>
        <label>
          Password {mode !== 'login' && <small>(at least 10 characters)</small>}
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
            minLength={mode === 'login' ? undefined : 10}
            autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
          />
        </label>
        {error && <p className="error">{error}</p>}
        <button type="submit" className="primary" disabled={busy}>
          {mode === 'login' ? 'Sign in' : 'Create account'}
        </button>
      </form>
    </main>
  )
}
