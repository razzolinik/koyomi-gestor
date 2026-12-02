import { useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api, mensajeDe, post } from '../lib/api'
import { pesos } from '../lib/dinero'
import { Boton, Cargando, MensajeError } from '../ui/base'
import { Marco } from './Marco'

/** Solo en desarrollo y demo: reemplaza a la pantalla de Mercado Pago. No cobra nada. */
export default function PagoSimulado() {
  const { referencia = '' } = useParams()
  const ir = useNavigate()
  const [error, setError] = useState('')
  const q = useQuery({ queryKey: ['pago', referencia], queryFn: () => api<{ monto: number; reserva: string }>(`/publico/pagos/simulado/${referencia}`), retry: false })
  if (q.isPending) return <Marco><Cargando /></Marco>
  if (q.isError) return <Marco><MensajeError>{mensajeDe(q.error)}</MensajeError></Marco>
  const volver = () => ir(`/reserva/${q.data.reserva}`, { replace: true })
  return (
    <Marco>
      <section className="tarjeta grid gap-4 p-6">
        <p className="text-sm text-secundario">Pago simulado: no se cobra nada. Es la demo del flujo de seña.</p>
        <h1 className="titulo text-3xl">{pesos(q.data.monto)}</h1>
        {error && <MensajeError>{error}</MensajeError>}
        <div className="flex gap-2">
          <Boton variante="principal" onClick={() => post(`/publico/pagos/simulado/${referencia}`).then(volver, (e) => setError(mensajeDe(e)))}>Simular pago aprobado</Boton>
          <Boton onClick={volver}>Volver sin pagar</Boton>
        </div>
      </section>
    </Marco>
  )
}
