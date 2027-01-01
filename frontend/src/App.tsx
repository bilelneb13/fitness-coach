import { useEffect, useState } from 'react'
import { api, ApiError, type Profile } from './lib/api'
import { AuthScreen } from './screens/AuthScreen'
import { HomeScreen } from './screens/HomeScreen'
import { SetupScreen } from './screens/setup/SetupScreen'

export function App() {
  const [me, setMe] = useState<Profile | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    ;(async () => {
      try {
        await api.csrf()
        setMe(await api.me())
      } catch (e) {
        if (!(e instanceof ApiError && e.status === 401)) setError('Could not reach the server')
      } finally {
        setLoading(false)
      }
    })()
  }, [])

  const logout = async () => {
    await api.logout()
    await api.csrf()
    setMe(null)
  }

  if (loading) return <main className="center">Loading…</main>
  if (error) return <main className="center error">{error}</main>
  if (!me) return <AuthScreen onSignedIn={setMe} />
  if (!me.setupDone) return <SetupScreen me={me} onDone={setMe} />
  return <HomeScreen me={me} onProfileChange={setMe} onLogout={logout} />
}
