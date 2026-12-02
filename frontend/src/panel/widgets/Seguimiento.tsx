import { Link } from 'react-router-dom'
import { useNegocioListo } from '../../lib/consultas'
import { ahoraPared, desdeFecha, diaCorto, fechaIso } from '../../lib/fechas'
import { linkWhatsapp } from '../../lib/telefono'
import { Datos, Nada, useWidget } from './comun'

interface S { tipo: 'VACUNAS' | 'NO_VUELVEN'; items: { clienteId: number; quien: string; telefono: string; fecha: string }[] }

/** Según el rubro: vacunas por vencer o clientes que no vuelven hace dos meses. */
export function Seguimiento() {
  const n = useNegocioListo()
  const hoy = fechaIso(ahoraPared(n.zonaHoraria))
  return (
    <Datos q={useWidget<S>('seguimiento')}>
      {(s) => (
        <>
          <p className="text-sm text-secundario">{s.tipo === 'VACUNAS' ? 'Vacunas vencidas o por vencer en 30 días' : 'No vuelven hace más de dos meses'}</p>
          {s.items.length === 0 ? <Nada>Todo al día.</Nada> : (
            <ul className="divide-y divide-borde">
              {s.items.map((x, i) => (
                <li key={i} className="flex items-center gap-2 py-1.5">
                  <Link className="min-w-0 grow truncate hover:underline" to={`/clientes/${x.clienteId}`}>{x.quien}</Link>
                  <span className={`shrink-0 text-sm ${s.tipo === 'VACUNAS' && x.fecha < hoy ? 'text-error' : 'text-secundario'}`}>{s.tipo === 'VACUNAS' && x.fecha < hoy && 'Vencida '}{diaCorto(desdeFecha(x.fecha))}</span>
                  <a className="text-sm underline" target="_blank" rel="noreferrer" href={linkWhatsapp(x.telefono, s.tipo === 'VACUNAS' ? `Hola, te escribimos de ${n.nombre}: se acerca la fecha de la vacuna de ${x.quien.split(' (')[0]}. ¿Te damos un turno?` : `Hola ${x.quien.split(' ')[0]}, te escribimos de ${n.nombre}. ¿Querés que te demos un turno?`)}>Avisar</a>
                </li>
              ))}
            </ul>
          )}
        </>
      )}
    </Datos>
  )
}
