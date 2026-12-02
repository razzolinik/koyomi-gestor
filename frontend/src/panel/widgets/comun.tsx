import type { ReactNode } from 'react'
import { useQuery, type UseQueryResult } from '@tanstack/react-query'
import { api, mensajeDe } from '../../lib/api'
import { Cargando, MensajeError } from '../../ui/base'

/** Cada widget pide sus datos a su propio endpoint. */
export const useWidget = <T,>(ruta: string) =>
  useQuery({ queryKey: ['widget', ruta], queryFn: async () => (await api<T>(`/widgets/${ruta}`)) ?? null, refetchInterval: 60_000 })

export function Datos<T>({ q, children }: { q: UseQueryResult<T>; children: (d: NonNullable<T>) => ReactNode }) {
  if (q.isPending) return <Cargando />
  if (q.isError) return <MensajeError reintentar={() => q.refetch()}>{mensajeDe(q.error)}</MensajeError>
  return <>{children(q.data as NonNullable<T>)}</>
}

export const Nada = ({ children }: { children: ReactNode }) => <p className="py-2 text-secundario">{children}</p>
