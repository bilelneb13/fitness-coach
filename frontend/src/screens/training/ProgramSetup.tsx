import { useEffect, useState } from 'react'
import { training, type ImportPreview, type Template } from '../../lib/training'
import { ProgramForm, type Draft } from './ProgramForm'

const EXAMPLE = `Day 1 - Push
Bench press 4x6-8
Incline dumbbell press 3x8-12
Lateral raise 3x12-15
Triceps pushdown 3x10-12

Day 2 - Pull
Pull-ups 4x6-10
Barbell row 3x8-10
Face pull 3x15
Hammer curl 3x10-12`

function previewToDraft(p: ImportPreview): Draft {
  return {
    name: p.name,
    days: p.days.map((d) => ({
      name: d.name,
      cardioFinisher: d.cardioFinisher,
      slots: d.exercises.map((e) => ({
        exercise: e.match, typedName: e.typedName, guess: e.confidence === 'GUESS',
        sets: e.sets, repMin: e.repMin, repMax: e.repMax, restSeconds: e.restSeconds,
      })),
    })),
  }
}

/** Pick a template or import your own program. Replaces the current program (old sessions are kept). */
export function ProgramSetup({ onDone, onCancel, importOnly = false }: { onDone: () => void; onCancel?: () => void; importOnly?: boolean }) {
  const [templates, setTemplates] = useState<Template[]>([])
  const [mode, setMode] = useState<'choose' | 'import' | 'review'>(importOnly ? 'import' : 'choose')
  const [recommended, setRecommended] = useState<string | null>(null)
  const [text, setText] = useState('')
  const [draft, setDraft] = useState<Draft | null>(null)
  const [skipped, setSkipped] = useState<string[]>([])
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (importOnly) return
    Promise.all([training.templates(), training.recommended()])
      .then(([list, r]) => {
        setRecommended(r.templateKey)
        setTemplates([...list].sort((a, b) => Number(b.key === r.templateKey) - Number(a.key === r.templateKey)))
      })
      .catch(() => setError('Could not load the programs'))
  }, [importOnly])

  const adopt = async (key: string) => {
    try {
      await training.adoptTemplate(key)
      onDone()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save')
    }
  }

  const preview = async () => {
    setError(null)
    try {
      const p = await training.previewImport(text)
      if (p.days.length === 0) return setError('No exercises found. Write one per line, like "Bench press 4x6-8".')
      setDraft(previewToDraft(p))
      setSkipped(p.skippedLines)
      setMode('review')
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not read the program')
    }
  }

  if (mode === 'review' && draft) {
    return (
      <>
        <div className="card">
          <h2>Check your program</h2>
          <p className="muted small">Lines marked "Pick" did not match the library, and "guess" ones are close matches. Tap a name to change it.
            After saving, the coach checks the program and proposes improvements you can accept or ignore.</p>
          {skipped.length > 0 && <p className="warn small">Not understood: {skipped.join(' · ')}</p>}
        </div>
        <ProgramForm initial={draft} saveLabel="Save my program" onCancel={() => setMode('import')}
          onSave={async (input) => { await training.createProgram(input); onDone() }} />
      </>
    )
  }

  if (mode === 'import') {
    return (
      <section>
        <div className="card">
          <h2>Import your program</h2>
          <p className="muted small">Paste or type it: a line for each day's name, then one exercise per line with sets x reps.</p>
          <textarea rows={14} value={text} placeholder={EXAMPLE} onChange={(e) => setText(e.target.value)} />
          {error && <p className="error">{error}</p>}
          <div className="row">
            <button onClick={() => importOnly ? onCancel?.() : setMode('choose')}>Back</button>
            <button className="primary" onClick={preview} disabled={!text.trim()}>Read it</button>
          </div>
        </div>
      </section>
    )
  }

  return (
    <section>
      <div className="card">
        <h2>Your own program</h2>
        <p className="muted small">Bring the program you already follow. The coach suggests improvements; you accept or reject each one.</p>
        <button className="primary" onClick={() => setMode('import')}>Import my program</button>
      </div>
      {templates.map((t) => (
        <div className="card" key={t.key}>
          <div className="row spread">
            <h2>{t.name}</h2>
            {t.key === recommended && <span className="badge">Recommended for you</span>}
          </div>
          <p className="muted small">{t.description}</p>
          <details>
            <summary className="small">See the days</summary>
            {t.days.map((d) => (
              <p key={d.name} className="small"><strong>{d.name}</strong>{d.cardioFinisher ? ' (cardio finisher)' : ''}: {d.exercises.map((e) => e.name).join(', ')}</p>
            ))}
          </details>
          <button onClick={() => adopt(t.key)}>Start with this</button>
        </div>
      ))}
      {error && <p className="error">{error}</p>}
      {onCancel && <button onClick={onCancel}>Cancel</button>}
    </section>
  )
}
