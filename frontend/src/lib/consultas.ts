import { useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from './api'
import type { Bloqueo, Cliente, Horario, Negocio, Profesional, Servicio, Sesion } from './tipos'

const FIJO = 5 * 60_000

export const useSesion = () => useQuery({ queryKey: ['sesion'], queryFn: () => api<Sesion>('/auth/me'), staleTime: FIJO, retry: false })
export const useNegocio = (activo = true) =>
  useQuery({ queryKey: ['negocio'], queryFn: () => api<Negocio>('/negocio'), staleTime: FIJO, enabled: activo })
export const useProfesionales = () =>
  useQuery({ queryKey: ['profesionales'], queryFn: () => api<Profesional[]>('/profesionales'), staleTime: FIJO })
export const useServicios = () =>
  useQuery({ queryKey: ['servicios'], queryFn: () => api<Servicio[]>('/servicios'), staleTime: FIJO })
export const useHorarios = () =>
  useQuery({ queryKey: ['horarios'], queryFn: () => api<Horario[]>('/horarios'), staleTime: FIJO })
export const useBloqueos = (desde: string, hasta: string) =>
  useQuery({
    queryKey: ['bloqueos', desde, hasta],
    queryFn: () => api<Bloqueo[]>(`/bloqueos?desde=${encodeURIComponent(desde)}&hasta=${encodeURIComponent(hasta)}`),
    staleTime: FIJO,
  })
export const useBuscarClientes = (q: string, activo = true) =>
  useQuery({
    queryKey: ['clientes', 'buscar', q],
    queryFn: () => api<Cliente[]>(`/clientes?q=${encodeURIComponent(q)}`),
    enabled: activo,
    placeholderData: (previo) => previo,
    staleTime: 10_000,
  })

/** Negocio ya cargado: solo se usa adentro de la app, que espera a tenerlo. */
export function useNegocioListo(): Negocio {
  return useNegocio().data!
}

/** Todo lo que depende de los turnos: agenda, widgets, fichas. */
export function useRefrescarTurnos() {
  const qc = useQueryClient()
  return () => {
    for (const k of ['agenda', 'widget', 'turno', 'turnos-cliente', 'sugerencias']) qc.invalidateQueries({ queryKey: [k] })
  }
}
