import { Ban, CheckCheck, CircleCheck, Clock3, UserX, Wallet, type LucideIcon } from 'lucide-react'
import type { EstadoSenia, EstadoTurno } from '../lib/tipos'

/** Cada estado lleva color, ícono y texto juntos: se entiende también sin distinguir colores. */
export const ESTADOS: Record<EstadoTurno, { texto: string; icono: LucideIcon; clase: string }> = {
  PENDIENTE: { texto: 'Pendiente', icono: Clock3, clase: 'bg-ambar-suave text-ambar' },
  CONFIRMADO: { texto: 'Confirmado', icono: CircleCheck, clase: 'bg-sage-suave text-sage' },
  ATENDIDO: { texto: 'Atendido', icono: CheckCheck, clase: 'bg-apagado text-secundario' },
  AUSENTE: { texto: 'Ausente', icono: UserX, clase: 'bg-error-suave text-error' },
  CANCELADO: { texto: 'Cancelado', icono: Ban, clase: 'bg-error-suave text-error' },
}

const SENIAS: Record<Exclude<EstadoSenia, 'NO_REQUIERE'>, string> = {
  PENDIENTE: 'Seña pendiente', PAGADA: 'Seña pagada', DEVUELTA: 'Seña devuelta', PERDIDA: 'Seña perdida',
}

const etiqueta = 'inline-flex items-center gap-1 rounded-sm px-2 py-0.5 text-sm font-medium whitespace-nowrap'

export function EtiquetaEstado({ estado }: { estado: EstadoTurno }) {
  const { texto, icono: Icono, clase } = ESTADOS[estado]
  return <span className={`${etiqueta} ${clase}`}><Icono size={14} aria-hidden />{texto}</span>
}

export function EtiquetaSenia({ estado }: { estado: EstadoSenia }) {
  if (estado === 'NO_REQUIERE') return null
  return <span className={`${etiqueta} bg-lila-suave text-lila`}><Wallet size={14} aria-hidden />{SENIAS[estado]}</span>
}
