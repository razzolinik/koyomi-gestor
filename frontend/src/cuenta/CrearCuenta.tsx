import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { api, ErrorApi, mensajeDe, post } from '../lib/api'
import { aE164 } from '../lib/telefono'
import type { Preset } from '../lib/tipos'
import { Boton, Campo, MensajeError } from '../ui/base'
import { Pantalla } from './Pantalla'

const esquema = z.object({
  negocio: z.string().trim().min(1, 'Escribí el nombre del negocio').max(120),
  rubro: z.string().min(1, 'Elegí un rubro'),
  telefono: z.string().refine((t) => !t || aE164(t), 'Escribilo con característica, por ejemplo 11 2233-4455'),
  slug: z.string().min(3, 'Al menos 3 caracteres').max(60).regex(/^[a-z0-9]+(-[a-z0-9]+)*$/, 'Solo minúsculas, números y guiones'),
  nombre: z.string().trim().min(1, 'Escribí tu nombre').max(120),
  email: z.email('Revisá el email'),
  password: z.string().min(10, 'Al menos 10 caracteres').max(72),
})
type Datos = z.infer<typeof esquema>

export const aSlug = (t: string) =>
  t.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '').slice(0, 60)

export default function CrearCuenta() {
  const presets = useQuery({ queryKey: ['presets'], queryFn: () => api<Preset[]>('/presets'), staleTime: Infinity })
  const qc = useQueryClient()
  const ir = useNavigate()
  const [error, setError] = useState('')
  const f = useForm<Datos>({ resolver: zodResolver(esquema), defaultValues: { rubro: '', telefono: '', slug: '' } })
  const err = f.formState.errors
  const rubro = f.watch('rubro')

  const enviar = f.handleSubmit(async (d) => {
    setError('')
    try {
      await post('/auth/registro', {
        ...d,
        telefono: d.telefono ? aE164(d.telefono) : null,
        zonaHoraria: Intl.DateTimeFormat().resolvedOptions().timeZone || 'America/Argentina/Buenos_Aires',
      })
      qc.clear()
      ir('/configuracion-inicial', { replace: true })
    } catch (e) {
      if (e instanceof ErrorApi && e.codigo === 'LINK_EN_USO') f.setError('slug', { message: e.message }, { shouldFocus: true })
      else if (e instanceof ErrorApi && e.codigo === 'EMAIL_EN_USO') f.setError('email', { message: e.message }, { shouldFocus: true })
      else setError(mensajeDe(e))
    }
  })

  return (
    <Pantalla titulo="Creá la cuenta de tu negocio" ancho="max-w-xl" pie={<>¿Ya tenés cuenta? <Link className="font-bold text-sage underline" to="/ingresar">Ingresá</Link></>}>
      <form onSubmit={enviar} noValidate className="grid gap-5">
        <fieldset className="grid gap-2">
          <legend className="mb-1 text-sm font-medium">Rubro</legend>
          <div className="grid gap-2 sm:grid-cols-2">
            {presets.data?.map((p) => (
              <label key={p.rubro} className={`cursor-pointer rounded-lg border p-3 has-focus-visible:outline-2 has-focus-visible:outline-sage ${rubro === p.rubro ? 'border-sage bg-sage-suave' : 'border-borde hover:border-secundario'}`}>
                <input type="radio" value={p.rubro} className="sr-only" {...f.register('rubro')} />
                <b className="block font-bold">{p.nombre}</b>
                <span className="text-sm text-secundario">{p.servicios.length ? p.servicios.map((s) => s.nombre).join(', ') : p.descripcion}</span>
              </label>
            ))}
          </div>
          {presets.isError && <MensajeError reintentar={() => presets.refetch()}>{mensajeDe(presets.error)}</MensajeError>}
          {err.rubro && <p className="text-sm text-error">{err.rubro.message}</p>}
        </fieldset>
        <div className="grid gap-4 sm:grid-cols-2">
          <Campo etiqueta="Nombre del negocio" error={err.negocio?.message}>
            {(p) => <input {...p} className="entrada" autoComplete="organization" {...f.register('negocio', {
              onChange: (e) => { if (!f.formState.dirtyFields.slug) f.setValue('slug', aSlug(e.target.value)) },
            })} />}
          </Campo>
          <Campo etiqueta="Teléfono" opcional error={err.telefono?.message}>
            {(p) => <input {...p} className="entrada" type="tel" autoComplete="tel" {...f.register('telefono')} />}
          </Campo>
        </div>
        <Campo etiqueta="Link de reservas" ayuda={`${location.host}/reservar/${f.watch('slug') || 'tu-negocio'}`} error={err.slug?.message}>
          {(p) => <input {...p} className="entrada" autoCapitalize="none" spellCheck={false} {...f.register('slug')} />}
        </Campo>
        <div className="grid gap-4 border-t border-borde pt-5 sm:grid-cols-2">
          <Campo etiqueta="Tu nombre" error={err.nombre?.message}>
            {(p) => <input {...p} className="entrada" autoComplete="name" {...f.register('nombre')} />}
          </Campo>
          <Campo etiqueta="Email" error={err.email?.message}>
            {(p) => <input {...p} className="entrada" type="email" autoComplete="email" {...f.register('email')} />}
          </Campo>
          <div className="sm:col-span-2">
            <Campo etiqueta="Contraseña" ayuda="Al menos 10 caracteres" error={err.password?.message}>
              {(p) => <input {...p} className="entrada" type="password" autoComplete="new-password" {...f.register('password')} />}
            </Campo>
          </div>
        </div>
        {error && <MensajeError>{error}</MensajeError>}
        <Boton type="submit" variante="principal" disabled={f.formState.isSubmitting}>Crear cuenta</Boton>
      </form>
    </Pantalla>
  )
}
