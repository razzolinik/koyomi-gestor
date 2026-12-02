import { useQuery } from '@tanstack/react-query'
import { cuandoPuede } from '../../espera/ListaEspera'
import { api } from '../../lib/api'
import type { Espera } from '../../lib/tipos'
import { Datos, Nada } from './comun'

export function EsperaWidget() {
  const q = useQuery({ queryKey: ['widget', 'lista-espera'], queryFn: () => api<Espera[]>('/lista-espera') })
  return (
    <Datos q={q}>
      {(lista) => lista.length === 0 ? <Nada>No hay nadie esperando un hueco.</Nada> : (
        <ul className="divide-y divide-borde">
          {lista.map((e) => <li key={e.id} className="py-1.5 leading-tight">{e.cliente} <span className="text-secundario">para {e.servicio}</span><span className="block text-sm text-secundario">{cuandoPuede(e)}</span></li>)}
        </ul>
      )}
    </Datos>
  )
}
