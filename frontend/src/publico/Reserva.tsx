import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { CalendarArrowDown } from 'lucide-react'
import { api, mensajeDe, post } from '../lib/api'
import { pesos } from '../lib/dinero'
import { aPared, diaLargo, hora, horaDe } from '../lib/fechas'
import { setAcento } from '../lib/tema'
import type { Acento, EstadoSenia, EstadoTurno } from '../lib/tipos'
import { Boton, Cargando, MensajeError } from '../ui/base'
import { EtiquetaEstado, EtiquetaSenia } from '../ui/estados'
import { Marco } from './Marco'

interface Reserva {
  negocio: string; slug: string; telefonoNegocio: string | null; zonaHoraria: string; acento: Acento
  servicio: string; profesional: string; inicio: string; fin: string; estado: EstadoTurno
  senia: EstadoSenia; montoSenia: number | null; seniaVence: string | null; seniaHorasDevolucion: number; cancelable: boolean
}

const TITULOS: Record<EstadoTurno, string> = {
  PENDIENTE: 'Falta la seña para confirmar', CONFIRMADO: 'Tu turno está confirmado', ATENDIDO: 'Gracias por venir',
  AUSENTE: 'No registramos tu visita', CANCELADO: 'El turno está cancelado',
}

export default function Reserva() {
  const { token = '' } = useParams()
  const qc = useQueryClient()
  const q = useQuery({
    queryKey: ['reserva', token],
    queryFn: () => api<Reserva>(`/publico/reservas/${token}`),
    // Mientras espera el pago se consulta seguido: el aviso de Mercado Pago llega por atrás.
    refetchInterval: (x) => (x.state.data?.estado === 'PENDIENTE' ? 4000 : false),
  })
  const [error, setError] = useState('')
  const [preguntando, setPreguntando] = useState(false)
  const r = q.data
  useEffect(() => { if (r) setAcento(r.acento) }, [r])

  if (q.isPending) return <Marco><Cargando /></Marco>
  if (!r) return <Marco><h1 className="titulo text-2xl">No encontramos la reserva</h1><MensajeError>{mensajeDe(q.error)}</MensajeError></Marco>
  const inicio = aPared(r.inicio, r.zonaHoraria)
  const aTiempo = new Date(r.inicio).getTime() - Date.now() >= r.seniaHorasDevolucion * 3_600_000

  async function pagar() {
    try {
      location.assign((await post<{ link: string }>(`/publico/reservas/${token}/pago`)).link)
    } catch (e) {
      setError(mensajeDe(e))
    }
  }
  async function cancelar() {
    try {
      qc.setQueryData(['reserva', token], await post<Reserva>(`/publico/reservas/${token}/cancelar`))
      setPreguntando(false)
    } catch (e) {
      setError(mensajeDe(e))
    }
  }

  return (
    <Marco>
      <header><p className="text-secundario">{r.negocio}</p><h1 className="titulo text-3xl">{TITULOS[r.estado]}</h1></header>
      <section className="tarjeta grid gap-5 p-5">
        <div className="flex flex-wrap gap-2" role="status"><EtiquetaEstado estado={r.estado} /><EtiquetaSenia estado={r.senia} /></div>
        <div>
          <p className="text-xl font-bold first-letter:uppercase">{diaLargo(inicio)}, {horaDe(inicio)}</p>
          <p className="text-secundario">{r.servicio} con {r.profesional}</p>
        </div>
        {r.estado === 'PENDIENTE' && r.senia === 'PENDIENTE' && (
          <div className="grid gap-3 rounded-sm bg-lila-suave p-4">
            <p className="text-lila">Guardamos tu horario{r.seniaVence && ` hasta las ${hora(r.seniaVence, r.zonaHoraria)}`}. Pagá la seña de {pesos(r.montoSenia ?? 0)} para confirmarlo.</p>
            <Boton variante="principal" onClick={pagar}>Pagar la seña</Boton>
          </div>
        )}
        {error && <MensajeError>{error}</MensajeError>}
        {r.cancelable && (
          <div className="flex flex-wrap gap-2">
            <a className="inline-flex min-h-10 items-center gap-1.5 rounded-sm border border-borde px-4 hover:bg-sage-suave" href={`/api/publico/reservas/${token}/calendario.ics`}><CalendarArrowDown size={17} aria-hidden /> Agregar al calendario</a>
            <Boton variante="peligro" aria-expanded={preguntando} onClick={() => setPreguntando(!preguntando)}>Cancelar el turno</Boton>
          </div>
        )}
        {preguntando && r.cancelable && (
          <div className="grid gap-3 rounded-sm bg-error-suave p-4">
            <p>¿Cancelamos el turno?{r.senia === 'PAGADA' && (aTiempo ? ' Te devolvemos la seña.' : ` Faltan menos de ${r.seniaHorasDevolucion} horas, así que la seña no se devuelve.`)}</p>
            <div className="flex gap-2"><Boton variante="peligro" onClick={cancelar}>Sí, cancelar</Boton><Boton onClick={() => setPreguntando(false)}>No, lo mantengo</Boton></div>
          </div>
        )}
      </section>
      {!r.cancelable && <p><Link className="font-bold text-sage underline" to={`/reservar/${r.slug}`}>Reservar otro turno</Link></p>}
    </Marco>
  )
}
