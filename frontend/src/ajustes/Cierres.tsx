import { useState, type FormEvent } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { Trash2 } from 'lucide-react'
import { borrar, mensajeDe, post } from '../lib/api'
import { useBloqueos, useNegocioListo, useProfesionales } from '../lib/consultas'
import { ahoraPared, aIso, aPared, desdeFecha, diaCorto, fechaIso, horaDe, inicioDelDia, masDias } from '../lib/fechas'
import { avisarError } from '../ui/avisos'
import { Boton, BotonIcono, Campo, Vacio } from '../ui/base'

/** Feriados, vacaciones y cierres: restan disponibilidad. */
export function Cierres() {
  const { zonaHoraria: zona } = useNegocioListo()
  const hoy = inicioDelDia(ahoraPared(zona))
  const { data = [] } = useBloqueos(aIso(hoy, zona), aIso(masDias(hoy, 366), zona))
  const { data: profesionales = [] } = useProfesionales()
  const qc = useQueryClient()
  const [d, setD] = useState({ desde: fechaIso(hoy), hasta: fechaIso(hoy), horaDesde: '', horaHasta: '', profesionalId: '', motivo: '' })
  const poner = (c: Partial<typeof d>) => setD((x) => ({ ...x, ...c }))
  const refrescar = () => qc.invalidateQueries({ queryKey: ['bloqueos'] })

  async function agregar(e: FormEvent) {
    e.preventDefault()
    const fin = d.horaHasta ? desdeFecha(d.hasta, d.horaHasta) : masDias(desdeFecha(d.hasta), 1)
    try {
      await post('/bloqueos', {
        profesionalId: d.profesionalId ? Number(d.profesionalId) : null,
        inicio: aIso(desdeFecha(d.desde, d.horaDesde || '00:00'), zona),
        fin: aIso(fin, zona),
        motivo: d.motivo || null,
      })
      poner({ motivo: '' })
      refrescar()
    } catch (x) {
      avisarError(mensajeDe(x))
    }
  }

  return (
    <div className="grid gap-5">
      <form onSubmit={agregar} className="grid gap-3 sm:grid-cols-2">
        <Campo etiqueta="Desde el día">{(p) => <input {...p} type="date" required className="entrada" value={d.desde} onChange={(e) => poner({ desde: e.target.value, hasta: e.target.value > d.hasta ? e.target.value : d.hasta })} />}</Campo>
        <Campo etiqueta="Hasta el día">{(p) => <input {...p} type="date" required min={d.desde} className="entrada" value={d.hasta} onChange={(e) => poner({ hasta: e.target.value })} />}</Campo>
        <Campo etiqueta="Desde la hora" opcional ayuda="Vacío: todo el día">{(p) => <input {...p} type="time" className="entrada" value={d.horaDesde} onChange={(e) => poner({ horaDesde: e.target.value })} />}</Campo>
        <Campo etiqueta="Hasta la hora" opcional>{(p) => <input {...p} type="time" className="entrada" value={d.horaHasta} onChange={(e) => poner({ horaHasta: e.target.value })} />}</Campo>
        <Campo etiqueta="Quién">{(p) => (
          <select {...p} className="entrada" value={d.profesionalId} onChange={(e) => poner({ profesionalId: e.target.value })}>
            <option value="">Todo el local</option>
            {profesionales.filter((x) => x.activo).map((x) => <option key={x.id} value={x.id}>{x.nombre}</option>)}
          </select>
        )}</Campo>
        <Campo etiqueta="Motivo" opcional>{(p) => <input {...p} className="entrada" maxLength={160} placeholder="Feriado, vacaciones…" value={d.motivo} onChange={(e) => poner({ motivo: e.target.value })} />}</Campo>
        <div><Boton type="submit">Agregar cierre</Boton></div>
      </form>
      {data.length === 0 ? <Vacio>No hay cierres cargados.</Vacio> : (
        <ul className="grid divide-y divide-borde">
          {data.map((b) => {
            const i = aPared(b.inicio, zona)
            const f = aPared(b.fin, zona)
            const entero = horaDe(i) === '00:00' && horaDe(f) === '00:00'
            const ultimo = entero ? masDias(f, -1) : f
            return (
              <li key={b.id} className="flex items-center justify-between gap-3 py-2">
                <span>
                  <b className="font-medium">{diaCorto(i)}{fechaIso(i) !== fechaIso(ultimo) && ` al ${diaCorto(ultimo)}`}</b>
                  {!entero && `, ${horaDe(i)} a ${horaDe(f)}`}
                  <span className="text-secundario"> · {b.profesionalId ? profesionales.find((p) => p.id === b.profesionalId)?.nombre : 'Todo el local'}{b.motivo && ` · ${b.motivo}`}</span>
                </span>
                <BotonIcono etiqueta="Quitar cierre" onClick={() => borrar(`/bloqueos/${b.id}`).then(refrescar, (x) => avisarError(mensajeDe(x)))}><Trash2 size={16} /></BotonIcono>
              </li>
            )
          })}
        </ul>
      )}
    </div>
  )
}
