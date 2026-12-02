import { useState } from 'react'
import { NuevoTurno } from '../../agenda/NuevoTurno'
import { useNegocioListo, useServicios } from '../../lib/consultas'
import { aPared, diaCorto, fechaIso, horaDe } from '../../lib/fechas'
import { Datos, Nada, useWidget } from './comun'

interface Hueco { profesionalId: number; profesional: string; inicio: string }

/** Los primeros horarios disponibles, para ofrecer por teléfono. */
export function HuecosLibres() {
  const { zonaHoraria: z } = useNegocioListo()
  const { data: servicios = [] } = useServicios()
  const [servicio, setServicio] = useState('')
  const [elegido, setElegido] = useState<Hueco | null>(null)
  const q = useWidget<Hueco[]>(`huecos-libres${servicio ? `?servicioId=${servicio}` : ''}`)
  return (
    <div className="grid gap-2">
      <select className="entrada min-h-9! py-1!" aria-label="Servicio" value={servicio} onChange={(e) => setServicio(e.target.value)}>
        <option value="">Cualquier servicio (30 min)</option>
        {servicios.filter((s) => s.activo).map((s) => <option key={s.id} value={s.id}>{s.nombre}</option>)}
      </select>
      <Datos q={q}>
        {(lista) => lista.length === 0 ? <Nada>No hay huecos en los próximos 7 días.</Nada> : (
          <ul className="grid gap-0.5">
            {lista.map((h, i) => {
              const d = aPared(h.inicio, z)
              const nuevoDia = i === 0 || fechaIso(aPared(lista[i - 1].inicio, z)) !== fechaIso(d)
              return (
                <li key={h.inicio + h.profesionalId}>
                  {nuevoDia && <p className="mt-1 text-sm text-secundario first-letter:uppercase">{diaCorto(d)}</p>}
                  <button type="button" className="flex w-full gap-3 rounded-sm px-2 py-1 text-left hover:bg-sage-suave" onClick={() => setElegido(h)}><b className="font-medium">{horaDe(d)}</b><span className="truncate text-secundario">{h.profesional}</span></button>
                </li>
              )
            })}
          </ul>
        )}
      </Datos>
      {elegido && <NuevoTurno fecha={aPared(elegido.inicio, z)} hueco={{ inicio: aPared(elegido.inicio, z), profesionalId: elegido.profesionalId, servicioId: servicio ? Number(servicio) : undefined }} alCerrar={() => setElegido(null)} />}
    </div>
  )
}
