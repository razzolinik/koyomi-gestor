import { useCallback, useEffect, useMemo, useState, type CSSProperties } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useSearchParams } from 'react-router-dom'
import { Calendar, dateFnsLocalizer, type EventProps, type SlotInfo } from 'react-big-calendar'
import dragAndDrop, { type EventInteractionArgs } from 'react-big-calendar/lib/addons/dragAndDrop'
import { format, getDay, parse, startOfWeek } from 'date-fns'
import { es } from 'date-fns/locale'
import { ChevronLeft, ChevronRight, DoorOpen, Globe, Plus, Wallet } from 'lucide-react'
import 'react-big-calendar/lib/css/react-big-calendar.css'
import 'react-big-calendar/lib/addons/dragAndDrop/styles.css'
import './agenda.css'
import { api, mensajeDe } from '../lib/api'
import { useBloqueos, useHorarios, useNegocioListo, useProfesionales, useSesion } from '../lib/consultas'
import { ahoraPared, aIso, aPared, desdeFecha, diaCorto, diaLargo, diaSemana, fechaIso, horaDe, inicioDelDia, masDias, masMinutos, mismoDia } from '../lib/fechas'
import type { Turno } from '../lib/tipos'
import { Boton, BotonIcono, Cargando, MensajeError, Segmentos, Vacio } from '../ui/base'
import { ESTADOS } from '../ui/estados'
import { quienEs, useAcciones, usePorCancelar } from './acciones'
import { DetalleTurno } from './DetalleTurno'
import { NuevoTurno, type Hueco } from './NuevoTurno'
import { SalaEspera } from './SalaEspera'

interface Evento { turno: Turno; start: Date; end: Date; resourceId: number; liberado: boolean }
interface Cierre { start: Date; end: Date; resourceId: number; title: string }
interface Columna { id: number; nombre: string; color: string }

// El addon es CommonJS: según el empaquetador, la función llega directa o dentro de default.
const withDragAndDrop: typeof dragAndDrop = (dragAndDrop as any).default ?? dragAndDrop
const Agenda = withDragAndDrop<Evento, Columna>(Calendar as any)
const localizador = dateFnsLocalizer({
  format, parse, getDay, locales: { 'es-AR': es },
  startOfWeek: (d: Date) => startOfWeek(d, { weekStartsOn: 1 }),
})
const FORMATOS = {
  timeGutterFormat: 'HH:mm',
  eventTimeRangeFormat: ({ start, end }: { start: Date; end: Date }) => `${horaDe(start)} a ${horaDe(end)}`,
  selectRangeFormat: ({ start, end }: { start: Date; end: Date }) => `${horaDe(start)} a ${horaDe(end)}`,
  dayFormat: (d: Date) => diaCorto(d),
}

const enCampo = (e: KeyboardEvent) => {
  const t = e.target as HTMLElement
  return t.isContentEditable || ['INPUT', 'TEXTAREA', 'SELECT'].includes(t.tagName) || !!document.querySelector('dialog[open]')
}

export default function Hoy() {
  const negocio = useNegocioListo()
  const sesion = useSesion().data!
  const zona = negocio.zonaHoraria
  const gestiona = sesion.rol !== 'PROFESIONAL'
  const [params, setParams] = useSearchParams()
  const [ahora, setAhora] = useState(() => ahoraPared(zona))
  const pedida = params.get('dia')
  const fecha = useMemo(() => (pedida && /^\d{4}-\d\d-\d\d$/.test(pedida) ? desdeFecha(pedida) : inicioDelDia(ahoraPared(zona))), [pedida, zona])
  const [vista, setVista] = useState<'day' | 'week'>('day')
  const [columna, setColumna] = useState<number | null>(null)
  const [nuevo, setNuevo] = useState<Hueco | null>(null)
  const [abierto, setAbierto] = useState<number | null>(null)
  const acciones = useAcciones()
  const porCancelar = usePorCancelar()

  useEffect(() => {
    const r = setInterval(() => setAhora(ahoraPared(zona)), 30_000)
    return () => clearInterval(r)
  }, [zona])

  const irA = useCallback((d: Date) => setParams(mismoDia(d, ahoraPared(zona)) ? {} : { dia: fechaIso(d) }, { replace: true }), [setParams, zona])
  const paso = vista === 'day' ? 1 : 7

  useEffect(() => {
    const tecla = (e: KeyboardEvent) => {
      if (e.ctrlKey || e.metaKey || e.altKey || enCampo(e)) return
      const k = e.key.toLowerCase()
      if (k === 'n' && gestiona) { e.preventDefault(); setNuevo({}) }
      else if (k === 'h') irA(ahoraPared(zona))
      else if (k === 'arrowleft') irA(masDias(fecha, -paso))
      else if (k === 'arrowright') irA(masDias(fecha, paso))
    }
    addEventListener('keydown', tecla)
    return () => removeEventListener('keydown', tecla)
  }, [fecha, gestiona, irA, paso, zona])

  const desde = vista === 'day' ? fecha : startOfWeek(fecha, { weekStartsOn: 1 })
  const hasta = masDias(desde, paso)
  const isoDesde = aIso(desde, zona)
  const isoHasta = aIso(hasta, zona)
  const agenda = useQuery({
    queryKey: ['agenda', isoDesde, isoHasta],
    queryFn: () => api<Turno[]>(`/agenda?desde=${isoDesde}&hasta=${isoHasta}`),
    refetchInterval: 60_000,
    placeholderData: (p) => p,
  })
  const { data: profesionales } = useProfesionales()
  const { data: horarios = [] } = useHorarios()
  const { data: bloqueos = [] } = useBloqueos(isoDesde, isoHasta)

  const columnas: Columna[] = useMemo(
    () => (profesionales ?? []).filter((p) => p.activo && (gestiona || p.id === sesion.profesionalId)),
    [profesionales, gestiona, sesion.profesionalId],
  )
  const elegida = columnas.find((c) => c.id === columna) ?? columnas[0]

  const turnos = useMemo(() => (agenda.data ?? []).filter((t) => !porCancelar.has(t.id)), [agenda.data, porCancelar])

  const eventos = useMemo(() => {
    const todos = turnos.map((t): Evento => ({
      turno: t, start: aPared(t.inicio, zona), end: aPared(t.fin, zona), resourceId: t.profesional.id, liberado: t.estado === 'CANCELADO',
    }))
    const firmes = todos.filter((e) => !e.liberado && e.turno.estado !== 'AUSENTE')
    const vistos = new Set<string>()
    return todos.filter((e) => {
      if (vista === 'week' && e.resourceId !== elegida?.id) return false
      if (!e.liberado) return true
      // Un cancelado se muestra como hueco liberado, mientras sirva y nadie lo haya ocupado.
      const clave = `${e.resourceId}|${+e.start}`
      if (e.end <= ahora || vistos.has(clave)) return false
      vistos.add(clave)
      return !firmes.some((f) => f.resourceId === e.resourceId && f.start < e.end && e.start < f.end)
    })
  }, [turnos, zona, vista, elegida?.id, ahora])

  const cierres = useMemo(() => bloqueos.flatMap((b): Cierre[] => {
    const start = aPared(b.inicio, zona)
    const end = aPared(b.fin, zona)
    return columnas.filter((c) => !b.profesionalId || b.profesionalId === c.id)
      .map((c) => ({ start, end, resourceId: c.id, title: b.motivo || 'Cerrado' }))
  }), [bloqueos, columnas, zona])

  // Rango horario visible: el del local, más lo que haga falta para que entre todo.
  const [min, max] = useMemo(() => {
    const h = (t: string) => Number(t.slice(0, 2)) + Number(t.slice(3, 5)) / 60
    let a = horarios.length ? Math.min(...horarios.map((x) => h(x.desde))) : 9
    let b = horarios.length ? Math.max(...horarios.map((x) => h(x.hasta))) : 19
    for (const e of eventos) {
      if (e.liberado) continue
      a = Math.min(a, e.start.getHours())
      b = Math.max(b, mismoDia(e.start, e.end) ? e.end.getHours() + e.end.getMinutes() / 60 : 24)
    }
    a = Math.max(0, Math.floor(a))
    b = Math.min(24, Math.ceil(b))
    const base = inicioDelDia(fecha)
    return [masMinutos(base, a * 60), b >= 24 ? masMinutos(base, 24 * 60 - 1) : masMinutos(base, b * 60)]
  }, [horarios, eventos, fecha])

  const franjas = useMemo(() => {
    const m = new Map<string, { desde: string; hasta: string }[]>()
    for (const c of columnas) {
      const propias = horarios.filter((h) => h.profesionalId === c.id)
      for (const h of propias.length ? propias : horarios.filter((x) => x.profesionalId === null)) {
        const k = `${c.id}|${h.diaSemana}`
        m.set(k, [...(m.get(k) ?? []), h])
      }
    }
    return m
  }, [columnas, horarios])

  const pintarHueco = useCallback((d: Date, recurso?: number | string) => {
    const id = recurso ?? elegida?.id
    const hm = horaDe(d)
    const abierto = franjas.get(`${id}|${diaSemana(d)}`)?.some((f) => hm >= f.desde.slice(0, 5) && hm < f.hasta.slice(0, 5))
    const proximo = d >= masMinutos(ahora, -15) && d < masMinutos(ahora, 30)
    return { className: `${abierto ? '' : 'hueco-fuera'} ${proximo ? 'hueco-proximo' : ''}` }
  }, [franjas, ahora, elegida?.id])

  function mover({ event, start, resourceId }: EventInteractionArgs<Evento>) {
    const inicio = new Date(start)
    const pid = Number(resourceId ?? event.resourceId)
    if (+inicio === +event.start && pid === event.resourceId) return
    const prof = columnas.find((c) => c.id === pid)
    void acciones.reprogramar(event.turno, aIso(inicio, zona), pid, `${diaCorto(inicio)} ${horaDe(inicio)}, ${prof?.nombre ?? ''}`)
  }

  function elegirHueco(s: SlotInfo) {
    if (!gestiona) return
    setNuevo({ inicio: new Date(s.start), profesionalId: Number(s.resourceId ?? elegida?.id) })
  }

  const seleccionado = abierto == null ? null : agenda.data?.find((t) => t.id === abierto) ?? null
  const componentes = useMemo(() => ({
    event: (p: EventProps<Evento>) => <Tarjeta evento={p.event} />,
    resourceHeader: ({ resource }: any) => <Encabezado c={resource} />,
  }), [])

  if (!profesionales) return <Cargando />

  return (
    <div className="grid gap-3">
      <div className="flex flex-wrap items-center gap-x-3 gap-y-2">
        <h1 className="titulo mr-auto text-2xl first-letter:uppercase">
          {vista === 'day' ? diaLargo(fecha) : `Semana del ${diaCorto(desde)}`}
        </h1>
        <div className="flex items-center">
          <BotonIcono etiqueta="Anterior (flecha izquierda)" onClick={() => irA(masDias(fecha, -paso))}><ChevronLeft size={20} /></BotonIcono>
          <Boton chico onClick={() => irA(ahoraPared(zona))} title="Ir a hoy (H)">Hoy</Boton>
          <BotonIcono etiqueta="Siguiente (flecha derecha)" onClick={() => irA(masDias(fecha, paso))}><ChevronRight size={20} /></BotonIcono>
          <input type="date" aria-label="Ir a una fecha" className="entrada w-auto! min-h-8! py-1! text-sm" value={fechaIso(fecha)} onChange={(e) => e.target.value && irA(desdeFecha(e.target.value))} />
        </div>
        <Segmentos etiqueta="Vista" valor={vista} alCambiar={setVista} opciones={[{ valor: 'day', texto: 'Día' }, { valor: 'week', texto: 'Semana' }]} />
        {vista === 'week' && columnas.length > 1 && (
          <select className="entrada w-auto! min-h-9! py-1!" aria-label="Profesional" value={elegida?.id} onChange={(e) => setColumna(Number(e.target.value))}>
            {columnas.map((c) => <option key={c.id} value={c.id}>{c.nombre}</option>)}
          </select>
        )}
        {gestiona && <Boton variante="principal" icono={<Plus size={18} />} title="Turno nuevo (N)" onClick={() => setNuevo({})}>Turno nuevo</Boton>}
      </div>

      <SalaEspera turnos={turnos} alAbrir={setAbierto} />

      {agenda.isError && <MensajeError reintentar={() => agenda.refetch()}>{mensajeDe(agenda.error)}</MensajeError>}
      {columnas.length === 0 ? (
        <div className="tarjeta"><Vacio>{gestiona ? 'Todavía no hay profesionales. Cargalos en Ajustes para tener agenda.' : 'Tu usuario no está asociado a ninguna agenda. Pedile a quien administra que te asocie.'}</Vacio></div>
      ) : (
        <div className="tarjeta agenda overflow-x-auto" style={{ '--columnas': vista === 'day' ? columnas.length : 7 } as CSSProperties}>
          <Agenda
            localizer={localizador}
            culture="es-AR"
            formats={FORMATOS as any}
            date={fecha}
            onNavigate={irA}
            view={vista}
            onView={(v) => setVista(v as 'day')}
            views={['day', 'week']}
            toolbar={false}
            events={eventos}
            backgroundEvents={(vista === 'day' ? cierres : cierres.filter((c) => c.resourceId === elegida?.id)) as any}
            startAccessor="start"
            endAccessor="end"
            titleAccessor={(e: any) => (e.turno ? quienEs(e.turno) : e.title)}
            tooltipAccessor={(e: any) => (e.turno ? `${horaDe(e.start)} ${quienEs(e.turno)}, ${e.turno.servicio.nombre}, ${ESTADOS[e.turno.estado as Turno['estado']].texto}` : e.title)}
            resources={vista === 'day' ? columnas : undefined}
            resourceIdAccessor={(c: Columna) => c.id}
            resourceTitleAccessor={(c: Columna) => c.nombre}
            resourceAccessor={(e: Evento) => e.resourceId}
            min={min}
            max={max}
            step={15}
            timeslots={2}
            scrollToTime={new Date(Math.max(+min, +masMinutos(ahora, -60)))}
            getNow={() => ahoraPared(zona)}
            selectable={gestiona}
            onSelectSlot={elegirHueco}
            onSelectEvent={(e) => setAbierto((e as Evento).turno.id)}
            onEventDrop={mover}
            draggableAccessor={(e) => gestiona && ['PENDIENTE', 'CONFIRMADO'].includes((e as Evento).turno.estado)}
            resizable={false}
            dayLayoutAlgorithm="no-overlap"
            slotPropGetter={pintarHueco as any}
            eventPropGetter={(e: any) => ({ className: e.turno ? `turno turno-${e.liberado ? 'LIBERADO' : e.turno.estado}` : 'cierre' })}
            components={componentes as any}
            allDayMaxRows={0}
            messages={{ noEventsInRange: 'No hay turnos', showMore: (n) => `+${n}` }}
          />
        </div>
      )}
      {gestiona && <p className="hidden text-sm text-secundario md:block">Atajos: <kbd>N</kbd> turno nuevo, <kbd>H</kbd> hoy, <kbd>←</kbd> <kbd>→</kbd> cambiar de día, <kbd>Ctrl</kbd> <kbd>K</kbd> buscar. Arrastrá un turno para reprogramarlo.</p>}

      {nuevo && <NuevoTurno hueco={nuevo} fecha={fecha} alCerrar={() => setNuevo(null)} />}
      {seleccionado && (
        <DetalleTurno
          turno={seleccionado}
          alCerrar={() => setAbierto(null)}
          alUsarHueco={(h) => { setAbierto(null); setNuevo(h) }}
        />
      )}
    </div>
  )
}

function Encabezado({ c }: { c: Columna }) {
  return <span className="inline-flex items-center gap-2"><span aria-hidden className="size-2.5 rounded-full" style={{ background: c.color }} />{c.nombre}</span>
}

function Tarjeta({ evento: { turno: t, liberado, start } }: { evento: Evento }) {
  if (!t) return null
  if (liberado) return <span className="block truncate text-sm">Hueco liberado</span>
  const { icono: Icono } = ESTADOS[t.estado]
  return (
    <div className="leading-tight">
      <p className="flex items-center gap-1 truncate">
        <Icono size={13} aria-label={ESTADOS[t.estado].texto} className="shrink-0" />
        <span className="shrink-0 text-xs">{horaDe(start)}</span>
        <b className="truncate font-bold">{t.atendido?.nombre ?? t.cliente.nombre}</b>
        <span className="ml-auto flex shrink-0 gap-1">
          {t.llegadaEn && t.estado === 'CONFIRMADO' && <DoorOpen size={13} aria-label="Llegó" />}
          {t.origen === 'PUBLICO' && <Globe size={13} aria-label="Reserva online" />}
          {(t.senia.estado === 'PENDIENTE' || t.senia.estado === 'PAGADA') && (
            <span className="inline-flex items-center rounded-sm bg-lila-suave px-0.5 text-lila"><Wallet size={13} aria-label={t.senia.estado === 'PAGADA' ? 'Seña pagada' : 'Seña pendiente'} />{t.senia.estado === 'PENDIENTE' && '!'}</span>
          )}
        </span>
      </p>
      <p className="truncate text-xs opacity-90">{t.servicio.nombre}{t.atendido && ` · ${t.cliente.nombre}`}</p>
    </div>
  )
}
