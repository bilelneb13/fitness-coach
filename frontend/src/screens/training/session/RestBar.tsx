import { useEffect, useRef, useState } from 'react'
import { Button } from '../../../components/ui/Button'
import { RestWheel } from '../../../components/RestWheel'
import { clock, type RestClock } from '../../../lib/rest'

interface Props {
  rest: RestClock
  onTarget: (seconds: number) => void
  onStart: () => void
}

/** Counts down above the tabs between two sets, then keeps counting so the real rest is known. */
export function RestBar({ rest, onTarget, onStart }: Props) {
  const [now, setNow] = useState(Date.now())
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
    <div className="fixed inset-x-0 bottom-[calc(4.1rem+env(safe-area-inset-bottom))] z-5 border-0 border-t border-rule bg-ground px-4 pt-3 pb-2">
      <div className="mx-auto flex max-w-[608px] flex-col gap-2">
        <div className="flex items-center justify-between gap-3">
          <div>
            <div className="text-sm text-soft">{over ? 'Rest is over' : 'Rest before the next set'}</div>
            <div role="timer" aria-label="Rest" className="font-display text-[40px] font-semibold leading-none tabular-nums">
              {over ? `+${clock(gone - rest.target)}` : clock(rest.target - gone)}
            </div>
          </div>
          <Button look="light" onClick={onStart}>Start next set</Button>
        </div>
        <div className="h-1.5 overflow-hidden rounded-full bg-raised">
          <div className="h-full rounded-full bg-accent transition-[width] duration-500 ease-linear"
            style={{ width: `${over ? 0 : 100 - (gone / rest.target) * 100}%` }} />
        </div>
        <RestWheel value={rest.target} onChange={onTarget} />
      </div>
    </div>
  )
}
