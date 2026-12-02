import { useState, type FormEvent } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { Trash2 } from 'lucide-react'
import { borrar, mensajeDe, post } from '../../lib/api'
import { useNegocioListo, useSesion } from '../../lib/consultas'
import { diaYHora } from '../../lib/fechas'
import { avisarError } from '../../ui/avisos'
import { Boton, BotonIcono } from '../../ui/base'
import { Datos, Nada, useWidget } from './comun'

interface Nota { id: number; autor: string; texto: string; creadoEn: string; propia: boolean }

export function Notas() {
  const { zonaHoraria } = useNegocioListo()
  const admin = useSesion().data!.rol === 'ADMIN'
  const qc = useQueryClient()
  const [texto, setTexto] = useState('')
  const refrescar = () => qc.invalidateQueries({ queryKey: ['widget', 'notas'] })
  const fallo = (e: unknown) => avisarError(mensajeDe(e))

  function agregar(e: FormEvent) {
    e.preventDefault()
    if (!texto.trim()) return
    post('/widgets/notas', { texto }).then(() => { setTexto(''); refrescar() }, fallo)
  }

  return (
    <div className="grid gap-2">
      <form onSubmit={agregar} className="flex gap-2">
        <input className="entrada min-h-9! py-1!" aria-label="Nota nueva" placeholder="Dejá una nota para el equipo" maxLength={400} value={texto} onChange={(e) => setTexto(e.target.value)} />
        <Boton chico type="submit" disabled={!texto.trim()}>Agregar</Boton>
      </form>
      <Datos q={useWidget<Nota[]>('notas')}>
        {(lista) => lista.length === 0 ? <Nada>Todavía no hay notas.</Nada> : (
          <ul className="divide-y divide-borde">
            {lista.map((n) => (
              <li key={n.id} className="flex items-start gap-1 py-1.5">
                <span className="grow leading-snug">{n.texto}<span className="block text-sm text-secundario">{n.autor}, {diaYHora(n.creadoEn, zonaHoraria)}</span></span>
                {(n.propia || admin) && <BotonIcono etiqueta="Borrar nota" onClick={() => borrar(`/widgets/notas/${n.id}`).then(refrescar, fallo)}><Trash2 size={15} /></BotonIcono>}
              </li>
            ))}
          </ul>
        )}
      </Datos>
    </div>
  )
}
