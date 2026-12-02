import { useState, type FormEvent } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { mensajeDe, put } from '../lib/api'
import { useNegocioListo } from '../lib/consultas'
import type { Negocio } from '../lib/tipos'
import { avisar } from '../ui/avisos'
import { Boton, Campo, Casilla, MensajeError } from '../ui/base'

type Props = { textoBoton?: string; alGuardar?: () => void; variante?: 'marca' | 'principal' }

export function FormRecordatorios({ textoBoton = 'Guardar', alGuardar, variante = 'marca' }: Props) {
  const n = useNegocioListo()
  const qc = useQueryClient()
  const [d, setD] = useState({ recordatoriosActivos: n.recordatoriosActivos, recordatorio24h: n.recordatorio24h, recordatorio2h: n.recordatorio2h, canal: n.canal, googleCalendar: n.googleCalendar })
  const [error, setError] = useState('')
  const poner = (c: Partial<typeof d>) => setD((x) => ({ ...x, ...c }))

  async function guardar(e: FormEvent) {
    e.preventDefault()
    setError('')
    try {
      qc.setQueryData(['negocio'], await put<Negocio>('/negocio/recordatorios', d))
      if (alGuardar) alGuardar()
      else avisar('Cambios guardados')
    } catch (x) {
      setError(mensajeDe(x))
    }
  }

  return (
    <form onSubmit={guardar} className="grid gap-5">
      <Casilla etiqueta="Enviar recordatorios automáticos" ayuda="Solo a quienes aceptaron recibir mensajes. Los envía n8n." checked={d.recordatoriosActivos} onChange={(e) => poner({ recordatoriosActivos: e.target.checked })} />
      {d.recordatoriosActivos && (
        <div className="grid gap-4 border-l-2 border-borde pl-4">
          <fieldset className="grid gap-1.5">
            <legend className="mb-1 text-sm font-medium">Cuándo</legend>
            <Casilla etiqueta="24 horas antes" checked={d.recordatorio24h} onChange={(e) => poner({ recordatorio24h: e.target.checked })} />
            <Casilla etiqueta="2 horas antes" checked={d.recordatorio2h} onChange={(e) => poner({ recordatorio2h: e.target.checked })} />
          </fieldset>
          <Campo etiqueta="Por dónde">{(p) => (
            <select {...p} className="entrada max-w-60" value={d.canal} onChange={(e) => poner({ canal: e.target.value as 'WHATSAPP' })}>
              <option value="WHATSAPP">WhatsApp</option>
              <option value="TELEGRAM">Telegram</option>
            </select>
          )}</Campo>
        </div>
      )}
      <Casilla etiqueta="Sincronizar con Google Calendar" ayuda="n8n crea, mueve y borra los eventos." checked={d.googleCalendar} onChange={(e) => poner({ googleCalendar: e.target.checked })} />
      {error && <MensajeError>{error}</MensajeError>}
      <div><Boton type="submit" variante={variante}>{textoBoton}</Boton></div>
    </form>
  )
}
