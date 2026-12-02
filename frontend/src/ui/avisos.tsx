import { useEffect, useRef, useSyncExternalStore } from 'react'
import { CircleAlert, CircleCheck, Bell, X } from 'lucide-react'

type Aviso = { id: number; texto: string; tipo: 'ok' | 'error' | 'novedad'; accion?: { texto: string; hacer: () => void } }

let lista: Aviso[] = []
let siguiente = 1
const oyentes = new Set<() => void>()
const emitir = () => oyentes.forEach((o) => o())

export function cerrarAviso(id: number) {
  lista = lista.filter((a) => a.id !== id)
  emitir()
}

export function avisar(texto: string, opciones: { tipo?: Aviso['tipo']; accion?: Aviso['accion']; ms?: number } = {}) {
  const id = siguiente++
  lista = [...lista.slice(-3), { id, texto, tipo: opciones.tipo ?? 'ok', accion: opciones.accion }]
  emitir()
  setTimeout(() => cerrarAviso(id), opciones.ms ?? 5000)
  return id
}
export const avisarError = (texto: string) => avisar(texto, { tipo: 'error', ms: 7000 })

const iconos = { ok: CircleCheck, error: CircleAlert, novedad: Bell }

export function Avisos() {
  const avisos = useSyncExternalStore((o) => { oyentes.add(o); return () => oyentes.delete(o) }, () => lista)
  const ref = useRef<HTMLDivElement>(null)
  // Como popover queda por encima de los diálogos abiertos; se vuelve a mostrar con cada aviso nuevo.
  useEffect(() => {
    const d = ref.current
    if (!d?.showPopover) return
    d.setAttribute('popover', 'manual') // React 18 no conoce la prop
    if (d.matches(':popover-open')) d.hidePopover()
    if (avisos.length) d.showPopover()
  }, [avisos])
  return (
    <div ref={ref} aria-live="polite" className="pointer-events-none fixed inset-x-3 top-auto bottom-3 m-0 h-auto w-auto overflow-visible border-0 bg-transparent p-0 open:grid justify-items-center gap-2">
      {avisos.map((a) => {
        const Icono = iconos[a.tipo]
        return (
          <div key={a.id} className="pointer-events-auto flex max-w-md items-center gap-3 rounded-lg bg-texto py-2 pr-2 pl-3.5 text-fondo shadow-md">
            <Icono size={18} aria-hidden className="shrink-0" />
            <span className="grow">{a.texto}</span>
            {a.accion && (
              <button type="button" className="rounded-sm px-2.5 py-1 font-bold underline underline-offset-3"
                onClick={() => { a.accion!.hacer(); cerrarAviso(a.id) }}>
                {a.accion.texto}
              </button>
            )}
            <button type="button" aria-label="Cerrar aviso" className="grid size-8 place-items-center rounded-sm opacity-75 hover:opacity-100" onClick={() => cerrarAviso(a.id)}>
              <X size={16} />
            </button>
          </div>
        )
      })}
    </div>
  )
}
