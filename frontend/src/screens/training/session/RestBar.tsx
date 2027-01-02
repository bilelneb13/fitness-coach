import { useEffect, useRef, useState } from 'react'
import { ChevronUp } from 'lucide-react'
import { RestWheel } from '../../../components/RestWheel'
import { clock, type RestClock } from '../../../lib/rest'

interface Props {
  rest: RestClock
  onTarget: (seconds: number) => void
}

/** One line above the tabs that counts up from the last set. Logging the next set records the rest by itself. */
export function RestBar({ rest, onTarget }: Props) {
  const [now, setNow] = useState(Date.now())
  const [choosing, setChoosing] = useState(false)
  useEffect(() => {
    const t = setInterval(() => setNow(Date.now()), 500)
    return () => clearInterval(t)
  }, [])

  const gone = Math.max(0, Math.floor((now - rest.startedAt) / 1000))
  const over = gone >= rest.target
  const wasOver = useRef(over)
  useEffect(() => {
    if (over && !wasOver.current) navigator.vibrate?.(200)
    wasOver.current = over
  }, [over])

  return (
    <div className="fixed inset-x-0 bottom-[calc(4.1rem+env(safe-area-inset-bottom))] z-5 border-0 border-t border-rule bg-ground px-4 pb-2">
      <div className="mx-auto flex max-w-[608px] flex-col">
        <button type="button" aria-expanded={choosing} aria-label={`Rest goal ${clock(rest.target)}. Change it`} onClick={() => setChoosing(!choosing)}
          className="flex min-h-13 w-full items-center gap-3 border-0 bg-transparent p-0 text-left text-ink">
          <span role="timer" aria-label="Rest" className="w-18 font-display text-[32px] font-semibold leading-none tabular-nums">{clock(gone)}</span>
          <span className={`flex-1 text-[15px] ${over ? 'font-semibold text-accent-text' : 'text-soft'}`}>{over ? 'Ready for the next set' : 'Resting'}</span>
          <span className="flex items-center gap-1 whitespace-nowrap text-[15px] text-soft">
            Goal {clock(rest.target)} <ChevronUp size={16} aria-hidden className={`transition-transform ${choosing ? 'rotate-180' : ''}`} />
          </span>
        </button>
        <div className="h-1.5 overflow-hidden rounded-full bg-raised">
          <div className="h-full rounded-full bg-accent transition-[width] duration-500 ease-linear"
            style={{ width: `${Math.min(100, (gone / rest.target) * 100)}%` }} />
        </div>
        {choosing && <div className="pt-2"><RestWheel value={rest.target} onChange={onTarget} /></div>}
      </div>
    </div>
  )
}
