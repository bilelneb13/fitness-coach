import { useState, type ReactNode } from 'react'
import { Check, ChevronDown } from 'lucide-react'
import { Chip } from '../../../components/ui/Chip'
import type { BlockStatus } from '../../../lib/training'

interface Props {
  title: string
  summary: string
  /** Opened first because it was missed twice in a row. */
  lead: boolean
  status: BlockStatus | null
  fullLabel: string
  minimumLabel: string
  onSet: (s: BlockStatus) => void
  children: ReactNode
}

/** The warm-up or the cardio finisher: one row that opens to show what to do. */
export function BlockRow({ title, summary, lead, status, fullLabel, minimumLabel, onSet, children }: Props) {
  const [open, setOpen] = useState(lead && !status)
  const set = (s: BlockStatus) => {
    onSet(s)
    setOpen(false)
  }
  return (
    <div className={`rounded-[20px] bg-surface ${lead && !status ? 'outline-2 outline-accent' : ''}`}>
      <button type="button" aria-expanded={open} onClick={() => setOpen(!open)}
        className="flex min-h-15 w-full items-center justify-between gap-3 border-0 bg-transparent px-3.5 py-2 text-left">
        <span>
          <span className="block text-[17px] font-semibold">{title}</span>
          <span className="block text-sm text-soft">{status === 'SKIPPED' ? 'Skipped' : status === 'MINIMUM' ? 'Short version done' : summary}</span>
        </span>
        {status && status !== 'SKIPPED'
          ? <span role="img" aria-label="Done" className="grid size-8 place-items-center rounded-full bg-accent text-accent-ink"><Check size={18} strokeWidth={3} /></span>
          : <ChevronDown size={22} aria-hidden className={`text-soft transition-transform ${open ? 'rotate-180' : ''}`} />}
      </button>
      {open && (
        <div className="flex flex-col gap-3 px-3.5 pb-3.5">
          {children}
          <div className="flex flex-wrap gap-2">
            <Chip on={status === 'DONE'} onClick={() => set('DONE')}>{fullLabel}</Chip>
            <Chip on={status === 'MINIMUM'} onClick={() => set('MINIMUM')}>{minimumLabel}</Chip>
            <Chip on={status === 'SKIPPED'} onClick={() => set('SKIPPED')}>Skip</Chip>
          </div>
        </div>
      )}
    </div>
  )
}
