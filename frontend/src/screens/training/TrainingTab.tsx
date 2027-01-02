import { useCallback, useEffect, useState } from 'react'
import { training, type Program, type TrainingToday } from '../../lib/training'
import { ProgramEditor } from './ProgramEditor'
import { ProgramSetup } from './ProgramSetup'
import { SessionScreen } from './session/SessionScreen'
import { TrainingHome } from './TrainingHome'

type View = { kind: 'home' } | { kind: 'session'; id: string } | { kind: 'setup' } | { kind: 'edit'; program: Program }

export function TrainingTab() {
  const [view, setView] = useState<View>({ kind: 'home' })
  const [today, setToday] = useState<TrainingToday | null>(null)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(async () => {
    try {
      const t = await training.today()
      setToday(t)
      setError(null)
      if (t.openSession) setView({ kind: 'session', id: t.openSession.id })
    } catch {
      setError('Could not load training')
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const home = () => {
    setView({ kind: 'home' })
    load()
  }

  if (error) return <p className="error">{error}</p>
  if (!today) return <p className="muted">Loading…</p>

  switch (view.kind) {
    case 'session':
      return <SessionScreen id={view.id} onDone={home} />
    case 'setup':
      return <ProgramSetup onDone={home} onCancel={today.program ? home : undefined} />
    case 'edit':
      return <ProgramEditor program={view.program} onDone={home} />
    default:
      return (
        <TrainingHome
          today={today}
          onOpen={(id) => { setView({ kind: 'session', id }); window.scrollTo(0, 0) }}
          onStarted={(id) => setView({ kind: 'session', id })}
          onSetup={() => setView({ kind: 'setup' })}
          onEdit={(program) => setView({ kind: 'edit', program })}
          onChanged={load}
        />
      )
  }
}
