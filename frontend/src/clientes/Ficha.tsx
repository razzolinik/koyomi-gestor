import { useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Archive, MessageCircle, Pencil, Plus } from 'lucide-react'
import { api, borrar, mensajeDe, post, put } from '../lib/api'
import { useNegocioListo, useProfesionales, useSesion } from '../lib/consultas'
import { aPared, desdeFecha, diaCorto, diaYHora, fechaIso } from '../lib/fechas'
import { linkWhatsapp, telefonoLegible } from '../lib/telefono'
import type { Atendido, CampoDef, Campos, Cliente, Profesional, Turno } from '../lib/tipos'
import { avisarError } from '../ui/avisos'
import { Boton, BotonIcono, Campo, Cargando, Dialogo, MensajeError, Vacio } from '../ui/base'
import { CamposExtra } from '../ui/CamposExtra'
import { EtiquetaEstado, EtiquetaSenia } from '../ui/estados'
import { FormCliente } from './FormCliente'

export default function Ficha() {
  const id = Number(useParams().id)
  const n = useNegocioListo()
  const gestiona = useSesion().data!.rol !== 'PROFESIONAL'
  const { data: profesionales = [] } = useProfesionales()
  const qc = useQueryClient()
  const cliente = useQuery({ queryKey: ['cliente', id], queryFn: () => api<Cliente>(`/clientes/${id}`) })
  const turnos = useQuery({ queryKey: ['turnos-cliente', id], queryFn: () => api<Turno[]>(`/clientes/${id}/turnos`) })
  const [editando, setEditando] = useState(false)
  const [atendido, setAtendido] = useState<Atendido | 'nuevo' | null>(null)

  if (cliente.isPending) return <Cargando />
  if (cliente.isError) return <MensajeError>{mensajeDe(cliente.error)}</MensajeError>
  const c = cliente.data
  const plural = n.vocabulario.atendidoPlural ?? 'A cargo'
  const refrescar = () => { qc.invalidateQueries({ queryKey: ['cliente', id] }); qc.invalidateQueries({ queryKey: ['clientes'] }) }

  return (
    <div className="grid max-w-5xl gap-5">
      <div className="flex flex-wrap items-center gap-3">
        <div className="mr-auto">
          <Link to="/clientes" className="text-sm text-secundario hover:underline">{n.vocabulario.clientePlural ?? 'Clientes'}</Link>
          <h1 className="titulo text-2xl">{c.nombre}</h1>
        </div>
        <a className="inline-flex min-h-10 items-center gap-1.5 rounded-sm border border-borde bg-superficie px-4 hover:bg-sage-suave" target="_blank" rel="noreferrer" href={linkWhatsapp(c.telefono, `Hola ${c.nombre.split(' ')[0]}, te escribimos de ${n.nombre}.`)}><MessageCircle size={17} aria-hidden /> WhatsApp</a>
        {gestiona && <Boton icono={<Pencil size={16} />} onClick={() => setEditando(true)}>Editar</Boton>}
      </div>
      <div className="grid items-start gap-5 lg:grid-cols-[20rem_1fr]">
        <div className="grid gap-5">
          <section className="tarjeta p-4">
            <dl className="grid gap-2">
              <Dato etiqueta="Teléfono">{telefonoLegible(c.telefono)}</Dato>
              {c.email && <Dato etiqueta="Email">{c.email}</Dato>}
              <Dato etiqueta="WhatsApp">{c.aceptaWhatsapp ? 'Acepta recordatorios' : 'No aceptó recibir mensajes'}</Dato>
              <DatosExtra definiciones={n.campos.filter((x) => x.destino === 'CLIENTE')} valores={c.campos} profesionales={profesionales} />
              {c.notas && <Dato etiqueta="Notas"><span className="whitespace-pre-line">{c.notas}</span></Dato>}
            </dl>
          </section>
          {n.usaAtendido && (
            <section className="tarjeta p-4">
              <div className="mb-2 flex items-center justify-between"><h2 className="font-bold">{plural}</h2>{gestiona && <BotonIcono etiqueta={`Agregar ${n.vocabulario.atendido}`} onClick={() => setAtendido('nuevo')}><Plus size={18} /></BotonIcono>}</div>
              {c.atendidos.length === 0 && <p className="text-secundario">Todavía no hay.</p>}
              <ul className="grid gap-4">
                {c.atendidos.map((a) => (
                  <li key={a.id}>
                    <div className="flex items-center gap-1"><b className="mr-auto font-medium">{a.nombre}</b>
                      {gestiona && <>
                        <BotonIcono etiqueta={`Editar ${a.nombre}`} onClick={() => setAtendido(a)}><Pencil size={15} /></BotonIcono>
                        <BotonIcono etiqueta={`Archivar ${a.nombre}`} onClick={() => borrar(`/atendidos/${a.id}`).then(refrescar, (e) => avisarError(mensajeDe(e)))}><Archive size={15} /></BotonIcono>
                      </>}
                    </div>
                    <dl className="grid gap-1"><DatosExtra definiciones={n.campos.filter((x) => x.destino === 'ATENDIDO')} valores={a.campos} profesionales={profesionales} /></dl>
                  </li>
                ))}
              </ul>
            </section>
          )}
        </div>
        <section className="tarjeta overflow-hidden">
          <h2 className="px-4 pt-4 pb-2 font-bold">Turnos</h2>
          {turnos.data?.length === 0 && <Vacio>Todavía no tuvo turnos.</Vacio>}
          <ul className="divide-y divide-borde">
            {turnos.data?.map((t) => (
              <li key={t.id}>
                <Link to={`/hoy?dia=${fechaIso(aPared(t.inicio, n.zonaHoraria))}`} className="flex flex-wrap items-center gap-x-3 gap-y-1 px-4 py-2.5 hover:bg-sage-suave">
                  <span className="w-40">{diaYHora(t.inicio, n.zonaHoraria)}</span>
                  <span className="grow">{t.servicio.nombre}{t.atendido && <span className="text-secundario"> · {t.atendido.nombre}</span>}<span className="text-secundario"> · {t.profesional.nombre}</span></span>
                  <EtiquetaSenia estado={t.senia.estado} /><EtiquetaEstado estado={t.estado} />
                </Link>
              </li>
            ))}
          </ul>
        </section>
      </div>
      {editando && <FormCliente cliente={c} alCerrar={() => setEditando(false)} />}
      {atendido && <FormAtendido clienteId={id} atendido={atendido === 'nuevo' ? null : atendido} alCerrar={() => { setAtendido(null); refrescar() }} />}
    </div>
  )
}

function Dato({ etiqueta, children }: { etiqueta: string; children: React.ReactNode }) {
  return <div><dt className="text-sm text-secundario">{etiqueta}</dt><dd>{children}</dd></div>
}

function DatosExtra({ definiciones, valores, profesionales }: { definiciones: CampoDef[]; valores: Campos; profesionales: Profesional[] }) {
  return (
    <>
      {definiciones.filter((d) => valores[d.clave] != null).map((d) => {
        const v = valores[d.clave]
        const texto = d.tipo === 'PROFESIONAL' ? profesionales.find((p) => p.id === v)?.nombre
          : d.tipo === 'FECHA' ? `${diaCorto(desdeFecha(String(v)))} ${String(v).slice(0, 4)}` : String(v)
        return <Dato key={d.clave} etiqueta={d.etiqueta}>{texto}</Dato>
      })}
    </>
  )
}

function FormAtendido({ clienteId, atendido, alCerrar }: { clienteId: number; atendido: Atendido | null; alCerrar: () => void }) {
  const n = useNegocioListo()
  const { data: profesionales = [] } = useProfesionales()
  const [nombre, setNombre] = useState(atendido?.nombre ?? '')
  const [campos, setCampos] = useState<Campos>(atendido?.campos ?? {})
  const [error, setError] = useState('')
  async function guardar(e: FormEvent) {
    e.preventDefault()
    try {
      await (atendido ? put(`/atendidos/${atendido.id}`, { nombre, campos }) : post(`/clientes/${clienteId}/atendidos`, { nombre, campos }))
      alCerrar()
    } catch (x) {
      setError(mensajeDe(x))
    }
  }
  return (
    <Dialogo titulo={atendido ? `Editar a ${atendido.nombre}` : `Agregar ${(n.vocabulario.atendido ?? '').toLowerCase()}`} alCerrar={alCerrar}>
      <form onSubmit={guardar} className="grid gap-4">
        <Campo etiqueta="Nombre">{(p) => <input {...p} className="entrada" required autoFocus maxLength={120} value={nombre} onChange={(e) => setNombre(e.target.value)} />}</Campo>
        <CamposExtra definiciones={n.campos} destino="ATENDIDO" valores={campos} alCambiar={setCampos} profesionales={profesionales} />
        {error && <MensajeError>{error}</MensajeError>}
        <div className="flex justify-end gap-2"><Boton onClick={alCerrar}>Volver</Boton><Boton type="submit" variante="principal">Guardar</Boton></div>
      </form>
    </Dialogo>
  )
}
