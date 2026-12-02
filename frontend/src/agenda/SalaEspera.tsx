import { useEffect, useState } from 'react'
import { CheckCheck, DoorOpen } from 'lucide-react'
import type { Turno } from '../lib/tipos'
import { Boton } from '../ui/base'
import { quienEs, useAcciones } from './acciones'

export function useMinutos() {
  const [, tic] = useState(0)
  useEffect(() => {
    const r = setInterval(() => tic((n) => n + 1), 30_000)
    return () => clearInterval(r)
  }, [])
  return (iso: string) => Math.max(0, Math.round((Date.now() - new Date(iso).getTime()) / 60_000))
}

/** Quién llegó y cuánto lleva esperando. Aparece solo cuando hay alguien. */
export function SalaEspera({ turnos, alAbrir }: { turnos: Turno[]; alAbrir: (id: number) => void }) {
  const { atender } = useAcciones()
  const minutos = useMinutos()
  const esperando = turnos
    .filter((t) => t.llegadaEn && (t.estado === 'CONFIRMADO' || t.estado === 'PENDIENTE') && minutos(t.llegadaEn) < 12 * 60)
    .sort((a, b) => a.llegadaEn!.localeCompare(b.llegadaEn!))
  if (!esperando.length) return null
  return (
    <section aria-label="Sala de espera" className="flex items-center gap-3 overflow-x-auto rounded-lg bg-sage-suave px-3 py-2">
      <h2 className="flex shrink-0 items-center gap-1.5 font-bold"><DoorOpen size={18} aria-hidden /> Sala de espera</h2>
      <ul className="flex gap-2">
        {esperando.map((t) => (
          <li key={t.id} className="flex shrink-0 items-center gap-2 rounded-sm bg-superficie py-1 pr-1 pl-3">
            <button type="button" className="text-left leading-tight hover:underline" onClick={() => alAbrir(t.id)}>
              <b className="font-medium">{quienEs(t)}</b>
              <span className="block text-sm text-secundario">{minutos(t.llegadaEn!)} min · {t.profesional.nombre}</span>
            </button>
            {t.estado === 'CONFIRMADO' && <Boton chico icono={<CheckCheck size={15} />} onClick={() => atender(t)}>Atendido</Boton>}
          </li>
        ))}
      </ul>
    </section>
  )
}
