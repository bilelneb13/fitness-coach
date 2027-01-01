import type { ButtonHTMLAttributes } from 'react'

const styles = {
  primary: 'bg-accent text-accent-ink font-semibold text-lg min-h-13 rounded-2xl px-5',
  quiet: 'bg-raised text-ink font-medium min-h-11 rounded-full px-4',
  light: 'bg-ink text-ground font-semibold min-h-11 rounded-full px-4',
  text: 'bg-transparent text-accent-text font-semibold min-h-11 rounded-full px-3',
}

interface Props extends ButtonHTMLAttributes<HTMLButtonElement> {
  look?: keyof typeof styles
}

export function Button({ look = 'quiet', className = '', type = 'button', ...rest }: Props) {
  return (
    <button type={type} {...rest}
      className={`inline-flex items-center justify-center gap-2 border-0 transition-transform active:scale-[0.97] ${styles[look]} ${className}`} />
  )
}
