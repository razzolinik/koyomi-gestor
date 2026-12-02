import { useEffect, useMemo, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import { api, ErrorApi, mensajeDe, post } from '../lib/api'
import { pesos } from '../lib/dinero'
import { ahoraPared, aPared, diaLargo, duracion, fechaIso, horaDe, inicioDelDia, masDias } from '../lib/fechas'
import { aE164 } from '../lib/telefono'
import { setAcento } from '../lib/tema'
import type { Acento, CampoDef, Campos } from '../lib/tipos'
import { Boton, BotonIcono, Campo, Casilla, Cargando, MensajeError, Vacio } from '../ui/base'
import { CamposExtra } from '../ui/CamposExtra'
import { Captcha, HAY_CAPTCHA } from './Captcha'
import { Marco } from './Marco'

interface ServicioPublico { id: number; nombre: string; duracionMin: number; precio: number | null; senia: number | null; profesionales: number[] }
interface NegocioPublico {
  nombre: string; telefono: string | null; zonaHoraria: string; acento: Acento; usaAtendido: boolean
  vocabulario: Record<string, string>; campos: CampoDef[]; anticipacionMaxDias: number; seniaVenceMin: number; seniaHorasDevolucion: number
  servicios: ServicioPublico[]; profesionales: { id: number; nombre: string }[]
}
interface Hueco { profesionalId: number; inicio: string }

const esquema = z.object({
  nombre: z.string().trim().min(1, 'Escribí tu nombre').max(120),
  telefono: z.string().refine((t) => !!aE164(t), 'Escribilo con característica, por ejemplo 11 2233-4455'),
  email: z.union([z.literal(''), z.email('Revisá el email')]),
  atendido: z.string().max(120),
  aceptaWhatsapp: z.boolean(),
})
type Datos = z.infer<typeof esquema>

export default function Reservar() {
  const { slug = '' } = useParams()
  const ir = useNavigate()
  const qc = useQueryClient()
  const negocio = useQuery({ queryKey: ['publico', slug], queryFn: () => api<NegocioPublico>(`/publico/negocios/${slug}`), staleTime: 60_000 })
  const n = negocio.data
  const zona = n?.zonaHoraria ?? 'America/Argentina/Buenos_Aires'
  const [servicio, setServicio] = useState<ServicioPublico | null>(null)
  const [profesional, setProfesional] = useState<number | ''>('')
  const [semana, setSemana] = useState(0)
  const [dia, setDia] = useState<string | null>(null)
  const [hueco, setHueco] = useState<Hueco | null>(null)
  const [campos, setCampos] = useState<Record<'CLIENTE' | 'ATENDIDO' | 'TURNO', Campos>>({ CLIENTE: {}, ATENDIDO: {}, TURNO: {} })
  const [captcha, setCaptcha] = useState('')
  const [error, setError] = useState('')
  const f = useForm<Datos>({ resolver: zodResolver(esquema), defaultValues: { nombre: '', telefono: '', email: '', atendido: '', aceptaWhatsapp: false } })
  const err = f.formState.errors

  useEffect(() => {
    if (!n) return
    document.title = `Reservar en ${n.nombre}`
    setAcento(n.acento)
  }, [n])

  const hoy = inicioDelDia(ahoraPared(zona))
  const desde = masDias(hoy, semana * 7)
  const hasta = masDias(desde, 6)
  const libres = useQuery({
    queryKey: ['disponibilidad', slug, servicio?.id, profesional, fechaIso(desde)],
    queryFn: () => api<Hueco[]>(`/publico/negocios/${slug}/disponibilidad?servicioId=${servicio!.id}${profesional ? `&profesionalId=${profesional}` : ''}&desde=${fechaIso(desde)}&hasta=${fechaIso(hasta)}`),
    enabled: !!servicio,
  })

  /** Por día; si hay varios profesionales a la misma hora se ofrece una sola vez. */
  const porDia = useMemo(() => {
    const m = new Map<string, Hueco[]>()
    for (const h of libres.data ?? []) {
      const k = fechaIso(aPared(h.inicio, zona))
      const lista = m.get(k) ?? []
      if (!lista.some((x) => x.inicio === h.inicio)) lista.push(h)
      m.set(k, lista)
    }
    return m
  }, [libres.data, zona])
  const diaElegido = dia && porDia.has(dia) ? dia : [...porDia.keys()].sort()[0] ?? null

  if (negocio.isPending) return <Marco><Cargando /></Marco>
  if (negocio.isError || !n) return <Marco><h1 className="titulo text-2xl">No encontramos esta página</h1><MensajeError>{mensajeDe(negocio.error)}</MensajeError></Marco>

  const limpiar = () => { setDia(null); setHueco(null); setError('') }
  const enviar = f.handleSubmit(async (d) => {
    if (!servicio || !hueco) return
    if (n.usaAtendido && !d.atendido.trim()) return f.setError('atendido', { message: 'Completá este dato' }, { shouldFocus: true })
    if (HAY_CAPTCHA && !captcha) return setError('Esperá un segundo a que termine la verificación.')
    setError('')
    try {
      const r = await post<{ token: string }>(`/publico/negocios/${slug}/reservas`, {
        servicioId: servicio.id, profesionalId: profesional || null, inicio: hueco.inicio,
        nombre: d.nombre, telefono: aE164(d.telefono), email: d.email || null, aceptaWhatsapp: d.aceptaWhatsapp,
        atendido: n.usaAtendido ? d.atendido : null,
        camposCliente: campos.CLIENTE, camposAtendido: campos.ATENDIDO, camposTurno: campos.TURNO, captcha: captcha || null,
      })
      if (servicio.senia) {
        // Si el link de pago falla, la página de la reserva deja intentarlo de nuevo.
        const pago = await post<{ link: string }>(`/publico/reservas/${r.token}/pago`).catch(() => null)
        if (pago) return location.assign(pago.link)
      }
      ir(`/reserva/${r.token}`, { replace: true })
    } catch (e) {
      setError(mensajeDe(e))
      if (e instanceof ErrorApi && e.codigo === 'HORARIO_OCUPADO') {
        setHueco(null)
        qc.invalidateQueries({ queryKey: ['disponibilidad'] })
      }
    }
  })

  return (
    <Marco>
      <header><h1 className="titulo text-3xl">{n.nombre}</h1><p className="text-secundario">Reservá tu turno</p></header>

      <section className="tarjeta p-5">
        <h2 className="mb-3 text-lg font-bold">Servicio</h2>
        {n.servicios.length === 0 && <Vacio>Por ahora no hay servicios para reservar online.</Vacio>}
        <div className="grid gap-2">
          {n.servicios.map((s) => (
            <label key={s.id} className={`flex cursor-pointer items-center gap-3 rounded-lg border p-3 has-focus-visible:outline-2 ${servicio?.id === s.id ? 'border-sage bg-sage-suave' : 'border-borde hover:border-secundario'}`}>
              <input type="radio" name="servicio" className="size-4 accent-(--sage)" checked={servicio?.id === s.id} onChange={() => { setServicio(s); setProfesional(''); limpiar() }} />
              <span className="grow"><b className="font-medium">{s.nombre}</b><span className="block text-sm text-secundario">{duracion(s.duracionMin)}{s.senia && <span className="text-lila"> · Seña {pesos(s.senia)}</span>}</span></span>
              {s.precio != null && <span>{pesos(s.precio)}</span>}
            </label>
          ))}
        </div>
      </section>

      {servicio && (
        <section className="tarjeta grid gap-4 p-5">
          <h2 className="text-lg font-bold">Día y horario</h2>
          {servicio.profesionales.length > 1 && (
            <Campo etiqueta="Con quién">{(p) => (
              <select {...p} className="entrada" value={profesional} onChange={(e) => { setProfesional(e.target.value ? Number(e.target.value) : ''); limpiar() }}>
                <option value="">Cualquiera</option>
                {n.profesionales.filter((x) => servicio.profesionales.includes(x.id)).map((x) => <option key={x.id} value={x.id}>{x.nombre}</option>)}
              </select>
            )}</Campo>
          )}
          <div className="flex items-center gap-1">
            <BotonIcono etiqueta="Semana anterior" disabled={semana === 0} onClick={() => { setSemana(semana - 1); limpiar() }}><ChevronLeft size={20} /></BotonIcono>
            <div className="grid grow grid-cols-7 gap-1">
              {Array.from({ length: 7 }, (_, i) => {
                const d = masDias(desde, i)
                const k = fechaIso(d)
                const hay = porDia.has(k)
                return (
                  <button key={k} type="button" disabled={!hay} aria-pressed={diaElegido === k} aria-label={diaLargo(d)} onClick={() => { setDia(k); setHueco(null) }}
                    className="grid justify-items-center rounded-sm py-1.5 hover:bg-sage-suave disabled:text-secundario disabled:opacity-50 disabled:hover:bg-transparent aria-pressed:bg-sage aria-pressed:text-sobre-sage">
                    <span className="text-xs">{['dom', 'lun', 'mar', 'mié', 'jue', 'vie', 'sáb'][d.getDay()]}</span><b className="font-bold">{d.getDate()}</b>
                  </button>
                )
              })}
            </div>
            <BotonIcono etiqueta="Semana siguiente" disabled={(semana + 1) * 7 > n.anticipacionMaxDias} onClick={() => { setSemana(semana + 1); limpiar() }}><ChevronRight size={20} /></BotonIcono>
          </div>
          {libres.isFetching && !libres.data && <Cargando texto="Buscando horarios…" />}
          {libres.isError && <MensajeError reintentar={() => libres.refetch()}>{mensajeDe(libres.error)}</MensajeError>}
          {libres.data && porDia.size === 0 && <Vacio accion={(semana + 1) * 7 <= n.anticipacionMaxDias && <Boton onClick={() => setSemana(semana + 1)}>Ver la semana siguiente</Boton>}>No quedan horarios esta semana.</Vacio>}
          {diaElegido && (
            <div className="grid grid-cols-[repeat(auto-fill,minmax(4.8rem,1fr))] gap-2">
              {porDia.get(diaElegido)!.map((h) => (
                <button key={h.inicio} type="button" aria-pressed={hueco?.inicio === h.inicio} onClick={() => { setHueco(h); setError('') }}
                  className="min-h-11 rounded-sm border border-borde hover:border-sage aria-pressed:border-sage aria-pressed:bg-sage aria-pressed:font-bold aria-pressed:text-sobre-sage">{horaDe(aPared(h.inicio, zona))}</button>
              ))}
            </div>
          )}
          {error && !hueco && <MensajeError>{error}</MensajeError>}
        </section>
      )}

      {servicio && hueco && (
        <section className="tarjeta p-5">
          <h2 className="mb-1 text-lg font-bold">Tus datos</h2>
          <p className="mb-4 text-secundario">{servicio.nombre}, {diaLargo(aPared(hueco.inicio, zona))} a las {horaDe(aPared(hueco.inicio, zona))}</p>
          <form onSubmit={enviar} noValidate className="grid gap-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <Campo etiqueta="Nombre y apellido" error={err.nombre?.message}>{(p) => <input {...p} className="entrada" autoComplete="name" {...f.register('nombre')} />}</Campo>
              <Campo etiqueta="Teléfono" error={err.telefono?.message}>{(p) => <input {...p} type="tel" className="entrada" autoComplete="tel" {...f.register('telefono')} />}</Campo>
              <Campo etiqueta="Email" opcional error={err.email?.message}>{(p) => <input {...p} type="email" className="entrada" autoComplete="email" {...f.register('email')} />}</Campo>
              <CamposExtra definiciones={n.campos} destino="CLIENTE" valores={campos.CLIENTE} alCambiar={(v) => setCampos({ ...campos, CLIENTE: v })} profesionales={n.profesionales} />
              {n.usaAtendido && (
                <>
                  <Campo etiqueta={`${n.vocabulario.atendido ?? 'Para quién'}: nombre`} error={err.atendido?.message}>{(p) => <input {...p} className="entrada" {...f.register('atendido')} />}</Campo>
                  <CamposExtra definiciones={n.campos} destino="ATENDIDO" valores={campos.ATENDIDO} alCambiar={(v) => setCampos({ ...campos, ATENDIDO: v })} profesionales={n.profesionales} />
                </>
              )}
              <CamposExtra definiciones={n.campos} destino="TURNO" valores={campos.TURNO} alCambiar={(v) => setCampos({ ...campos, TURNO: v })} profesionales={n.profesionales} />
            </div>
            <Casilla etiqueta="Acepto recibir recordatorios de este turno por WhatsApp" {...f.register('aceptaWhatsapp')} />
            {servicio.senia && (
              <p className="rounded-sm bg-lila-suave p-3 text-lila">
                Se reserva con una seña de {pesos(servicio.senia)}. Tenés {n.seniaVenceMin} minutos para pagarla. Si cancelás con más de {n.seniaHorasDevolucion} horas de anticipación, se devuelve.
              </p>
            )}
            <Captcha alResolver={setCaptcha} />
            {error && <MensajeError>{error}</MensajeError>}
            <Boton type="submit" variante="principal" disabled={f.formState.isSubmitting}>{servicio.senia ? 'Reservar y pagar la seña' : 'Reservar turno'}</Boton>
          </form>
        </section>
      )}
    </Marco>
  )
}
