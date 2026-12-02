import { useEffect, useId, useRef, type ButtonHTMLAttributes, type ComponentProps, type ReactNode } from 'react'
import { X } from 'lucide-react'

const variantes = {
  /** Una sola por pantalla: el acento es para lo que importa. */
  principal: 'bg-acento text-sobre-acento hover:brightness-95 font-bold',
  secundario: 'bg-superficie text-texto border border-borde hover:bg-sage-suave',
  marca: 'bg-sage text-sobre-sage hover:brightness-95 font-bold',
  suave: 'text-texto hover:bg-sage-suave',
  peligro: 'bg-superficie text-error border border-borde hover:bg-error-suave',
} as const

type BotonProps = ButtonHTMLAttributes<HTMLButtonElement> & { variante?: keyof typeof variantes; chico?: boolean; icono?: ReactNode }

export function Boton({ variante = 'secundario', chico, icono, className = '', children, type = 'button', ...p }: BotonProps) {
  return (
    <button
      type={type}
      className={`inline-flex items-center justify-center gap-1.5 rounded-sm transition-colors disabled:opacity-55 ${
        chico ? 'min-h-8 px-2.5 text-sm' : 'min-h-10 px-4'
      } ${variantes[variante]} ${className}`}
      {...p}
    >
      {icono}
      {children}
    </button>
  )
}

export function BotonIcono({ etiqueta, children, className = '', ...p }: ButtonHTMLAttributes<HTMLButtonElement> & { etiqueta: string }) {
  return (
    <button
      type="button"
      aria-label={etiqueta}
      title={etiqueta}
      className={`inline-grid size-9 shrink-0 place-items-center rounded-sm text-secundario hover:bg-sage-suave hover:text-texto disabled:opacity-40 ${className}`}
      {...p}
    >
      {children}
    </button>
  )
}

type CampoProps = { etiqueta: string; ayuda?: string; error?: string; opcional?: boolean; children: (p: { id: string; 'aria-invalid': boolean; 'aria-describedby'?: string }) => ReactNode }

export function Campo({ etiqueta, ayuda, error, opcional, children }: CampoProps) {
  const id = useId()
  const nota = error ?? ayuda
  return (
    <div className="grid content-start gap-1">
      <label htmlFor={id} className="text-sm font-medium">
        {etiqueta}
        {opcional && <span className="font-normal text-secundario"> (opcional)</span>}
      </label>
      {children({ id, 'aria-invalid': !!error, 'aria-describedby': nota ? id + 'n' : undefined })}
      {nota && (
        <p id={id + 'n'} className={`text-sm ${error ? 'text-error' : 'text-secundario'}`}>
          {nota}
        </p>
      )}
    </div>
  )
}

export function Casilla({ etiqueta, ayuda, ...p }: ComponentProps<'input'> & { etiqueta: ReactNode; ayuda?: string }) {
  return (
    <label className="flex cursor-pointer items-start gap-2.5">
      <input type="checkbox" className="mt-1 size-4 shrink-0 accent-(--sage)" {...p} />
      <span>
        {etiqueta}
        {ayuda && <span className="block text-sm text-secundario">{ayuda}</span>}
      </span>
    </label>
  )
}

type DialogoProps = { titulo: string; alCerrar: () => void; children: ReactNode; ancho?: string; lateral?: boolean }

/** Usa <dialog>: el foco queda adentro y Escape cierra sin código extra. */
export function Dialogo({ titulo, alCerrar, children, ancho = 'max-w-xl', lateral }: DialogoProps) {
  const ref = useRef<HTMLDialogElement>(null)
  const id = useId()
  useEffect(() => {
    const d = ref.current!
    if (d.open) return
    d.showModal()
    // showModal manda el foco al botón de cerrar; en un formulario sirve más el primer campo.
    if (!lateral) d.querySelector<HTMLElement>('input:not([type="checkbox"]), select, textarea')?.focus()
  }, [])
  return (
    <dialog
      ref={ref}
      aria-labelledby={id}
      onCancel={(e) => { e.preventDefault(); alCerrar() }}
      // Afuera solo cierra el panel lateral: en un formulario, un clic perdido borraría lo escrito.
      onMouseDown={(e) => lateral && e.target === ref.current && alCerrar()}
      className={
        lateral
          ? 'fixed m-0 ml-auto h-dvh max-h-none w-full max-w-md border-l border-borde bg-superficie p-0'
          : `m-auto w-[calc(100%-1.5rem)] ${ancho} max-h-[calc(100dvh-1.5rem)] rounded-lg border border-borde bg-superficie p-0`
      }
    >
      <div className={`flex flex-col ${lateral ? 'h-full' : 'max-h-[calc(100dvh-1.6rem)]'}`}>
        <header className="flex items-center justify-between gap-3 border-b border-borde py-2.5 pr-2.5 pl-5">
          <h2 id={id} className="text-lg font-bold">{titulo}</h2>
          <BotonIcono etiqueta="Cerrar" onClick={alCerrar}><X size={19} /></BotonIcono>
        </header>
        <div className="overflow-y-auto p-5">{children}</div>
      </div>
    </dialog>
  )
}

export function Vacio({ children, accion }: { children: ReactNode; accion?: ReactNode }) {
  return (
    <div className="grid justify-items-center gap-3 px-4 py-8 text-center text-secundario">
      <p className="max-w-prose">{children}</p>
      {accion}
    </div>
  )
}

export function Cargando({ texto = 'Cargando…' }: { texto?: string }) {
  return <p role="status" className="p-4 text-secundario">{texto}</p>
}

export function MensajeError({ children, reintentar }: { children: ReactNode; reintentar?: () => void }) {
  return (
    <div role="alert" className="flex flex-wrap items-center gap-3 rounded-sm bg-error-suave px-3 py-2 text-error">
      <span>{children}</span>
      {reintentar && <Boton chico onClick={reintentar}>Reintentar</Boton>}
    </div>
  )
}

export function Segmentos<T extends string>({ valor, opciones, alCambiar, etiqueta }: {
  valor: T; opciones: { valor: T; texto: ReactNode }[]; alCambiar: (v: T) => void; etiqueta: string
}) {
  return (
    <div role="group" aria-label={etiqueta} className="inline-flex rounded-sm border border-borde bg-superficie p-0.5">
      {opciones.map((o) => (
        <button
          key={o.valor}
          type="button"
          aria-pressed={o.valor === valor}
          onClick={() => alCambiar(o.valor)}
          className="inline-flex min-h-8 items-center gap-1.5 rounded-[5px] px-3 text-sm text-secundario hover:text-texto aria-pressed:bg-sage-suave aria-pressed:font-bold aria-pressed:text-texto"
        >
          {o.texto}
        </button>
      ))}
    </div>
  )
}
