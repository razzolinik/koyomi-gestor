import { quienEs } from '../../agenda/acciones'
import { useNegocioListo } from '../../lib/consultas'
import { ahoraPared, aPared, diaLargo, horaDe, mismoDia } from '../../lib/fechas'
import type { Turno } from '../../lib/tipos'
import { EtiquetaEstado } from '../../ui/estados'
import { Datos, Nada, useWidget } from './comun'

export function ProximoTurno() {
  const { zonaHoraria: z } = useNegocioListo()
  const q = useWidget<Turno | null>('proximo-turno')
  return (
    <Datos q={q}>
      {(t) => {
        if (!t) return <Nada>No hay turnos próximos.</Nada>
        const d = aPared(t.inicio, z)
        return (
          <div className="grid justify-items-start gap-1">
            <p className="titulo text-3xl">{horaDe(d)}</p>
            <p className="text-lg font-bold">{quienEs(t)}</p>
            <p className="text-secundario">{!mismoDia(d, ahoraPared(z)) && `${diaLargo(d)}, `}{t.servicio.nombre}</p>
            <EtiquetaEstado estado={t.estado} />
            {t.notas && <p className="mt-1 whitespace-pre-line">{t.notas}</p>}
          </div>
        )
      }}
    </Datos>
  )
}
