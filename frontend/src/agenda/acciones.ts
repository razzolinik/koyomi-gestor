import { useSyncExternalStore } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { api, mensajeDe, post } from '../lib/api'
import { useRefrescarTurnos } from '../lib/consultas'
import type { MedioPago, Turno } from '../lib/tipos'
import { avisar, avisarError } from '../ui/avisos'

export type Motivo = 'CLIENTE' | 'NEGOCIO'
export const MS_DESHACER = 6000

/**
 * Cancelar se puede deshacer por unos segundos. Como el estado Cancelado no tiene salida (patrón
 * State en el back), el pedido se manda recién cuando pasa ese tiempo. Si se cierra la pestaña
 * antes, sale igual con keepalive.
 */
const porCancelar = new Map<number, { motivo: Motivo; reloj: ReturnType<typeof setTimeout> }>()
let foto: ReadonlySet<number> = new Set()
const oyentes = new Set<() => void>()
const emitir = () => {
  foto = new Set(porCancelar.keys())
  oyentes.forEach((o) => o())
}
export const usePorCancelar = () => useSyncExternalStore((o) => { oyentes.add(o); return () => oyentes.delete(o) }, () => foto)

addEventListener('pagehide', () => {
  for (const [id, { motivo }] of porCancelar) void api(`/turnos/${id}/cancelar`, { metodo: 'POST', cuerpo: { motivo }, keepalive: true })
})

export const quienEs = (t: Turno) => (t.atendido ? `${t.atendido.nombre} (${t.cliente.nombre})` : t.cliente.nombre)

export function useAcciones() {
  const refrescar = useRefrescarTurnos()
  const qc = useQueryClient()

  async function hacer<T>(pedido: () => Promise<T>): Promise<T | undefined> {
    try {
      const r = await pedido()
      refrescar()
      return r
    } catch (e) {
      avisarError(mensajeDe(e))
      refrescar()
    }
  }

  const accion = (t: Turno, cual: 'llegada' | 'confirmar' | 'atender' | 'ausente') => hacer(() => post<Turno>(`/turnos/${t.id}/${cual}`))

  return {
    llego: (t: Turno) => accion(t, 'llegada'),
    confirmar: (t: Turno) => accion(t, 'confirmar'),
    atender: (t: Turno) => accion(t, 'atender'),
    ausente: (t: Turno) => accion(t, 'ausente'),
    cobrarSenia: (t: Turno, medio: MedioPago) => hacer(() => post<Turno>(`/turnos/${t.id}/senia`, { medio })),

    cancelar(t: Turno, motivo: Motivo) {
      if (porCancelar.has(t.id)) return
      const reloj = setTimeout(async () => {
        await hacer(() => post(`/turnos/${t.id}/cancelar`, { motivo }))
        porCancelar.delete(t.id)
        emitir()
        qc.invalidateQueries({ queryKey: ['sugerencias'] })
      }, MS_DESHACER)
      porCancelar.set(t.id, { motivo, reloj })
      emitir()
      avisar(`Turno de ${quienEs(t)} cancelado`, {
        ms: MS_DESHACER,
        accion: {
          texto: 'Deshacer',
          hacer: () => {
            clearTimeout(reloj)
            porCancelar.delete(t.id)
            emitir()
          },
        },
      })
    },

    async reprogramar(t: Turno, inicio: string, profesionalId: number, cuando: string) {
      // Se ve movido al instante; si la base lo rechaza, refrescar lo devuelve a su lugar.
      const antes = { inicio: t.inicio, profesionalId: t.profesional.id }
      const duracion = new Date(t.fin).getTime() - new Date(t.inicio).getTime()
      qc.setQueriesData<Turno[]>({ queryKey: ['agenda'] }, (lista) =>
        lista?.map((x) => (x.id === t.id
          ? { ...x, inicio, fin: new Date(new Date(inicio).getTime() + duracion).toISOString(), profesional: { ...x.profesional, id: profesionalId } }
          : x)))
      const r = await hacer(() => post<Turno>(`/turnos/${t.id}/reprogramar`, { inicio, profesionalId }))
      if (!r) return
      avisar(`${quienEs(t)} pasó a ${cuando}`, {
        ms: MS_DESHACER,
        accion: { texto: 'Deshacer', hacer: () => void hacer(() => post(`/turnos/${t.id}/reprogramar`, antes)) },
      })
    },
  }
}
