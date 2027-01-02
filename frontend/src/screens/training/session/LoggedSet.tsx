import { effortLabel } from '../../../lib/format'
import { clock } from '../../../lib/rest'
import { setNotes, setText } from '../../../lib/sets'
import type { SetView } from '../../../lib/training'

interface Props {
  sets: SetView[]
  index: number
  editing: boolean
  /** It beat every session before. */
  best?: boolean
  onEdit: () => void
}

/** One logged set with the rest before it. Tapping it opens it for a correction. */
export function LoggedSet({ sets, index, editing, best = false, onEdit }: Props) {
  const set = sets[index]
  const name = set.type === 'WARM_UP' ? 'Warm-up' : `Set ${sets.slice(0, index + 1).filter((x) => x.type !== 'WARM_UP').length}`
  const rested = set.restSeconds != null && clock(set.restSeconds)
  return (
    <>
      {rested && (
        <div className="flex items-center gap-2.5 text-sm text-soft">
          <span className="h-px flex-1 bg-rule" />
          <span>{index === 0 ? `${rested} between exercises` : `Rested ${rested}`}</span>
          <span className="h-px flex-1 bg-rule" />
        </div>
      )}
      <button type="button" onClick={onEdit} aria-label={`Correct ${name.toLowerCase()}`}
        className={`-mx-2 grid min-h-11 py-1 grid-cols-[64px_minmax(0,1fr)_auto] items-center gap-2 rounded-xl border-0 px-2 text-left ${editing ? 'bg-raised' : 'bg-transparent'}`}>
        <span className="text-sm text-soft">{name}</span>
        <span>
          <span className="block font-display text-xl font-semibold tabular-nums">
            {setText(set).split(' → ').map((stage, i) => <span key={i}>{i > 0 && ' → '}<span className="whitespace-nowrap">{stage}</span></span>)}
          </span>
          {setNotes(set) && <span className="block text-sm text-soft first-letter:uppercase">{setNotes(set)}</span>}
        </span>
        <span className="text-right text-sm text-soft">
          {best && <span className="block font-semibold text-accent-text">New best</span>}
          {set.rir != null && effortLabel(set.rir)}
        </span>
      </button>
    </>
  )
}
