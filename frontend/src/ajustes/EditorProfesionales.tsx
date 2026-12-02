import { useState, type FormEvent } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { CalendarArrowDown, Clock, Pencil, Plus } from 'lucide-react'
import { mensajeDe, post, put } from '../lib/api'
import { useHorarios, useProfesionales, useServicios } from '../lib/consultas'
import type { Profesional } from '../lib/tipos'
import { Boton, BotonIcono, Campo, Casilla, Cargando, Dialogo, MensajeError, Vacio } from '../ui/base'
import { EditorHorarios } from './EditorHorarios'

const COLORES = ['#4E6B57', '#2F5D86', '#85601E', '#6E5A96', '#1F6670', '#A3283C', '#5B7A3A', '#8A4B6E']

export function EditorProfesionales() {
  const { data, isPending } = useProfesionales()
  const { data: horarios = [] } = useHorarios()
  const { data: servicios = [] } = useServicios()
  const [editando, setEditando] = useState<Profesional | 'nuevo' | null>(null)
  const [horarioDe, setHorarioDe] = useState<Profesional | null>(null)
  if (isPending) return <Cargando />
  return (
    <div className="grid gap-3">
      {data?.length === 0 && <Vacio>Agregá al menos un profesional para tener agenda.</Vacio>}
      <ul className="grid divide-y divide-borde">
        {data?.map((p) => (
          <li key={p.id} className={`flex items-center gap-3 py-2 ${p.activo ? '' : 'opacity-60'}`}>
            <span aria-hidden className="size-3.5 shrink-0 rounded-full" style={{ background: p.color }} />
            <div className="min-w-0 grow">
              <b className="font-medium">{p.nombre}</b>{!p.activo && ' (inactivo)'}
              <p className="truncate text-sm text-secundario">
                {servicios.filter((s) => p.servicios.includes(s.id)).map((s) => s.nombre).join(', ') || 'Sin servicios asignados'}
                {' · '}{horarios.some((h) => h.profesionalId === p.id) ? 'Horario propio' : 'Horario del local'}
              </p>
            </div>
            <a className="inline-grid size-9 place-items-center rounded-sm text-secundario hover:bg-sage-suave" href={`/api/profesionales/${p.id}/calendario.ics`} aria-label={`Exportar agenda de ${p.nombre}`} title="Exportar agenda (.ics)"><CalendarArrowDown size={17} /></a>
            <BotonIcono etiqueta={`Horario de ${p.nombre}`} onClick={() => setHorarioDe(p)}><Clock size={17} /></BotonIcono>
            <BotonIcono etiqueta={`Editar ${p.nombre}`} onClick={() => setEditando(p)}><Pencil size={16} /></BotonIcono>
          </li>
        ))}
      </ul>
      <div><Boton icono={<Plus size={17} />} onClick={() => setEditando('nuevo')}>Agregar profesional</Boton></div>
      {editando && <FormProfesional profesional={editando === 'nuevo' ? null : editando} cantidad={data?.length ?? 0} alCerrar={() => setEditando(null)} />}
      {horarioDe && (
        <Dialogo titulo={`Horario de ${horarioDe.nombre}`} alCerrar={() => setHorarioDe(null)}>
          <p className="mb-3 text-secundario">Dejalo vacío para que use el horario del local.</p>
          <EditorHorarios profesionalId={horarioDe.id} alGuardar={() => setHorarioDe(null)} />
        </Dialogo>
      )}
    </div>
  )
}

function FormProfesional({ profesional, cantidad, alCerrar }: { profesional: Profesional | null; cantidad: number; alCerrar: () => void }) {
  const { data: servicios = [] } = useServicios()
  const qc = useQueryClient()
  const [d, setD] = useState({
    nombre: profesional?.nombre ?? '', color: profesional?.color ?? COLORES[cantidad % COLORES.length], activo: profesional?.activo ?? true,
    servicios: profesional?.servicios ?? servicios.filter((s) => s.activo).map((s) => s.id),
  })
  const [error, setError] = useState('')
  const poner = (c: Partial<typeof d>) => setD((x) => ({ ...x, ...c }))

  async function guardar(e: FormEvent) {
    e.preventDefault()
    try {
      await (profesional ? put(`/profesionales/${profesional.id}`, d) : post('/profesionales', d))
      await qc.invalidateQueries({ queryKey: ['profesionales'] })
      alCerrar()
    } catch (x) {
      setError(mensajeDe(x))
    }
  }

  return (
    <Dialogo titulo={profesional ? 'Editar profesional' : 'Nuevo profesional'} alCerrar={alCerrar}>
      <form onSubmit={guardar} className="grid gap-4">
        <Campo etiqueta="Nombre">{(p) => <input {...p} className="entrada" required maxLength={120} autoFocus value={d.nombre} onChange={(e) => poner({ nombre: e.target.value })} />}</Campo>
        <fieldset>
          <legend className="mb-1.5 text-sm font-medium">Color en la agenda</legend>
          <div className="flex flex-wrap gap-2">
            {COLORES.map((c) => (
              <label key={c} className="cursor-pointer rounded-full has-checked:outline-2 has-checked:outline-offset-2 has-checked:outline-texto has-focus-visible:outline-2">
                <input type="radio" name="color" className="sr-only" aria-label={c} checked={d.color === c} onChange={() => poner({ color: c })} />
                <span className="block size-7 rounded-full" style={{ background: c }} />
              </label>
            ))}
          </div>
        </fieldset>
        <fieldset className="grid gap-1.5">
          <legend className="mb-1.5 text-sm font-medium">Servicios que hace</legend>
          {servicios.filter((s) => s.activo).map((s) => (
            <Casilla key={s.id} etiqueta={s.nombre} checked={d.servicios.includes(s.id)}
              onChange={(e) => poner({ servicios: e.target.checked ? [...d.servicios, s.id] : d.servicios.filter((x) => x !== s.id) })} />
          ))}
          {servicios.length === 0 && <p className="text-secundario">Todavía no hay servicios cargados.</p>}
        </fieldset>
        {profesional && <Casilla etiqueta="Activo" ayuda="Si lo desactivás, deja de aparecer en la agenda." checked={d.activo} onChange={(e) => poner({ activo: e.target.checked })} />}
        {error && <MensajeError>{error}</MensajeError>}
        <div className="flex justify-end gap-2"><Boton onClick={alCerrar}>Volver</Boton><Boton type="submit" variante="principal">Guardar profesional</Boton></div>
      </form>
    </Dialogo>
  )
}
