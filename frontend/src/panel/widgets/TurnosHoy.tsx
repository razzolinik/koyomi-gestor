import { CheckCheck, DoorOpen, UserX } from 'lucide-react'
import { quienEs, useAcciones, usePorCancelar } from '../../agenda/acciones'
import { useNegocioListo } from '../../lib/consultas'
import { hora } from '../../lib/fechas'
import type { Turno } from '../../lib/tipos'
import { BotonIcono } from '../../ui/base'
import { EtiquetaEstado } from '../../ui/estados'
import { Datos, Nada, useWidget } from './comun'

export function TurnosHoy() {
  const { zonaHoraria } = useNegocioListo()
  const a = useAcciones()
  const porCancelar = usePorCancelar()
  return (
    <Datos q={useWidget<Turno[]>('turnos-hoy')}>
      {(lista) => lista.length === 0 ? <Nada>Hoy no hay turnos.</Nada> : (
        <ul className="divide-y divide-borde">
          {lista.filter((t) => !porCancelar.has(t.id)).map((t) => (
            <li key={t.id} className="flex items-center gap-2 py-1.5">
              <span className="w-12 shrink-0 font-medium">{hora(t.inicio, zonaHoraria)}</span>
              <span className="min-w-0 grow leading-tight"><span className="block truncate">{quienEs(t)}</span><span className="block truncate text-sm text-secundario">{t.servicio.nombre} · {t.profesional.nombre}</span></span>
              {t.estado === 'CONFIRMADO' ? (
                <span className="flex shrink-0">
                  {!t.llegadaEn && <BotonIcono etiqueta={`${quienEs(t)}: llegó`} onClick={() => a.llego(t)}><DoorOpen size={17} /></BotonIcono>}
                  <BotonIcono etiqueta={`${quienEs(t)}: atendido`} onClick={() => a.atender(t)}><CheckCheck size={17} /></BotonIcono>
                  {!t.llegadaEn && <BotonIcono etiqueta={`${quienEs(t)}: ausente`} onClick={() => a.ausente(t)}><UserX size={17} /></BotonIcono>}
                </span>
              ) : <EtiquetaEstado estado={t.estado} />}
            </li>
          ))}
        </ul>
      )}
    </Datos>
  )
}
