import { Button } from './Button'
import { Sheet } from './Sheet'

interface Props {
  title: string
  text: string
  /** What the button does, such as "Delete workout". */
  action: string
  error?: string | null
  onConfirm: () => void
  onClose: () => void
}

/** Asks before something is deleted for good. */
export function ConfirmSheet({ title, text, action, error, onConfirm, onClose }: Props) {
  return (
    <Sheet title={title} onClose={onClose}>
      <p className="m-0 text-soft">{text}</p>
      {error && <p role="alert" className="error m-0">{error}</p>}
      <Button look="primary" onClick={onConfirm}>{action}</Button>
      <Button look="text" onClick={onClose}>Keep it</Button>
    </Sheet>
  )
}
