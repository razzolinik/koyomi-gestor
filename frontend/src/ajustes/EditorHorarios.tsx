import { useEffect, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { Copy, Plus, Trash2 } from 'lucide-react'
import { mensajeDe, put } from '../lib/api'
import { useHorarios } from '../lib/consultas'
import { DIAS } from '../lib/fechas'
import type { Franja } from '../lib/tipos'
import { avisar } from '../ui/avisos'
import { Boton, BotonIcono, Cargando, MensajeError } from '../ui/base'

const BASE: Franja[] = [1, 2, 3, 4, 5].flatMap((d) => [{ diaSemana: d, desde: '09:00', hasta: '18:00' }])

/** Horario del local (profesionalId null) o el propio de un profesional. */
export function EditorHorarios({ profesionalId, sugerir, textoBoton = 'Guardar horario', alGuardar, variante = 'marca' }: {
  profesionalId: number | null; sugerir?: boolean; textoBoton?: string; alGuardar?: () => void; variante?: 'marca' | 'principal'
}) {
  const { data } = useHorarios()
  const qc = useQueryClient()
  const [franjas, setFranjas] = useState<Franja[] | null>(null)
  const [error, setError] = useState('')
  const [guardando, setGuardando] = useState(false)

  useEffect(() => {
    if (!data) return
    const propias = data.filter((h) => h.profesionalId === profesionalId)
      .map((h) => ({ diaSemana: h.diaSemana, desde: h.desde.slice(0, 5), hasta: h.hasta.slice(0, 5) }))
    setFranjas(propias.length || !sugerir ? propias : BASE)
  }, [data, profesionalId, sugerir])

  if (!franjas) return <Cargando />
  const cambiar = (i: number, c: Partial<Franja>) => setFranjas(franjas.map((f, j) => (j === i ? { ...f, ...c } : f)))

  async function guardar() {
    setError('')
    setGuardando(true)
    try {
      await put(`/horarios${profesionalId ? `?profesionalId=${profesionalId}` : ''}`, { franjas })
      await qc.invalidateQueries({ queryKey: ['horarios'] })
      if (alGuardar) alGuardar()
      else avisar('Horario guardado')
    } catch (e) {
      setError(mensajeDe(e))
    } finally {
      setGuardando(false)
    }
  }

  return (
    <div className="grid gap-4">
      <ul className="grid divide-y divide-borde">
        {DIAS.map((dia, i) => {
          const n = i + 1
          const lista = franjas.map((f, j) => ({ f, j })).filter(({ f }) => f.diaSemana === n)
          return (
            <li key={dia} className="flex flex-wrap items-start gap-x-4 gap-y-2 py-2.5">
              <span className="w-24 pt-2 font-medium first-letter:uppercase">{dia}</span>
              <div className="grid grow gap-2">
                {lista.length === 0 && <span className="pt-2 text-secundario">{profesionalId ? 'No atiende' : 'Cerrado'}</span>}
                {lista.map(({ f, j }) => (
                  <div key={j} className="flex items-center gap-2">
                    <input type="time" aria-label={`${dia}: desde`} className="entrada w-30!" value={f.desde} onChange={(e) => cambiar(j, { desde: e.target.value })} />
                    <span>a</span>
                    <input type="time" aria-label={`${dia}: hasta`} className="entrada w-30!" value={f.hasta} onChange={(e) => cambiar(j, { hasta: e.target.value })} />
                    <BotonIcono etiqueta={`Quitar franja del ${dia}`} onClick={() => setFranjas(franjas.filter((_, k) => k !== j))}><Trash2 size={16} /></BotonIcono>
                  </div>
                ))}
              </div>
              <div className="flex">
                <BotonIcono etiqueta={`Agregar franja al ${dia}`} onClick={() => setFranjas([...franjas, { diaSemana: n, desde: lista.length ? '15:00' : '09:00', hasta: lista.length ? '19:00' : '13:00' }])}><Plus size={17} /></BotonIcono>
                {i > 0 && (
                  <BotonIcono etiqueta={`Copiar el ${DIAS[i - 1]} al ${dia}`} onClick={() => setFranjas([
                    ...franjas.filter((f) => f.diaSemana !== n),
                    ...franjas.filter((f) => f.diaSemana === i).map((f) => ({ ...f, diaSemana: n })),
                  ])}><Copy size={16} /></BotonIcono>
                )}
              </div>
            </li>
          )
        })}
      </ul>
      {error && <MensajeError>{error}</MensajeError>}
      <div><Boton variante={variante} onClick={guardar} disabled={guardando}>{textoBoton}</Boton></div>
    </div>
  )
}
