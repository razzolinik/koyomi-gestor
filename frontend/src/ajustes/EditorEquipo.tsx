import { useState, type FormEvent } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Copy, UserPlus } from 'lucide-react'
import { api, mensajeDe, post, put } from '../lib/api'
import { useProfesionales, useSesion } from '../lib/consultas'
import type { Rol, Usuario } from '../lib/tipos'
import { avisar, avisarError } from '../ui/avisos'
import { Boton, Campo, Cargando, Dialogo, MensajeError } from '../ui/base'

const ROLES: Record<Rol, string> = { ADMIN: 'Administración', RECEPCION: 'Recepción', PROFESIONAL: 'Profesional' }

export function EditorEquipo() {
  const yo = useSesion().data!
  const qc = useQueryClient()
  const { data, isPending } = useQuery({ queryKey: ['usuarios'], queryFn: () => api<Usuario[]>('/usuarios') })
  const [invitando, setInvitando] = useState(false)
  if (isPending) return <Cargando />

  const cambiar = (u: Usuario, c: Partial<Pick<Usuario, 'rol' | 'activo'>>) =>
    put(`/usuarios/${u.id}`, { rol: u.rol, activo: u.activo, ...c })
      .then(() => qc.invalidateQueries({ queryKey: ['usuarios'] }), (e) => avisarError(mensajeDe(e)))

  return (
    <div className="grid gap-3">
      <ul className="grid divide-y divide-borde">
        {data?.map((u) => (
          <li key={u.id} className={`flex flex-wrap items-center gap-3 py-2 ${u.activo ? '' : 'opacity-60'}`}>
            <div className="min-w-40 grow">
              <b className="font-medium">{u.nombre}</b>
              <p className="text-sm text-secundario">{u.email}{u.pendiente && ' · Invitación pendiente'}{!u.activo && ' · Sin acceso'}</p>
            </div>
            <select className="entrada w-40!" aria-label={`Rol de ${u.nombre}`} value={u.rol} disabled={u.id === yo.id} onChange={(e) => cambiar(u, { rol: e.target.value as Rol })}>
              {Object.entries(ROLES).map(([v, t]) => <option key={v} value={v}>{t}</option>)}
            </select>
            <Boton chico disabled={u.id === yo.id} onClick={() => cambiar(u, { activo: !u.activo })}>{u.activo ? 'Quitar acceso' : 'Dar acceso'}</Boton>
          </li>
        ))}
      </ul>
      <div><Boton icono={<UserPlus size={17} />} onClick={() => setInvitando(true)}>Invitar</Boton></div>
      {invitando && <Invitar alCerrar={() => { setInvitando(false); qc.invalidateQueries({ queryKey: ['usuarios'] }) }} />}
    </div>
  )
}

function Invitar({ alCerrar }: { alCerrar: () => void }) {
  const { data: profesionales = [] } = useProfesionales()
  const [d, setD] = useState({ nombre: '', email: '', rol: 'RECEPCION' as Rol, profesionalId: '' })
  const [link, setLink] = useState('')
  const [error, setError] = useState('')
  const poner = (c: Partial<typeof d>) => setD((x) => ({ ...x, ...c }))

  async function enviar(e: FormEvent) {
    e.preventDefault()
    setError('')
    try {
      const r = await post<{ token: string }>('/usuarios', { ...d, profesionalId: d.rol === 'PROFESIONAL' && d.profesionalId ? Number(d.profesionalId) : null })
      setLink(`${location.origin}/invitacion/${r.token}`)
    } catch (x) {
      setError(mensajeDe(x))
    }
  }

  return (
    <Dialogo titulo="Invitar al equipo" alCerrar={alCerrar}>
      {link ? (
        <div className="grid gap-3">
          <p>Mandale este link a {d.nombre}. Vence en 7 días y se muestra una sola vez.</p>
          <input className="entrada" readOnly aria-label="Link de invitación" value={link} onFocus={(e) => e.target.select()} />
          <div className="flex justify-end gap-2">
            <Boton icono={<Copy size={16} />} onClick={() => navigator.clipboard.writeText(link).then(() => avisar('Link copiado'))}>Copiar link</Boton>
            <Boton variante="principal" onClick={alCerrar}>Listo</Boton>
          </div>
        </div>
      ) : (
        <form onSubmit={enviar} className="grid gap-4">
          <Campo etiqueta="Nombre">{(p) => <input {...p} className="entrada" required autoFocus maxLength={120} value={d.nombre} onChange={(e) => poner({ nombre: e.target.value })} />}</Campo>
          <Campo etiqueta="Email">{(p) => <input {...p} type="email" className="entrada" required maxLength={160} value={d.email} onChange={(e) => poner({ email: e.target.value })} />}</Campo>
          <Campo etiqueta="Rol">{(p) => (
            <select {...p} className="entrada" value={d.rol} onChange={(e) => poner({ rol: e.target.value as Rol })}>
              {Object.entries(ROLES).map(([v, t]) => <option key={v} value={v}>{t}</option>)}
            </select>
          )}</Campo>
          {d.rol === 'PROFESIONAL' && (
            <Campo etiqueta="Qué agenda ve">{(p) => (
              <select {...p} className="entrada" required value={d.profesionalId} onChange={(e) => poner({ profesionalId: e.target.value })}>
                <option value="">Elegir…</option>
                {profesionales.filter((x) => x.activo && !x.tieneUsuario).map((x) => <option key={x.id} value={x.id}>{x.nombre}</option>)}
              </select>
            )}</Campo>
          )}
          {error && <MensajeError>{error}</MensajeError>}
          <div className="flex justify-end gap-2"><Boton onClick={alCerrar}>Volver</Boton><Boton type="submit" variante="principal">Crear invitación</Boton></div>
        </form>
      )}
    </Dialogo>
  )
}
