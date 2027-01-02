import { useEffect, useState } from 'react'
import { Timer } from 'lucide-react'
import { Button } from '../../../components/ui/Button'
import { clock } from '../../../lib/rest'

/** Seconds to put the phone down and get into position. */
const GET_READY = 5

interface Props {
  /** The seconds to aim for. The phone vibrates there, and the clock goes on. */
  goal: number
  onStop: (seconds: number) => void
}

/** Times a hold such as a plank. Stopping fills in the seconds. */
export function HoldTimer({ goal, onStop }: Props) {
  const [startsAt, setStartsAt] = useState<number | null>(null)
  const [now, setNow] = useState(0)
  useEffect(() => {
    if (startsAt == null) return
    const t = setInterval(() => setNow(Date.now()), 200)
    return () => clearInterval(t)
  }, [startsAt])

  const held = startsAt == null ? 0 : Math.floor((now - startsAt) / 1000)
  const ready = held >= 0
  const reached = goal > 0 && held >= goal
  useEffect(() => {
    if (startsAt != null && (reached || ready)) navigator.vibrate?.(200)
  }, [startsAt, ready, reached])

  if (startsAt == null) {
    return (
      <Button onClick={() => { setNow(Date.now()); setStartsAt(Date.now() + GET_READY * 1000) }}>
        <Timer size={18} aria-hidden /> Start the timer
      </Button>
    )
  }
  return (
    <div className="flex items-center gap-3 rounded-2xl bg-ground/60 px-3.5 py-2">
      <span role="timer" aria-label="Hold" className="font-display text-[40px] font-semibold leading-none tabular-nums">{ready ? clock(held) : -held}</span>
      <span className={`flex-1 text-[15px] ${reached ? 'font-semibold text-accent-text' : 'text-soft'}`}>
        {!ready ? 'Get into position' : reached ? 'Goal reached' : goal > 0 ? `Goal ${clock(goal)}` : 'Hold'}
      </span>
      <Button look="light" onClick={() => { setStartsAt(null); if (held > 0) onStop(held) }}>{ready ? 'Stop' : 'Cancel'}</Button>
    </div>
  )
}
