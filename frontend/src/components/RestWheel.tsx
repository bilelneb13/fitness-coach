import { useEffect, useLayoutEffect, useRef } from 'react'
import { clock, restChoices, snapRest } from '../lib/rest'

const ITEM = 64

interface Props {
  value: number
  onChange: (seconds: number) => void
}

/** Swipe (or tap) to choose a rest time. The time under the frame is the chosen one. */
export function RestWheel({ value, onChange }: Props) {
  const ref = useRef<HTMLDivElement>(null)
  const settle = useRef<ReturnType<typeof setTimeout>>(undefined)
  const chosen = snapRest(value)
  const index = restChoices.indexOf(chosen)
  const latest = useRef({ chosen, onChange })
  latest.current = { chosen, onChange }

  // Follow the value when it changes elsewhere, for example when the next exercise has another rest.
  useLayoutEffect(() => {
    const el = ref.current
    if (el && Math.round(el.scrollLeft / ITEM) !== index) el.scrollLeft = index * ITEM
  }, [index])
  useEffect(() => () => clearTimeout(settle.current), [])

  const onScroll = () => {
    clearTimeout(settle.current)
    settle.current = setTimeout(() => {
      const el = ref.current
      if (!el) return
      const next = restChoices[Math.min(restChoices.length - 1, Math.max(0, Math.round(el.scrollLeft / ITEM)))]
      if (next !== latest.current.chosen) latest.current.onChange(next)
    }, 150)
  }

  return (
    <div className="relative" role="group" aria-label="Rest time">
      <div aria-hidden className="pointer-events-none absolute left-1/2 top-0 h-12 w-[72px] -translate-x-1/2 rounded-[14px] border-2 border-accent" />
      <div ref={ref} onScroll={onScroll} data-testid="rest-wheel"
        className="no-scrollbar flex snap-x snap-mandatory overflow-x-auto overscroll-x-contain px-[calc(50%-32px)]">
        {restChoices.map((t) => (
          <button key={t} type="button" aria-pressed={t === chosen} onClick={() => onChange(t)}
            className={`h-12 w-16 shrink-0 snap-center border-0 bg-transparent p-0 font-display text-[22px] font-semibold tabular-nums ${t === chosen ? 'text-ink' : 'text-soft'}`}>
            {clock(t)}
          </button>
        ))}
      </div>
    </div>
  )
}
