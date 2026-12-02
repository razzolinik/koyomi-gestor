import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { api, mensajeDe, post } from '../lib/api'
import { useSesion } from '../lib/consultas'
import type { Sesion } from '../lib/tipos'
import { Boton, Campo, MensajeError } from '../ui/base'
import { Pantalla } from './Pantalla'

const esquema = z.object({ email: z.string().min(1, 'Escribí tu email'), password: z.string().min(1, 'Escribí tu contraseña') })
type Datos = z.infer<typeof esquema>

export function Ingresar() {
  const sesion = useSesion()
  const qc = useQueryClient()
  const ir = useNavigate()
  const [error, setError] = useState('')
  const f = useForm<Datos>({ resolver: zodResolver(esquema) })

  if (sesion.data) return <Navigate to="/hoy" replace />

  const enviar = f.handleSubmit(async (d) => {
    setError('')
    try {
      await post('/auth/login', d)
      qc.removeQueries({ queryKey: ['negocio'] })
      await qc.fetchQuery({ queryKey: ['sesion'], queryFn: () => api<Sesion>('/auth/me') })
      ir('/hoy', { replace: true })
    } catch (e) {
      setError(mensajeDe(e))
    }
  })

  return (
    <Pantalla titulo="Ingresar" pie={<>¿Todavía no tenés cuenta? <Link className="font-bold text-sage underline" to="/crear-cuenta">Creá la de tu negocio</Link></>}>
      <form onSubmit={enviar} noValidate className="grid gap-4">
        <Campo etiqueta="Email" error={f.formState.errors.email?.message}>
          {(p) => <input {...p} className="entrada" type="email" autoComplete="email" {...f.register('email')} />}
        </Campo>
        <Campo etiqueta="Contraseña" error={f.formState.errors.password?.message}>
          {(p) => <input {...p} className="entrada" type="password" autoComplete="current-password" {...f.register('password')} />}
        </Campo>
        {error && <MensajeError>{error}</MensajeError>}
        <Boton type="submit" variante="principal" disabled={f.formState.isSubmitting}>Ingresar</Boton>
      </form>
    </Pantalla>
  )
}
