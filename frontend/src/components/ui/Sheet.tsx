import type { ReactNode } from 'react'
import { X } from 'lucide-react'
import { Dialog } from 'radix-ui'

interface Props {
  title: string
  description?: string
  onClose: () => void
  children: ReactNode
}

/** A panel that slides over the bottom of the screen. Closes with Escape, the X or a tap outside. */
export function Sheet({ title, description, onClose, children }: Props) {
  return (
    <Dialog.Root open onOpenChange={(open) => { if (!open) onClose() }}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 z-20 bg-black/70" />
        <Dialog.Content aria-describedby={undefined}
          className="fixed inset-x-0 bottom-0 z-20 mx-auto flex max-h-[88dvh] max-w-[640px] flex-col gap-3 overflow-y-auto rounded-t-3xl bg-ground p-4 pb-[max(1rem,env(safe-area-inset-bottom))]">
          <div className="flex items-start justify-between gap-3">
            <div>
              <Dialog.Title className="m-0 font-display text-[28px] font-semibold leading-tight">{title}</Dialog.Title>
              {description && <p className="m-0 mt-1 text-sm text-soft">{description}</p>}
            </div>
            <Dialog.Close aria-label="Close" className="grid size-11 shrink-0 place-items-center rounded-full border-0 bg-raised p-0 text-ink">
              <X size={20} aria-hidden />
            </Dialog.Close>
          </div>
          {children}
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
