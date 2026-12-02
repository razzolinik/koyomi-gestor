import { useDeferredValue, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { MessageCircle, Plus } from 'lucide-react'
import { mensajeDe } from '../lib/api'
import { useBuscarClientes, useNegocioListo, useSesion } from '../lib/consultas'
import { linkWhatsapp, telefonoLegible } from '../lib/telefono'
import { Boton, Cargando, MensajeError, Vacio } from '../ui/base'
import { FormCliente } from './FormCliente'

export default function Clientes() {
  const n = useNegocioListo()
  const gestiona = useSesion().data!.rol !== 'PROFESIONAL'
  const [q, setQ] = useState('')
  const [creando, setCreando] = useState(false)
  const texto = useDeferredValue(q.trim())
  const lista = useBuscarClientes(texto)
  const ir = useNavigate()
  return (
    <div className="grid max-w-4xl gap-4">
      <div className="flex flex-wrap items-center gap-3">
        <h1 className="titulo mr-auto text-2xl">{n.vocabulario.clientePlural ?? 'Clientes'}</h1>
        {gestiona && <Boton variante="principal" icono={<Plus size={18} />} onClick={() => setCreando(true)}>Agregar</Boton>}
      </div>
      <input className="entrada" type="search" aria-label="Buscar" placeholder="Nombre, teléfono o mascota" value={q} onChange={(e) => setQ(e.target.value)} />
      {lista.isPending && <Cargando />}
      {lista.isError && <MensajeError reintentar={() => lista.refetch()}>{mensajeDe(lista.error)}</MensajeError>}
      {lista.data?.length === 0 && <div className="tarjeta"><Vacio>{texto ? `Nadie coincide con “${texto}”.` : 'Todavía no hay nadie cargado. También se agregan solos al dar un turno.'}</Vacio></div>}
      {!!lista.data?.length && (
        <ul className="tarjeta divide-y divide-borde">
          {lista.data.map((c) => (
            <li key={c.id} className="flex items-center gap-3 pr-2 hover:bg-sage-suave">
              <Link to={`/clientes/${c.id}`} className="flex grow flex-wrap items-baseline gap-x-3 px-4 py-2.5">
                <b className="font-medium">{c.nombre}</b>
                {c.atendidos.length > 0 && <span className="text-secundario">{c.atendidos.map((a) => a.nombre).join(', ')}</span>}
                <span className="ml-auto text-sm text-secundario">{telefonoLegible(c.telefono)}</span>
              </Link>
              <a className="grid size-9 place-items-center rounded-sm text-secundario hover:text-texto" target="_blank" rel="noreferrer" aria-label={`WhatsApp a ${c.nombre}`} title="WhatsApp" href={linkWhatsapp(c.telefono, `Hola ${c.nombre.split(' ')[0]}, te escribimos de ${n.nombre}.`)}><MessageCircle size={17} /></a>
            </li>
          ))}
        </ul>
      )}
      {lista.data?.length === 30 && <p className="text-sm text-secundario">Se muestran los primeros 30. Buscá para encontrar al resto.</p>}
      {creando && <FormCliente cliente={null} alCerrar={() => setCreando(false)} alGuardar={(c) => ir(`/clientes/${c.id}`)} />}
    </div>
  )
}
