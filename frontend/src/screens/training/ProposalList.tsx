import { useEffect, useState } from 'react'
import { training, type Program, type Proposal } from '../../lib/training'

/** Suggested program improvements. Nothing changes until you accept one. */
export function ProposalList({ program, onChanged }: { program: Program; onChanged: () => void }) {
  const [items, setItems] = useState<Proposal[]>([])
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState<string | null>(null)
  const [showAll, setShowAll] = useState(false)
  const shown = showAll ? items : items.slice(0, 3)

  useEffect(() => {
    training.proposals(program.id).then(setItems)
  }, [program.id])

  const decide = async (p: Proposal, accept: boolean) => {
    setMessage(null)
    try {
      await (accept ? training.acceptProposal(p.id) : training.rejectProposal(p.id))
      setItems((list) => list.filter((x) => x.id !== p.id))
      if (accept) onChanged()
    } catch (e) {
      setMessage(e instanceof Error ? e.message : 'Could not save')
      setItems(await training.proposals(program.id))
    }
  }

  const check = async () => {
    setBusy(true)
    setMessage(null)
    try {
      const list = await training.refreshProposals(program.id)
      setItems(list)
      if (list.length === 0) setMessage('Nothing to change: the program looks balanced.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="stack">
      {items.length > 0 && <p className="muted small">The coach suggests {items.length === 1 ? 'one change' : `${items.length} changes`}. Nothing changes unless you accept.</p>}
      {shown.map((p) => (
        <div key={p.id} className="proposal">
          <strong>{p.title}</strong>
          <p className="muted small">{p.rationale}</p>
          <div className="row">
            <button className="primary" onClick={() => decide(p, true)}>Accept</button>
            <button onClick={() => decide(p, false)}>No thanks</button>
          </div>
        </div>
      ))}
      {items.length > shown.length && (
        <button className="link left" onClick={() => setShowAll(true)}>Show {items.length - shown.length} more</button>
      )}
      <button className="link left" onClick={check} disabled={busy}>{busy ? 'Checking…' : 'Check my program for improvements'}</button>
      {message && <p className="muted small">{message}</p>}
    </div>
  )
}
