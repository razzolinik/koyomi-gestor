import { useState, type FormEvent } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { Pencil, Plus } from 'lucide-react'
import { mensajeDe, post, put } from '../lib/api'
import { useServicios } from '../lib/consultas'
import { pesos } from '../lib/dinero'
import { duracion } from '../lib/fechas'
import type { Servicio } from '../lib/tipos'
import { Boton, BotonIcono, Campo, Casilla, Cargando, Dialogo, MensajeError, Vacio } from '../ui/base'

const NUEVO: Omit<Servicio, 'id' | 'montoSenia'> = {
  nombre: '', duracionMin: 30, margenMin: 0, precio: null, pideSenia: false, seniaTipo: 'PORCENTAJE', seniaValor: 30, reservableOnline: true, activo: true,
}

export function EditorServicios() {
  const { data, isPending } = useServicios()
  const [editando, setEditando] = useState<Servicio | 'nuevo' | null>(null)
  if (isPending) return <Cargando />
  return (
    <div className="grid gap-3">
      {data?.length === 0 && <Vacio>Todavía no hay servicios. Agregá el primero para poder dar turnos.</Vacio>}
      <ul className="grid divide-y divide-borde">
        {data?.map((s) => (
          <li key={s.id} className={`flex items-center gap-3 py-2 ${s.activo ? '' : 'opacity-60'}`}>
            <div className="min-w-0 grow">
              <b className="font-medium">{s.nombre}</b>{!s.activo && ' (inactivo)'}
              <p className="text-sm text-secundario">
                {duracion(s.duracionMin)}
                {s.margenMin > 0 && ` + ${s.margenMin} min de margen`}
                {s.precio != null && ` · ${pesos(s.precio)}`}
                {s.pideSenia && <span className="text-lila"> · Seña {pesos(s.montoSenia)}</span>}
                {!s.reservableOnline && ' · Solo por recepción'}
              </p>
            </div>
            <BotonIcono etiqueta={`Editar ${s.nombre}`} onClick={() => setEditando(s)}><Pencil size={16} /></BotonIcono>
          </li>
        ))}
      </ul>
      <div><Boton icono={<Plus size={17} />} onClick={() => setEditando('nuevo')}>Agregar servicio</Boton></div>
      {editando && <FormServicio servicio={editando === 'nuevo' ? null : editando} alCerrar={() => setEditando(null)} />}
    </div>
  )
}

function FormServicio({ servicio, alCerrar }: { servicio: Servicio | null; alCerrar: () => void }) {
  const qc = useQueryClient()
  const [d, setD] = useState(() => {
    if (!servicio) return NUEVO
    const { id: _i, montoSenia: _m, ...resto } = servicio
    return { ...resto, seniaTipo: resto.seniaTipo ?? 'PORCENTAJE', seniaValor: resto.seniaValor ?? 30 }
  })
  const [error, setError] = useState('')
  const poner = (c: Partial<typeof d>) => setD((x) => ({ ...x, ...c }))

  async function guardar(e: FormEvent) {
    e.preventDefault()
    const cuerpo = { ...d, seniaTipo: d.pideSenia ? d.seniaTipo : null, seniaValor: d.pideSenia ? d.seniaValor : null }
    try {
      await (servicio ? put(`/servicios/${servicio.id}`, cuerpo) : post('/servicios', cuerpo))
      await qc.invalidateQueries({ queryKey: ['servicios'] })
      alCerrar()
    } catch (x) {
      setError(mensajeDe(x))
    }
  }

  const numero = (v: number) => (Number.isNaN(v) ? null : v)
  return (
    <Dialogo titulo={servicio ? 'Editar servicio' : 'Nuevo servicio'} alCerrar={alCerrar}>
      <form onSubmit={guardar} className="grid gap-4">
        <Campo etiqueta="Nombre">{(p) => <input {...p} className="entrada" required maxLength={120} autoFocus value={d.nombre} onChange={(e) => poner({ nombre: e.target.value })} />}</Campo>
        <div className="grid gap-4 sm:grid-cols-3">
          <Campo etiqueta="Duración (min)">{(p) => <input {...p} className="entrada" type="number" required min={5} max={720} step={5} value={d.duracionMin} onChange={(e) => poner({ duracionMin: e.target.valueAsNumber })} />}</Campo>
          <Campo etiqueta="Margen (min)">{(p) => <input {...p} className="entrada" type="number" required min={0} max={240} step={5} value={d.margenMin} onChange={(e) => poner({ margenMin: e.target.valueAsNumber })} />}</Campo>
          <Campo etiqueta="Precio" opcional>{(p) => <input {...p} className="entrada" type="number" min={0} value={d.precio ?? ''} onChange={(e) => poner({ precio: numero(e.target.valueAsNumber) })} />}</Campo>
        </div>
        <Casilla etiqueta="Pide seña para reservar online" checked={d.pideSenia} onChange={(e) => poner({ pideSenia: e.target.checked })} />
        {d.pideSenia && (
          <div className="grid gap-4 rounded-sm bg-lila-suave p-3 sm:grid-cols-2">
            <Campo etiqueta="Tipo">{(p) => (
              <select {...p} className="entrada" value={d.seniaTipo!} onChange={(e) => poner({ seniaTipo: e.target.value as 'FIJO' })}>
                <option value="PORCENTAJE">Porcentaje del precio</option>
                <option value="FIJO">Monto fijo</option>
              </select>
            )}</Campo>
            <Campo etiqueta={d.seniaTipo === 'FIJO' ? 'Monto' : 'Porcentaje'}>{(p) => <input {...p} className="entrada" type="number" required min={1} max={d.seniaTipo === 'FIJO' ? undefined : 100} value={d.seniaValor ?? ''} onChange={(e) => poner({ seniaValor: numero(e.target.valueAsNumber) })} />}</Campo>
          </div>
        )}
        <Casilla etiqueta="Se puede reservar online" checked={d.reservableOnline} onChange={(e) => poner({ reservableOnline: e.target.checked })} />
        {servicio && <Casilla etiqueta="Activo" ayuda="Si lo desactivás no se borra: deja de ofrecerse." checked={d.activo} onChange={(e) => poner({ activo: e.target.checked })} />}
        {error && <MensajeError>{error}</MensajeError>}
        <div className="flex justify-end gap-2"><Boton onClick={alCerrar}>Volver</Boton><Boton type="submit" variante="principal">Guardar servicio</Boton></div>
      </form>
    </Dialogo>
  )
}
