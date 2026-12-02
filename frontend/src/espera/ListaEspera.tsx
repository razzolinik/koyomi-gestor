import { useState, type FormEvent } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { MessageCircle, Plus, Trash2 } from 'lucide-react'
import { BuscarCliente } from '../agenda/NuevoTurno'
import { api, borrar, mensajeDe, post } from '../lib/api'
import { useNegocioListo, useProfesionales, useServicios } from '../lib/consultas'
import { DIAS } from '../lib/fechas'
import { linkWhatsapp } from '../lib/telefono'
import type { Cliente, Espera } from '../lib/tipos'
import { avisarError } from '../ui/avisos'
import { Boton, BotonIcono, Campo, Cargando, Dialogo, MensajeError, Vacio } from '../ui/base'

export const cuandoPuede = (e: Espera) => {
  const dias = e.dias.length ? e.dias.map((d) => DIAS[d - 1].slice(0, 3)).join(', ') : 'Cualquier día'
  const franja = e.desde && e.hasta ? ` de ${e.desde.slice(0, 5)} a ${e.hasta.slice(0, 5)}` : e.desde ? ` desde las ${e.desde.slice(0, 5)}` : e.hasta ? ` hasta las ${e.hasta.slice(0, 5)}` : ''
  return dias + franja
}

export default function ListaEspera() {
  const n = useNegocioListo()
  const qc = useQueryClient()
  const { data: profesionales = [] } = useProfesionales()
  const lista = useQuery({ queryKey: ['widget', 'lista-espera'], queryFn: () => api<Espera[]>('/lista-espera') })
  const [anotando, setAnotando] = useState(false)
  const refrescar = () => { qc.invalidateQueries({ queryKey: ['widget'] }); qc.invalidateQueries({ queryKey: ['sugerencias'] }) }
  return (
    <div className="grid max-w-4xl gap-4">
      <div className="flex items-center gap-3">
        <h1 className="titulo mr-auto text-2xl">Lista de espera</h1>
        <Boton variante="principal" icono={<Plus size={18} />} onClick={() => setAnotando(true)}>Anotar</Boton>
      </div>
      {lista.isPending && <Cargando />}
      {lista.isError && <MensajeError reintentar={() => lista.refetch()}>{mensajeDe(lista.error)}</MensajeError>}
      {lista.data?.length === 0 && <div className="tarjeta"><Vacio>No hay nadie esperando. Cuando se cancele un turno, acá vas a ver a quién ofrecérselo.</Vacio></div>}
      {!!lista.data?.length && (
        <ul className="tarjeta divide-y divide-borde">
          {lista.data.map((e) => (
            <li key={e.id} className="flex items-center gap-2 py-2.5 pr-2 pl-4">
              <div className="min-w-0 grow">
                <b className="font-medium">{e.cliente}</b> <span className="text-secundario">para {e.servicio}</span>
                <p className="text-sm text-secundario">{cuandoPuede(e)}{e.profesionalId && `, con ${profesionales.find((p) => p.id === e.profesionalId)?.nombre}`}{e.notas && ` · ${e.notas}`}</p>
              </div>
              <a className="grid size-9 place-items-center rounded-sm text-secundario hover:bg-sage-suave" target="_blank" rel="noreferrer" aria-label={`WhatsApp a ${e.cliente}`} title="WhatsApp" href={linkWhatsapp(e.telefono, `Hola ${e.cliente.split(' ')[0]}, te escribimos de ${n.nombre}.`)}><MessageCircle size={17} /></a>
              <BotonIcono etiqueta={`Quitar a ${e.cliente}`} onClick={() => borrar(`/lista-espera/${e.id}`).then(refrescar, (x) => avisarError(mensajeDe(x)))}><Trash2 size={16} /></BotonIcono>
            </li>
          ))}
        </ul>
      )}
      {anotando && <Anotar alCerrar={() => { setAnotando(false); refrescar() }} />}
    </div>
  )
}

function Anotar({ alCerrar }: { alCerrar: () => void }) {
  const { data: servicios = [] } = useServicios()
  const { data: profesionales = [] } = useProfesionales()
  const [cliente, setCliente] = useState<Cliente | null>(null)
  const [d, setD] = useState({ servicioId: '', profesionalId: '', dias: [] as number[], desde: '', hasta: '', validaHasta: '', notas: '' })
  const [error, setError] = useState('')
  const poner = (c: Partial<typeof d>) => setD((x) => ({ ...x, ...c }))

  async function guardar(e: FormEvent) {
    e.preventDefault()
    if (!cliente) return setError('Elegí a quién anotar.')
    try {
      await post('/lista-espera', {
        clienteId: cliente.id, servicioId: Number(d.servicioId), profesionalId: d.profesionalId ? Number(d.profesionalId) : null,
        dias: d.dias, desde: d.desde || null, hasta: d.hasta || null, validaHasta: d.validaHasta || null, notas: d.notas || null,
      })
      alCerrar()
    } catch (x) {
      setError(mensajeDe(x))
    }
  }

  return (
    <Dialogo titulo="Anotar en lista de espera" alCerrar={alCerrar}>
      <form onSubmit={guardar} className="grid gap-4">
        {cliente ? <p className="flex items-center justify-between rounded-sm bg-sage-suave px-3 py-2"><b className="font-medium">{cliente.nombre}</b><button type="button" className="underline" onClick={() => setCliente(null)}>Cambiar</button></p> : <BuscarCliente alElegir={setCliente} />}
        <div className="grid gap-4 sm:grid-cols-2">
          <Campo etiqueta="Servicio">{(p) => (
            <select {...p} className="entrada" required value={d.servicioId} onChange={(e) => poner({ servicioId: e.target.value })}><option value="">Elegir…</option>{servicios.filter((s) => s.activo).map((s) => <option key={s.id} value={s.id}>{s.nombre}</option>)}</select>
          )}</Campo>
          <Campo etiqueta="Profesional">{(p) => (
            <select {...p} className="entrada" value={d.profesionalId} onChange={(e) => poner({ profesionalId: e.target.value })}><option value="">Cualquiera</option>{profesionales.filter((x) => x.activo).map((x) => <option key={x.id} value={x.id}>{x.nombre}</option>)}</select>
          )}</Campo>
        </div>
        <fieldset>
          <legend className="mb-1.5 text-sm font-medium">Días que le sirven <span className="font-normal text-secundario">(ninguno marcado: cualquiera)</span></legend>
          <div className="flex flex-wrap gap-1.5">
            {DIAS.map((dia, i) => (
              <label key={dia} className="cursor-pointer rounded-sm border border-borde px-2.5 py-1.5 has-checked:border-sage has-checked:bg-sage-suave has-focus-visible:outline-2">
                <input type="checkbox" className="sr-only" checked={d.dias.includes(i + 1)} onChange={(e) => poner({ dias: e.target.checked ? [...d.dias, i + 1].sort() : d.dias.filter((x) => x !== i + 1) })} />
                <span className="capitalize">{dia.slice(0, 3)}</span>
              </label>
            ))}
          </div>
        </fieldset>
        <div className="grid gap-4 sm:grid-cols-3">
          <Campo etiqueta="Desde" opcional>{(p) => <input {...p} type="time" className="entrada" value={d.desde} onChange={(e) => poner({ desde: e.target.value })} />}</Campo>
          <Campo etiqueta="Hasta" opcional>{(p) => <input {...p} type="time" className="entrada" value={d.hasta} onChange={(e) => poner({ hasta: e.target.value })} />}</Campo>
          <Campo etiqueta="Espera hasta el" opcional>{(p) => <input {...p} type="date" className="entrada" value={d.validaHasta} onChange={(e) => poner({ validaHasta: e.target.value })} />}</Campo>
        </div>
        <Campo etiqueta="Notas" opcional>{(p) => <input {...p} className="entrada" maxLength={500} value={d.notas} onChange={(e) => poner({ notas: e.target.value })} />}</Campo>
        {error && <MensajeError>{error}</MensajeError>}
        <div className="flex justify-end gap-2"><Boton onClick={alCerrar}>Volver</Boton><Boton type="submit" variante="principal">Anotar</Boton></div>
      </form>
    </Dialogo>
  )
}
