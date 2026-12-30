import { useState, type ComponentProps, type ReactNode } from 'react'
import * as Dialog from '@radix-ui/react-dialog'
import { X } from 'lucide-react'
import { cva } from 'class-variance-authority'
import { twMerge } from 'tailwind-merge'
import { clsx } from 'clsx'
import { t } from './network/api'
const button = cva(
  'inline-flex items-center justify-center whitespace-nowrap gap-1.5 rounded-lg px-3 py-2 font-medium transition-colors disabled:opacity-45 disabled:pointer-events-none',
  {
    variants: {
      variant: {
        default: 'bg-primary text-white hover:bg-primary-hover',
        outline: 'border border-line bg-card hover:bg-muted',
        ghost: 'hover:bg-muted',
        danger: 'text-red-600 hover:bg-red-50',
      },
    },
    defaultVariants: { variant: 'outline' },
  },
)
export function Button({
  className,
  variant,
  type = 'button',
  ...rest
}: ComponentProps<'button'> & { variant?: 'default' | 'outline' | 'ghost' | 'danger' }) {
  return <button type={type} className={twMerge(clsx(button({ variant }), className))} {...rest} />
}
export function Modal({ children, title, close }: { children: ReactNode; title: string; close: () => void }) {
  // 호출 버튼은 Dialog.Root 바깥에 있으므로 닫을 때 원래 초점을 직접 복구한다.
  const [opener] = useState(() => document.activeElement)
  return (
    <Dialog.Root
      open
      onOpenChange={(v) => {
        if (!v) close()
      }}
    >
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 z-40 bg-slate-950/40 backdrop-blur-xs" />
        <Dialog.Content
          onCloseAutoFocus={(event) => {
            if (opener instanceof HTMLElement && opener.isConnected && !opener.matches(':disabled')) {
              event.preventDefault()
              opener.focus({ preventScroll: true })
            }
          }}
          aria-describedby={undefined}
          className="dialog-card"
          onPointerDownOutside={(e) => e.preventDefault()}
        >
          <header className="flex justify-between items-center border-b border-line pb-3 mb-5">
            <Dialog.Title className="font-bold text-lg">{title}</Dialog.Title>
            <Dialog.Close asChild>
              <Button variant="ghost" aria-label={t('닫기', 'Close')}>
                <X />
              </Button>
            </Dialog.Close>
          </header>
          {children}
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
export function ErrorText({ error }: { error: unknown }) {
  if (!error) return null
  const text = error instanceof Error ? error.message : String(error)
  const trace = text.match(/ \[([a-zA-Z0-9._-]+(?: · [a-zA-Z0-9._-]+)?)\]$/)
  return (
    <>
      <p className="p-3 text-red-600 break-words" role="alert">{trace ? text.slice(0,trace.index) : text}</p>
      {trace && <code className="block px-3 break-all">{trace[1]}</code>}
    </>
  )
}
