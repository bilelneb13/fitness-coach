import { useRef, useState, type PointerEvent } from 'react'
import { scale, ticks } from '../../lib/progress'

export interface Series {
  key: string
  label: string
  color: string
  /** line: 2px line with small markers; dots: markers only (raw daily values). */
  kind: 'line' | 'dots'
  points: { date: string; value: number }[]
}

interface Props {
  series: Series[]
  unit: string
  height?: number
  /** Dashed horizontal reference, e.g. a pre-break best. */
  reference?: { value: number; label: string }
  ariaLabel: string
}

const W = 360
const PAD = { top: 10, right: 8, bottom: 20, left: 34 }

const day = (iso: string) => new Date(`${iso}T12:00:00`).getTime()
const short = (iso: string) => new Date(`${iso}T12:00:00`).toLocaleDateString('en-GB', { day: 'numeric', month: 'short' })

/** A small, dependency-free time chart: recessive grid, 2px lines, hover crosshair with a tooltip. */
export function LineChart({ series, unit, height = 150, reference, ariaLabel }: Props) {
  const svgRef = useRef<SVGSVGElement>(null)
  const [hover, setHover] = useState<string | null>(null)

  const all = series.flatMap((s) => s.points)
  const dates = [...new Set(all.map((p) => p.date))].sort()
  const ys = all.map((p) => p.value).concat(reference ? [reference.value] : [])
  if (dates.length === 0) return null

  const x0 = day(dates[0])
  const x1 = day(dates[dates.length - 1])
  const x = (iso: string) =>
    x1 === x0 ? (PAD.left + W - PAD.right) / 2 : PAD.left + ((day(iso) - x0) / (x1 - x0)) * (W - PAD.left - PAD.right)
  const y = scale(ys, [height - PAD.bottom, PAD.top])
  const yTicks = ticks(ys, 4)

  const onMove = (e: PointerEvent<SVGSVGElement>) => {
    const rect = svgRef.current?.getBoundingClientRect()
    if (!rect) return
    const px = ((e.clientX - rect.left) / rect.width) * W
    let best = dates[0]
    for (const d of dates) if (Math.abs(x(d) - px) < Math.abs(x(best) - px)) best = d
    setHover(best)
  }

  const hoverValues = hover
    ? series.map((s) => ({ s, p: s.points.find((p) => p.date === hover) })).filter((v) => v.p)
    : []
  const tipLeft = hover ? Math.min(Math.max((x(hover) / W) * 100, 15), 85) : 0

  return (
    <div className="chart">
      {series.length > 1 && (
        <div className="legend">
          {series.map((s) => (
            <span key={s.key}>
              <i className={s.kind} style={{ background: s.color }} />
              {s.label}
            </span>
          ))}
        </div>
      )}
      <div className="chart-plot">
        <svg
          ref={svgRef}
          viewBox={`0 0 ${W} ${height}`}
          role="img"
          aria-label={ariaLabel}
          onPointerMove={onMove}
          onPointerDown={onMove}
          onPointerLeave={() => setHover(null)}
        >
          {yTicks.map((t) => (
            <g key={t}>
              <line x1={PAD.left} x2={W - PAD.right} y1={y(t)} y2={y(t)} className="grid" />
              <text x={PAD.left - 6} y={y(t) + 4} textAnchor="end" className="axis">{t}</text>
            </g>
          ))}
          <text x={PAD.left} y={height - 6} className="axis">{short(dates[0])}</text>
          {dates.length > 1 && (
            <text x={W - PAD.right} y={height - 6} textAnchor="end" className="axis">{short(dates[dates.length - 1])}</text>
          )}
          {reference && (
            <g>
              <line x1={PAD.left} x2={W - PAD.right} y1={y(reference.value)} y2={y(reference.value)} className="ref" />
              <text x={W - PAD.right} y={y(reference.value) - 4} textAnchor="end" className="axis">{reference.label}</text>
            </g>
          )}
          {series.map((s) =>
            s.kind === 'line' ? (
              <g key={s.key}>
                <polyline
                  fill="none"
                  stroke={s.color}
                  strokeWidth={2}
                  strokeLinejoin="round"
                  strokeLinecap="round"
                  points={s.points.map((p) => `${x(p.date)},${y(p.value)}`).join(' ')}
                />
                {s.points.length <= 20 &&
                  s.points.map((p) => <circle key={p.date} cx={x(p.date)} cy={y(p.value)} r={3.5} fill={s.color} className="ring" />)}
              </g>
            ) : (
              <g key={s.key}>
                {s.points.map((p) => (
                  <circle key={p.date} cx={x(p.date)} cy={y(p.value)} r={3} fill={s.color} opacity={0.75} />
                ))}
              </g>
            ),
          )}
          {hover && (
            <g>
              <line x1={x(hover)} x2={x(hover)} y1={PAD.top} y2={height - PAD.bottom} className="crosshair" />
              {hoverValues.map(({ s, p }) => (
                <circle key={s.key} cx={x(hover)} cy={y(p!.value)} r={5} fill={s.color} className="ring" />
              ))}
            </g>
          )}
        </svg>
        {hover && hoverValues.length > 0 && (
          <div className="tooltip" style={{ left: `${tipLeft}%` }}>
            <strong>{short(hover)}</strong>
            {hoverValues.map(({ s, p }) => (
              <span key={s.key}>
                {series.length > 1 && <i className={s.kind} style={{ background: s.color }} />}
                {series.length > 1 ? `${s.label}: ` : ''}
                {Number(p!.value.toFixed(1))} {unit}
              </span>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}
