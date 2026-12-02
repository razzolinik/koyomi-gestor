import { CheckCheck } from 'lucide-react'
import { quienEs, useAcciones } from '../../agenda/acciones'
import { useMinutos } from '../../agenda/SalaEspera'
import { useNegocioListo } from '../../lib/consultas'
import { hora } from '../../lib/fechas'
import type { Turno } from '../../lib/tipos'
import { Boton } from '../../ui/base'
import { Datos, Nada, useWidget } from './comun'

export function SalaWidget() {
  const { zonaHoraria } = useNegocioListo()
  const { atender } = useAcciones()
  const minutos = useMinutos()
  return (
    <Datos q={useWidget<Turno[]>('sala-espera')}>
      {(lista) => lista.length === 0 ? <Nada>No hay nadie esperando.</Nada> : (
        <ul className="divide-y divide-borde">
          {lista.map((t) => (
            <li key={t.id} className="flex items-center gap-2 py-1.5">
              <span className="min-w-0 grow leading-tight"><span className="block truncate">{quienEs(t)}</span><span className="text-sm text-secundario">Llegó {hora(t.llegadaEn!, zonaHoraria)}, espera hace {minutos(t.llegadaEn!)} min</span></span>
              {t.estado === 'CONFIRMADO' && <Boton chico icono={<CheckCheck size={15} />} onClick={() => atender(t)}>Atendido</Boton>}
            </li>
          ))}
        </ul>
      )}
    </Datos>
  )
}
