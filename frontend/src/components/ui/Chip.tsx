import type { ButtonHTMLAttributes } from 'react'

interface Props extends ButtonHTMLAttributes<HTMLButtonElement> {
  on?: boolean
}

/** A small choice: light when it is the chosen one. */
export function Chip({ on = false, className = '', ...rest }: Props) {
  return (
    <button type="button" {...rest}
      className={`inline-flex items-center min-h-11 rounded-full border-0 px-3.5 py-0 text-[15px] transition-colors ${on ? 'bg-ink text-ground font-semibold' : 'bg-raised text-ink font-medium'} ${className}`} />
  )
}
