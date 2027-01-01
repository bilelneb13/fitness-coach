import { useEffect, useState, type ReactNode } from 'react'
import { Check, ChevronLeft } from 'lucide-react'
import { Button } from '../../components/ui/Button'
import { api, type Experience, type Goal, type Profile, type SetupAnswers } from '../../lib/api'
import { slotLabel } from '../../lib/format'
import { training, type TimeSlot } from '../../lib/training'
import { experienceLabel } from '../labels'
import { ProgramStep } from './ProgramStep'

const goals: Option<Goal>[] = [
  { value: 'FAT_LOSS', label: 'Lose fat', note: 'You eat a bit less than you burn and keep your muscle. It shows first on the scale.' },
  { value: 'RECOMP', label: 'Lose fat and build muscle', note: 'You eat about what you burn. It is slower, and the scale may hardly move.' },
  { value: 'MUSCLE_GAIN', label: 'Build muscle', note: 'You eat a bit more than you burn. Some fat usually comes with it.' },
  { value: 'MAINTENANCE', label: 'Stay where I am', note: 'You keep your weight and build the habit.' },
]
const experiences: Option<Experience>[] = [
  { value: 'NEW', label: experienceLabel.NEW, note: 'Less than about 6 months of training with weights.' },
  { value: 'SOME', label: experienceLabel.SOME, note: 'Between 6 months and 2 years.' },
  { value: 'EXPERIENCED', label: experienceLabel.EXPERIENCED, note: 'More than 2 years.' },
]
const days: Option<number>[] = [2, 3, 4, 5, 6].map((n) => ({ value: n, label: `${n} days` }))
const slots: Option<TimeSlot>[] = [
  { value: 'FASTED_MORNING', label: slotLabel.FASTED_MORNING, note: 'Before you eat anything.' },
  { value: 'AFTER_BREAKFAST', label: slotLabel.AFTER_BREAKFAST },
  { value: 'EVENING', label: 'Afternoon or evening' },
]

const STEPS = 5

/** The first thing a person sees: one question per screen, all of them optional, then a program. */
export function SetupScreen({ me, onDone }: { me: Profile; onDone: (p: Profile) => void }) {
  const [step, setStep] = useState(0)
  const [answers, setAnswers] = useState<SetupAnswers>({
    // A new account starts on maintenance without having chosen it, so that one is not shown as an answer.
    goal: me.goal === 'MAINTENANCE' ? undefined : me.goal,
    experience: me.experience ?? undefined,
    trainingDays: me.trainingDays ?? undefined,
  })
  const [importing, setImporting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    training.settings()
      .then((s) => setAnswers((a) => ({ ...a, defaultTimeSlot: a.defaultTimeSlot ?? s.defaultTimeSlot ?? undefined })))
      .catch(() => undefined)
  }, [])
  useEffect(() => { window.scrollTo(0, 0) }, [step, importing])

  const go = async (action: () => Promise<void>) => {
    setError(null)
    try {
      await action()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save. Try again.')
    }
  }
  /** Saved after every question, so leaving halfway loses nothing. */
  const next = (answer: SetupAnswers = {}) => go(async () => {
    setAnswers((a) => ({ ...a, ...answer }))
    if (Object.keys(answer).length) await api.answerSetup(answer)
    setStep(step + 1)
  })
  const finish = (toTrain: boolean) => go(async () => {
    const profile = await api.finishSetup()
    if (toTrain) window.history.replaceState(null, '', '/?tab=train')
    onDone(profile)
  })

  const question = <K extends keyof SetupAnswers>(key: K, title: string, help: string, options: Option<NonNullable<SetupAnswers[K]>>[]) => (
    <Question key={key} title={title} help={help} options={options} value={answers[key]}
      onAnswer={(value) => next({ [key]: value })} onNext={() => next()} />
  )

  return (
    <main className="mx-auto box-border flex min-h-dvh max-w-[640px] flex-col gap-6 px-4 pb-[max(1.5rem,env(safe-area-inset-bottom))] pt-[max(1rem,env(safe-area-inset-top))]">
      <div className="flex min-h-11 items-center gap-3">
        {step > 0 && !importing && (
          <button type="button" aria-label="Go back" onClick={() => setStep(step - 1)}
            className="grid size-11 shrink-0 place-items-center rounded-full border-0 bg-raised p-0 text-ink">
            <ChevronLeft size={22} aria-hidden />
          </button>
        )}
        <div role="img" aria-label={`Step ${step + 1} of ${STEPS}`} className="flex flex-1 gap-1.5">
          {Array.from({ length: STEPS }, (_, i) => (
            <span key={i} className={`h-1.5 flex-1 rounded-full transition-colors ${i <= step ? 'bg-accent' : 'bg-rule'}`} />
          ))}
        </div>
        {step < STEPS - 1 && <Button look="text" className="-mr-3" onClick={() => finish(false)}>Skip all</Button>}
      </div>

      {error && <p role="alert" className="error m-0">{error}</p>}

      {step === 0 && question('goal', `Hi ${me.displayName}. What do you want to work on?`, 'Your calories follow from this. You can change every answer later in Profile.', goals)}
      {step === 1 && question('experience', 'How long have you trained with weights?', 'It decides which program fits you.', experiences)}
      {step === 2 && question('trainingDays', 'How many days a week do you want to train?', 'Pick what you can keep up in a busy week.', days)}
      {step === 3 && question('defaultTimeSlot', 'When do you usually train?', 'It is filled in for you when you start a workout.', slots)}
      {step === 4 && <ProgramStep importing={importing} onImport={setImporting} onDone={finish} />}
    </main>
  )
}

interface Option<T> {
  value: T
  label: string
  note?: string
}

interface QuestionProps<T> {
  title: string
  help: string
  options: Option<T>[]
  value: T | undefined
  /** A tap on an option answers and goes on. */
  onAnswer: (value: T) => void
  onNext: () => void
}

function Question<T extends string | number>({ title, help, options, value, onAnswer, onNext }: QuestionProps<T>) {
  return (
    <>
      <Heading title={title}>{help}</Heading>
      <ul className="m-0 flex list-none flex-col gap-2.5 p-0">
        {options.map((o) => {
          const on = o.value === value
          return (
            <li key={o.value}>
              <button type="button" aria-pressed={on} onClick={() => onAnswer(o.value)}
                className={`flex min-h-16 w-full items-center gap-3 rounded-[20px] border-2 border-solid bg-surface px-4 py-3 text-left text-ink transition-transform active:scale-[0.98] ${on ? 'border-accent' : 'border-transparent'}`}>
                <span className="flex-1">
                  <span className="block text-lg font-semibold leading-tight">{o.label}</span>
                  {o.note && <span className="mt-1 block text-[15px] leading-snug text-soft">{o.note}</span>}
                </span>
                {on && <Check size={22} aria-hidden className="shrink-0 text-accent-text" />}
              </button>
            </li>
          )
        })}
      </ul>
      {value == null
        ? <Button look="text" className="mt-auto" onClick={onNext}>Skip this question</Button>
        : <Button look="primary" className="mt-auto" onClick={onNext}>Next</Button>}
    </>
  )
}

export function Heading({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div>
      <h1 className="m-0 text-left font-display text-[36px] font-semibold leading-[1.05]">{title}</h1>
      {children && <p className="m-0 mt-2 text-base text-soft">{children}</p>}
    </div>
  )
}
