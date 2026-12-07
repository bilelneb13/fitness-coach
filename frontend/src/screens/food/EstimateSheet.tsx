import { useEffect, useState } from 'react'
import { food, type Estimate, type Preset, type Size } from '../../lib/food'
import { parseNumber } from '../../lib/format'
import { foodAi, photoToJpeg, type MealEstimate } from '../../lib/motivation'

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
  const [describe, setDescribe] = useState('')
  const [photo, setPhoto] = useState<File | null>(null)
  const [estimate, setEstimate] = useState<MealEstimate | null>(null)
  const [aiError, setAiError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  const runEstimate = async () => {
    setBusy(true); setAiError(null); setEstimate(null)
    try {
      const image = photo ? await photoToJpeg(photo) : undefined
      setEstimate(await foodAi.estimate({ text: describe.trim() || undefined, image, mediaType: image ? 'image/jpeg' : undefined }))
    } catch (e) {
      setAiError(e instanceof Error ? e.message : 'Could not estimate that meal')
    } finally {
      setBusy(false)
    }
  }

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
        <div className="stack">
          <label>
            Describe it or add a photo
            <input value={describe} maxLength={500} onChange={(e) => setDescribe(e.target.value)}
              placeholder="Chicken shawarma plate with rice and salad" />
          </label>
          <div className="row wrap">
            <label className="filepick">
              <span className="small">{photo ? `Photo: ${photo.name}` : 'Add a photo'}</span>
              <input type="file" accept="image/*" capture="environment"
                onChange={(e) => { setPhoto(e.target.files?.[0] ?? null); setEstimate(null) }} />
            </label>
            {photo && <button className="link" onClick={() => setPhoto(null)}>Remove photo</button>}
            <button className="primary" disabled={busy || (!describe.trim() && !photo)} onClick={runEstimate}>
              {busy ? 'Estimating…' : 'Estimate'}
            </button>
          </div>
          {aiError && <p className="error small">{aiError}</p>}
          {estimate && (
            <div className="preview stack">
              <strong>{estimate.label}</strong>
              <ul className="entries estimate-lines">
                {estimate.lines.map((l, i) => (
                  <li key={i}><span>{l.name}</span><span className="muted">{l.amount}</span><span>{Math.round(l.macros.kcal)} kcal</span></li>
                ))}
              </ul>
              <p className="small">
                About <strong>{Math.round(estimate.total.kcal)} kcal</strong>, {Math.round(estimate.total.protein)} g protein,
                {' '}{Math.round(estimate.total.carbs)} g carbs, {Math.round(estimate.total.fat)} g fat.
              </p>
              {estimate.doubt && <p className="small muted">{estimate.doubt}</p>}
              <button className="primary" onClick={() => onDone({
                label: estimate.label, kcal: Math.round(estimate.total.kcal), protein: Math.round(estimate.total.protein),
                carbs: Math.round(estimate.total.carbs), fat: Math.round(estimate.total.fat),
              })}>Use this estimate</button>
            </div>
          )}
        </div>
        <p className="small muted">Or tap a typical meal:</p>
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
