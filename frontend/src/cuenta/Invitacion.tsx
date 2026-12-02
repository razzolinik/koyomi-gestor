import { useState, type FormEvent } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { api, mensajeDe, post } from '../lib/api'
import { Boton, Campo, Cargando, MensajeError } from '../ui/base'
import { Pantalla } from './Pantalla'

export default function Invitacion() {
  const { token = '' } = useParams()
  const qc = useQueryClient()
  const ir = useNavigate()
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const info = useQuery({
    queryKey: ['invitacion', token], retry: false,
    queryFn: () => api<{ negocio: string; nombre: string; email: string }>(`/auth/invitacion/${encodeURIComponent(token)}`),
  })

  async function enviar(e: FormEvent) {
    e.preventDefault()
    setError('')
    try {
      await post('/auth/invitacion/aceptar', { token, password })
      qc.clear()
      ir('/hoy', { replace: true })
    } catch (x) {
      setError(mensajeDe(x))
    }
  }

  if (info.isPending) return <Cargando />
  if (info.isError) return <Pantalla titulo="Invitación"><MensajeError>{mensajeDe(info.error)}</MensajeError></Pantalla>
  return (
    <Pantalla titulo={`Sumate a ${info.data.negocio}`}>
      <form onSubmit={enviar} className="grid gap-4">
        <p>Hola {info.data.nombre}. Vas a ingresar con <b>{info.data.email}</b>.</p>
        <Campo etiqueta="Elegí una contraseña" ayuda="Al menos 10 caracteres">
          {(p) => <input {...p} className="entrada" type="password" autoComplete="new-password" required minLength={10} maxLength={72} value={password} onChange={(e) => setPassword(e.target.value)} />}
        </Campo>
        {error && <MensajeError>{error}</MensajeError>}
        <Boton type="submit" variante="principal">Entrar</Boton>
      </form>
    </Pantalla>
  )
}
