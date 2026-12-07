import { useEffect, useState } from 'react'
import { food, type Estimate, type Preset, type Size } from '../../lib/food'
import { parseNumber } from '../../lib/format'

let presetCache: Preset[] | null = null

interface Props {
  title: string
  onDone: (e: Estimate) => void
  onClose: () => void
}

/** Rough numbers for a meal out or a swap: tap a typical meal and a size, or type calories if you know them. */
export function EstimateSheet({ title, onDone, onClose }: Props) {
  const [presets, setPresets] = useState<Preset[]>(presetCache ?? [])
  const [size, setSize] = useState<Size>('NORMAL')
  const [label, setLabel] = useState('')
  const [kcal, setKcal] = useState('')
  const [protein, setProtein] = useState('')

  useEffect(() => {
    if (presetCache) return
    food.presets().then((p) => { presetCache = p; setPresets(p) })
  }, [])

  return (
    <div className="sheet" role="dialog" aria-label={title}>
      <div className="sheet-body card">
        <div className="row spread">
          <h2>{title}</h2>
          <button className="link" onClick={onClose}>Close</button>
        </div>
        <p className="small muted">Rough is fine: the weekly trend absorbs the error.</p>
        <div className="segmented" role="group" aria-label="Size">
          {(['LIGHT', 'NORMAL', 'BIG'] as Size[]).map((s) => (
            <button key={s} type="button" className={size === s ? 'active' : ''} onClick={() => setSize(s)}>
              {s === 'LIGHT' ? 'Light' : s === 'NORMAL' ? 'Normal' : 'Big'}
            </button>
          ))}
        </div>
        <ul className="picklist">
          {presets.map((p) => (
            <li key={p.key}>
              <button onClick={() => onDone({ preset: p.key, size })}>
                <span>{p.label}</span>
                <span className="muted small">about {Math.round(p.normal.kcal * (size === 'LIGHT' ? 0.75 : size === 'BIG' ? 1.3 : 1))} kcal</span>
              </button>
            </li>
          ))}
        </ul>
        <details>
          <summary className="small">I know the numbers</summary>
          <div className="stack">
            <label>What was it<input value={label} onChange={(e) => setLabel(e.target.value)} placeholder="Poke bowl" /></label>
            <div className="row">
              <label>kcal<input inputMode="numeric" value={kcal} onChange={(e) => setKcal(e.target.value)} /></label>
              <label>Protein g<input inputMode="numeric" value={protein} onChange={(e) => setProtein(e.target.value)} /></label>
            </div>
            <button className="primary" disabled={parseNumber(kcal) == null}
              onClick={() => onDone({ label: label || null, kcal: parseNumber(kcal), protein: parseNumber(protein) ?? 0 })}>
              Save
            </button>
          </div>
        </details>
      </div>
    </div>
  )
}
