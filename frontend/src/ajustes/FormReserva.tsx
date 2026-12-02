import { useState, type FormEvent } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { mensajeDe, put } from '../lib/api'
import { useNegocioListo, useServicios } from '../lib/consultas'
import type { Negocio } from '../lib/tipos'
import { avisar } from '../ui/avisos'
import { Boton, Campo, Casilla, MensajeError } from '../ui/base'

type Props = { textoBoton?: string; alGuardar?: () => void; variante?: 'marca' | 'principal' }

export function FormReserva({ textoBoton = 'Guardar', alGuardar, variante = 'marca' }: Props) {
  const n = useNegocioListo()
  const { data: servicios = [] } = useServicios()
  const qc = useQueryClient()
  const [d, setD] = useState({
    reservaOnline: n.reservaOnline, politicaDisponibilidad: n.politicaDisponibilidad, intervaloMin: n.intervaloMin,
    anticipacionMinHoras: n.anticipacionMinHoras, anticipacionMaxDias: n.anticipacionMaxDias,
    seniaVenceMin: n.seniaVenceMin, seniaHorasDevolucion: n.seniaHorasDevolucion,
  })
  const [error, setError] = useState('')
  const poner = (c: Partial<typeof d>) => setD((x) => ({ ...x, ...c }))
  const num = (clave: 'intervaloMin' | 'anticipacionMinHoras' | 'anticipacionMaxDias' | 'seniaVenceMin' | 'seniaHorasDevolucion', min: number, max: number) => ({
    type: 'number', required: true, min, max, className: 'entrada', value: Number.isNaN(d[clave]) ? '' : d[clave],
    onChange: (e: React.ChangeEvent<HTMLInputElement>) => poner({ [clave]: e.target.valueAsNumber }),
  })

  async function guardar(e: FormEvent) {
    e.preventDefault()
    setError('')
    try {
      const nuevo = await put<Negocio>('/negocio/reserva', d)
      qc.setQueryData(['negocio'], nuevo)
      if (alGuardar) alGuardar()
      else avisar('Cambios guardados')
    } catch (x) {
      setError(mensajeDe(x))
    }
  }

  const online = servicios.filter((s) => s.activo && s.reservableOnline)
  return (
    <form onSubmit={guardar} className="grid gap-5">
      <Casilla etiqueta="Activar la reserva online" ayuda={`Tus clientes reservan solos en ${location.host}/reservar/${n.slug}`}
        checked={d.reservaOnline} onChange={(e) => poner({ reservaOnline: e.target.checked })} />
      {d.reservaOnline && (
        <p className="text-sm text-secundario">
          {online.length ? `Se pueden reservar: ${online.map((s) => s.nombre).join(', ')}. ` : 'Ningún servicio se puede reservar online todavía. '}
          Se elige en cada servicio.
        </p>
      )}
      <div className="grid gap-4 sm:grid-cols-2">
        <Campo etiqueta="Horarios que se ofrecen">{(p) => (
          <select {...p} className="entrada" value={d.politicaDisponibilidad} onChange={(e) => poner({ politicaDisponibilidad: e.target.value as 'FIJA' })}>
            <option value="DURACION">Según lo que dura el servicio</option>
            <option value="FIJA">Fijos cada X minutos</option>
          </select>
        )}</Campo>
        {d.politicaDisponibilidad === 'FIJA' && <Campo etiqueta="Cada cuántos minutos">{(p) => <input {...p} {...num('intervaloMin', 5, 240)} />}</Campo>}
        <Campo etiqueta="Anticipación mínima (horas)">{(p) => <input {...p} {...num('anticipacionMinHoras', 0, 720)} />}</Campo>
        <Campo etiqueta="Hasta cuántos días adelante">{(p) => <input {...p} {...num('anticipacionMaxDias', 1, 365)} />}</Campo>
        <Campo etiqueta="Minutos para pagar la seña" ayuda="Si vence, el turno se cancela y el horario se libera.">{(p) => <input {...p} {...num('seniaVenceMin', 5, 1440)} />}</Campo>
        <Campo etiqueta="Horas para devolver la seña" ayuda="Si el cliente cancela con menos anticipación, la pierde.">{(p) => <input {...p} {...num('seniaHorasDevolucion', 0, 720)} />}</Campo>
      </div>
      {error && <MensajeError>{error}</MensajeError>}
      <div><Boton type="submit" variante={variante}>{textoBoton}</Boton></div>
    </form>
  )
}
