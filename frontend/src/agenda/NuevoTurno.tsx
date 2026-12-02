import { useDeferredValue, useEffect, useMemo, useRef, useState, type FormEvent } from 'react'
import { useQuery } from '@tanstack/react-query'
import { UserPlus, X } from 'lucide-react'
import { api, borrar, mensajeDe, post } from '../lib/api'
import { useBuscarClientes, useNegocioListo, useProfesionales, useRefrescarTurnos, useServicios } from '../lib/consultas'
import { pesos } from '../lib/dinero'
import { ahoraPared, aIso, desdeFecha, duracion, fechaIso, horaDe, masMinutos, mismoDia } from '../lib/fechas'
import { aE164, telefonoLegible } from '../lib/telefono'
import type { Campos, Cliente, Turno } from '../lib/tipos'
import { avisar } from '../ui/avisos'
import { Boton, BotonIcono, Campo, Casilla, Dialogo, MensajeError } from '../ui/base'
import { CamposExtra } from '../ui/CamposExtra'

export interface Hueco { inicio?: Date; profesionalId?: number; clienteId?: number; servicioId?: number; esperaId?: number }

/** Alta en un paso: cliente (o alta rápida con nombre y teléfono), servicio y listo. */
export function NuevoTurno({ hueco, fecha, alCerrar }: { hueco: Hueco; fecha: Date; alCerrar: () => void }) {
  const n = useNegocioListo()
  const zona = n.zonaHoraria
  const refrescar = useRefrescarTurnos()
  const { data: profesionales = [] } = useProfesionales()
  const { data: servicios = [] } = useServicios()

  const propuesta = useMemo(() => {
    if (hueco.inicio) return hueco.inicio
    const ahora = ahoraPared(zona)
    if (!mismoDia(ahora, fecha)) return desdeFecha(fechaIso(fecha), '09:00')
    return masMinutos(ahora, 15 - (ahora.getMinutes() % 15))
  }, [hueco.inicio, fecha, zona])

  const [cliente, setCliente] = useState<Cliente | null>(null)
  const [nuevo, setNuevo] = useState<{ nombre: string; telefono: string; aceptaWhatsapp: boolean } | null>(null)
  const [camposCliente, setCamposCliente] = useState<Campos>({})
  const [atendidoId, setAtendidoId] = useState<number | 'nuevo' | ''>('')
  const [atendido, setAtendido] = useState<{ nombre: string; campos: Campos }>({ nombre: '', campos: {} })
  const [profesionalId, setProfesionalId] = useState<number | ''>(hueco.profesionalId ?? '')
  const [servicioId, setServicioId] = useState<number | ''>(hueco.servicioId ?? '')
  const [dia, setDia] = useState(fechaIso(propuesta))
  const [hora, setHora] = useState(horaDe(propuesta))
  const [notas, setNotas] = useState('')
  const [camposTurno, setCamposTurno] = useState<Campos>({})
  const [pedirSenia, setPedirSenia] = useState(false)
  const [error, setError] = useState('')
  const [guardando, setGuardando] = useState(false)

  const previo = useQuery({ queryKey: ['cliente', hueco.clienteId], queryFn: () => api<Cliente>(`/clientes/${hueco.clienteId}`), enabled: !!hueco.clienteId })
  useEffect(() => { if (previo.data) elegir(previo.data) }, [previo.data])

  function elegir(c: Cliente) {
    setCliente(c)
    setNuevo(null)
    setAtendidoId(c.atendidos.length === 1 ? c.atendidos[0].id : c.atendidos.length ? '' : 'nuevo')
  }

  // Elegido el cliente, el teclado sigue en lo próximo que hay que completar.
  const campoServicio = useRef<HTMLSelectElement>(null)
  useEffect(() => { if (cliente) campoServicio.current?.focus() }, [cliente])

  const prof = profesionales.find((p) => p.id === profesionalId)
  const opciones = servicios.filter((s) => s.activo && (!prof || prof.servicios.includes(s.id)))
  const servicio = opciones.find((s) => s.id === servicioId)
  const pros = profesionales.filter((p) => p.activo)
  const palabra = n.vocabulario.atendido ?? 'A quién se atiende'

  async function guardar(e: FormEvent) {
    e.preventDefault()
    setError('')
    const telefono = nuevo ? aE164(nuevo.telefono) : null
    if (!cliente && !nuevo) return setError('Elegí un cliente o cargá uno nuevo.')
    if (nuevo && !telefono) return setError('Escribí el teléfono con característica, por ejemplo 11 2233-4455.')
    setGuardando(true)
    try {
      await post<Turno>('/turnos', {
        profesionalId, servicioId,
        clienteId: cliente?.id ?? null,
        clienteNuevo: nuevo ? { ...nuevo, telefono, campos: camposCliente } : null,
        atendidoId: n.usaAtendido && typeof atendidoId === 'number' ? atendidoId : null,
        atendidoNuevo: n.usaAtendido && atendidoId === 'nuevo' ? atendido : null,
        inicio: aIso(desdeFecha(dia, hora), zona),
        notas: notas || null, campos: camposTurno, pedirSenia: pedirSenia && !!servicio?.pideSenia,
      })
      if (hueco.esperaId) await borrar(`/lista-espera/${hueco.esperaId}`).catch(() => {})
      refrescar()
      avisar('Turno guardado')
      alCerrar()
    } catch (x) {
      setError(mensajeDe(x))
    } finally {
      setGuardando(false)
    }
  }

  return (
    <Dialogo titulo="Turno nuevo" alCerrar={alCerrar}>
      <form onSubmit={guardar} className="grid gap-4">
        {cliente ? (
          <Elegido texto={cliente.nombre} detalle={telefonoLegible(cliente.telefono)} alQuitar={() => setCliente(null)} />
        ) : nuevo ? (
          <fieldset className="grid gap-3 rounded-sm bg-fondo p-3">
            <div className="flex items-center justify-between"><legend className="font-bold">{n.vocabulario.cliente ?? 'Cliente'} nuevo</legend><BotonIcono etiqueta="Volver a buscar" onClick={() => setNuevo(null)}><X size={17} /></BotonIcono></div>
            <div className="grid gap-3 sm:grid-cols-2">
              <Campo etiqueta="Nombre">{(p) => <input {...p} className="entrada" required maxLength={120} autoFocus={!nuevo.nombre} value={nuevo.nombre} onChange={(e) => setNuevo({ ...nuevo, nombre: e.target.value })} />}</Campo>
              <Campo etiqueta="Teléfono">{(p) => <input {...p} type="tel" className="entrada" required autoFocus={!!nuevo.nombre} value={nuevo.telefono} onChange={(e) => setNuevo({ ...nuevo, telefono: e.target.value })} />}</Campo>
              <CamposExtra definiciones={n.campos} destino="CLIENTE" valores={camposCliente} alCambiar={setCamposCliente} profesionales={pros} soloObligatorios />
            </div>
            <Casilla etiqueta="Aceptó recibir WhatsApp" checked={nuevo.aceptaWhatsapp} onChange={(e) => setNuevo({ ...nuevo, aceptaWhatsapp: e.target.checked })} />
          </fieldset>
        ) : (
          <BuscarCliente alElegir={elegir} alCrear={(q) => {
            setNuevo({ nombre: /\d{4}/.test(q) ? '' : q, telefono: /\d{4}/.test(q) ? q : '', aceptaWhatsapp: false })
            setAtendidoId('nuevo')
          }} />
        )}

        {n.usaAtendido && (cliente || nuevo) && (
          <div className="grid gap-3">
            {cliente && cliente.atendidos.length > 0 && (
              <Campo etiqueta={palabra}>{(p) => (
                <select {...p} className="entrada" required value={atendidoId} onChange={(e) => setAtendidoId(e.target.value === 'nuevo' ? 'nuevo' : e.target.value ? Number(e.target.value) : '')}>
                  <option value="">Elegir…</option>
                  {cliente.atendidos.map((x) => <option key={x.id} value={x.id}>{x.nombre}</option>)}
                  <option value="nuevo">Agregar…</option>
                </select>
              )}</Campo>
            )}
            {atendidoId === 'nuevo' && (
              <div className="grid gap-3 sm:grid-cols-2">
                <Campo etiqueta={`${palabra}: nombre`}>{(p) => <input {...p} className="entrada" required maxLength={120} value={atendido.nombre} onChange={(e) => setAtendido({ ...atendido, nombre: e.target.value })} />}</Campo>
                <CamposExtra definiciones={n.campos} destino="ATENDIDO" valores={atendido.campos} alCambiar={(campos) => setAtendido({ ...atendido, campos })} profesionales={pros} soloObligatorios />
              </div>
            )}
          </div>
        )}

        <div className="grid gap-4 sm:grid-cols-2">
          <Campo etiqueta="Servicio" ayuda={servicio ? `Dura ${duracion(servicio.duracionMin)}` : undefined}>{(p) => (
            <select {...p} ref={campoServicio} className="entrada" required value={servicio ? servicioId : ''} onChange={(e) => setServicioId(Number(e.target.value))}>
              <option value="">Elegir…</option>
              {opciones.map((s) => <option key={s.id} value={s.id}>{s.nombre}</option>)}
            </select>
          )}</Campo>
          <Campo etiqueta="Profesional">{(p) => (
            <select {...p} className="entrada" required value={profesionalId} onChange={(e) => setProfesionalId(e.target.value ? Number(e.target.value) : '')}>
              <option value="">Elegir…</option>
              {pros.filter((x) => !servicioId || x.servicios.includes(Number(servicioId)) || x.id === profesionalId).map((x) => <option key={x.id} value={x.id}>{x.nombre}</option>)}
            </select>
          )}</Campo>
          <Campo etiqueta="Día">{(p) => <input {...p} type="date" className="entrada" required value={dia} onChange={(e) => setDia(e.target.value)} />}</Campo>
          <Campo etiqueta="Hora">{(p) => <input {...p} type="time" className="entrada" required step={300} value={hora} onChange={(e) => setHora(e.target.value)} />}</Campo>
          <CamposExtra definiciones={n.campos} destino="TURNO" valores={camposTurno} alCambiar={setCamposTurno} profesionales={pros} />
        </div>
        <Campo etiqueta="Notas" opcional>{(p) => <textarea {...p} className="entrada" rows={2} maxLength={2000} value={notas} onChange={(e) => setNotas(e.target.value)} />}</Campo>
        {servicio?.pideSenia && <Casilla etiqueta={<span className="text-lila">Pedir seña de {pesos(servicio.montoSenia)}</span>} ayuda="El turno queda pendiente hasta que la cobres." checked={pedirSenia} onChange={(e) => setPedirSenia(e.target.checked)} />}
        {error && <MensajeError>{error}</MensajeError>}
        <div className="flex justify-end gap-2"><Boton onClick={alCerrar}>Volver</Boton><Boton type="submit" variante="principal" disabled={guardando}>Guardar turno</Boton></div>
      </form>
    </Dialogo>
  )
}

function Elegido({ texto, detalle, alQuitar }: { texto: string; detalle: string; alQuitar: () => void }) {
  return (
    <div className="flex items-center gap-3 rounded-sm bg-sage-suave py-1 pr-1 pl-3">
      <span className="grow"><b className="font-medium">{texto}</b> <span className="text-sm text-secundario">{detalle}</span></span>
      <BotonIcono etiqueta="Elegir otro" onClick={alQuitar}><X size={17} /></BotonIcono>
    </div>
  )
}

export function BuscarCliente({ alElegir, alCrear }: { alElegir: (c: Cliente) => void; alCrear?: (q: string) => void }) {
  const n = useNegocioListo()
  const [q, setQ] = useState('')
  const [indice, setIndice] = useState(0)
  const texto = useDeferredValue(q.trim())
  const { data = [] } = useBuscarClientes(texto, texto.length > 1)
  const lista = texto.length > 1 ? data.slice(0, 6) : []
  const total = lista.length + (alCrear && texto.length > 1 ? 1 : 0)
  const confirmar = (i: number) => (i < lista.length ? alElegir(lista[i]) : alCrear?.(q.trim()))
  return (
    <div>
      <Campo etiqueta={n.vocabulario.cliente ?? 'Cliente'}>{(p) => (
        <input {...p} className="entrada" autoFocus placeholder={n.usaAtendido ? `Nombre, teléfono o ${n.vocabulario.atendido?.toLowerCase()}` : 'Nombre o teléfono'} autoComplete="off" value={q}
          role="combobox" aria-expanded={total > 0} aria-controls="clientes-encontrados" aria-activedescendant={total ? `cli${indice}` : undefined}
          onChange={(e) => { setQ(e.target.value); setIndice(0) }}
          onKeyDown={(e) => {
            if (e.key === 'ArrowDown') { e.preventDefault(); setIndice((i) => Math.min(i + 1, total - 1)) }
            if (e.key === 'ArrowUp') { e.preventDefault(); setIndice((i) => Math.max(i - 1, 0)) }
            if (e.key === 'Enter') { e.preventDefault(); if (total) confirmar(indice) }
          }} />
      )}</Campo>
      {total > 0 && (
        <ul id="clientes-encontrados" role="listbox" aria-label="Coincidencias" className="mt-1 grid rounded-sm border border-borde p-1">
          {lista.map((c, i) => (
            <li key={c.id} id={`cli${i}`} role="option" aria-selected={i === indice} onMouseMove={() => setIndice(i)} onClick={() => confirmar(i)} className="flex cursor-pointer justify-between gap-3 rounded-sm px-2.5 py-1.5 aria-selected:bg-sage-suave">
              <span>{c.nombre}{c.atendidos.length > 0 && <span className="text-secundario"> · {c.atendidos.map((a) => a.nombre).join(', ')}</span>}</span>
              <span className="text-sm text-secundario">{telefonoLegible(c.telefono)}</span>
            </li>
          ))}
          {alCrear && (
            <li id={`cli${lista.length}`} role="option" aria-selected={indice === lista.length} onMouseMove={() => setIndice(lista.length)} onClick={() => confirmar(lista.length)} className="flex cursor-pointer items-center gap-2 rounded-sm px-2.5 py-1.5 font-medium aria-selected:bg-sage-suave">
              <UserPlus size={16} aria-hidden /> Cargar “{q.trim()}”
            </li>
          )}
        </ul>
      )}
    </div>
  )
}
