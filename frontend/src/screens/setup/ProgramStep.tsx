import { useEffect, useState } from 'react'
import { ChevronDown } from 'lucide-react'
import { ExercisePhoto } from '../../components/ExercisePhoto'
import { Button } from '../../components/ui/Button'
import { training, type Program, type Template } from '../../lib/training'
import { ProgramSetup } from '../training/ProgramSetup'
import { Heading } from './SetupScreen'

interface Props {
  importing: boolean
  onImport: (on: boolean) => void
  /** True when there is a program to train with. */
  onDone: (hasProgram: boolean) => void
}

/** The last step: keep the program they have, bring their own, or start from the one that fits their answers. */
export function ProgramStep({ importing, onImport, onDone }: Props) {
  const [templates, setTemplates] = useState<Template[] | null>(null)
  const [recommended, setRecommended] = useState<{ templateKey: string; reason: string } | null>(null)
  const [current, setCurrent] = useState<Program | null>(null)
  const [others, setOthers] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    Promise.all([training.templates(), training.recommended(), training.activeProgram()])
      .then(([t, r, p]) => { setTemplates(t); setRecommended(r); setCurrent(p ?? null) })
      .catch(() => setError('Could not load the programs. You can choose one later under Train.'))
  }, [])

  const adopt = async (key: string) => {
    setBusy(true)
    setError(null)
    try {
      await training.adoptTemplate(key)
      onDone(true)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save')
    } finally {
      setBusy(false)
    }
  }

  if (importing) return <ProgramSetup importOnly onDone={() => onDone(true)} onCancel={() => onImport(false)} />

  const best = templates?.find((t) => t.key === recommended?.templateKey)
  const rest = templates?.filter((t) => t !== best) ?? []

  return (
    <>
      <Heading title={current ? 'Keep your program?' : 'Your program'}>
        {current ? `You train with "${current.name}". Your past workouts stay, whatever you choose.` : 'Every exercise can be changed later.'}
      </Heading>
      {error && <p role="alert" className="error m-0">{error}</p>}
      {current && <Button look="primary" onClick={() => onDone(true)}>Keep my program</Button>}

      {best && recommended && best.key !== current?.templateKey && (
        <TemplateCard template={best} label="Recommended for you" note={recommended.reason} primary={!current} busy={busy} onAdopt={() => adopt(best.key)} />
      )}
      {!current && <Button className="min-h-13" onClick={() => onImport(true)}>I have my own program</Button>}
      {current && <Button className="min-h-13" onClick={() => onImport(true)}>Bring another program</Button>}

      {others && rest.map((t) => (
        <TemplateCard key={t.key} template={t} note={t.description} busy={busy} onAdopt={() => adopt(t.key)} />
      ))}
      {!others && rest.length > 0 && <Button look="text" onClick={() => setOthers(true)}>See the other programs</Button>}
      {!current && <Button look="text" className="-mt-4" onClick={() => onDone(false)}>Decide later</Button>}
    </>
  )
}

interface CardProps {
  template: Template
  label?: string
  note: string
  primary?: boolean
  busy: boolean
  onAdopt: () => void
}

/** A program with its days, each with photos of its exercises. */
function TemplateCard({ template: t, label, note, primary = false, busy, onAdopt }: CardProps) {
  return (
    <section aria-label={t.name} className="flex flex-col gap-3 rounded-[24px] bg-surface p-4">
      <div>
        {label && <p className="m-0 mb-1 text-sm font-semibold text-accent-text">{label}</p>}
        <h2 className="m-0 font-display text-[28px] font-semibold leading-tight">{t.name}</h2>
        <p className="m-0 mt-1 text-[15px] text-soft">{note}</p>
      </div>
      {t.days.map((d) => (
        <details key={d.name} className="group rounded-2xl bg-raised p-2.5">
          <summary className="flex cursor-pointer list-none items-center gap-3 text-ink">
            <span className="flex shrink-0 gap-1">
              {d.exercises.slice(0, 3).map((e) => <ExercisePhoto key={e.id} exercise={e} className="size-12 rounded-lg" />)}
            </span>
            <span className="min-w-0 flex-1">
              <span className="block text-[17px] font-semibold leading-tight">{d.name}</span>
              <span className="block text-sm text-soft">{d.exercises.length} exercises{d.cardioFinisher && ' and cardio'}</span>
            </span>
            <ChevronDown size={18} aria-hidden className="shrink-0 text-soft transition-transform group-open:rotate-180" />
          </summary>
          <p className="m-0 mt-2 text-[15px] leading-relaxed text-soft">{d.exercises.map((e) => e.name).join(', ')}</p>
        </details>
      ))}
      <Button look={primary ? 'primary' : 'light'} disabled={busy} onClick={onAdopt}>Start with this</Button>
    </section>
  )
}
