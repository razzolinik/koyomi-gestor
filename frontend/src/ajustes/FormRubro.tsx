import { useState, type FormEvent } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { Plus, Trash2 } from 'lucide-react'
import { mensajeDe, put } from '../lib/api'
import { useNegocioListo } from '../lib/consultas'
import type { CampoDef, DestinoCampo, Negocio, TipoCampo } from '../lib/tipos'
import { avisar } from '../ui/avisos'
import { Boton, BotonIcono, Campo, Casilla, MensajeError } from '../ui/base'

const TIPOS: Record<TipoCampo, string> = { TEXTO: 'Texto', TEXTO_LARGO: 'Texto largo', NUMERO: 'Número', FECHA: 'Fecha', OPCION: 'Opciones', PROFESIONAL: 'Profesional' }

/** Vocabulario y campos extra. Lo carga el preset del rubro y acá se edita todo. */
export function FormRubro() {
  const n = useNegocioListo()
  const qc = useQueryClient()
  const [voc, setVoc] = useState(n.vocabulario)
  const [usa, setUsa] = useState(n.usaAtendido)
  const [campos, setCampos] = useState<CampoDef[]>(n.campos)
  const [error, setError] = useState('')
  const cambiar = (i: number, c: Partial<CampoDef>) => setCampos(campos.map((x, j) => (j === i ? { ...x, ...c } : x)))

  function agregar() {
    let k = campos.length + 1
    while (campos.some((c) => c.clave === `campo${k}`)) k++
    setCampos([...campos, { clave: `campo${k}`, etiqueta: '', tipo: 'TEXTO', destino: 'CLIENTE', opciones: null, obligatorio: false, publico: false }])
  }

  async function guardar(e: FormEvent) {
    e.preventDefault()
    setError('')
    try {
      qc.setQueryData(['negocio'], await put<Negocio>('/negocio/rubro', { vocabulario: voc, campos, usaAtendido: usa }))
      avisar('Cambios guardados')
    } catch (x) {
      setError(mensajeDe(x))
    }
  }

  const palabra = (clave: string, etiqueta: string) => (
    <Campo etiqueta={etiqueta}>{(p) => <input {...p} className="entrada" required maxLength={40} value={voc[clave] ?? ''} onChange={(e) => setVoc({ ...voc, [clave]: e.target.value })} />}</Campo>
  )

  return (
    <form onSubmit={guardar} className="grid gap-5">
      <div className="grid gap-4 sm:grid-cols-2">
        {palabra('cliente', 'A quien reserva le decís')}
        {palabra('clientePlural', 'En plural')}
        {usa && palabra('atendido', 'A quien se atiende le decís')}
        {usa && palabra('atendidoPlural', 'En plural')}
      </div>
      <Casilla etiqueta="Se atiende a alguien distinto de quien reserva" ayuda="Por ejemplo una mascota, un hijo o un paciente a cargo." checked={usa} onChange={(e) => setUsa(e.target.checked)} />
      <fieldset className="grid gap-3">
        <legend className="mb-2 font-bold">Campos extra</legend>
        {campos.map((c, i) => (
          <div key={c.clave} className="grid gap-3 rounded-sm border border-borde p-3 sm:grid-cols-[1fr_10rem_10rem_auto]">
            <input className="entrada" aria-label="Nombre del campo" required maxLength={60} placeholder="Nombre del campo" value={c.etiqueta} onChange={(e) => cambiar(i, { etiqueta: e.target.value })} />
            <select className="entrada" aria-label="Tipo" value={c.tipo} onChange={(e) => cambiar(i, { tipo: e.target.value as TipoCampo })}>
              {Object.entries(TIPOS).map(([v, t]) => <option key={v} value={v}>{t}</option>)}
            </select>
            <select className="entrada" aria-label="Dónde se carga" value={c.destino} onChange={(e) => cambiar(i, { destino: e.target.value as DestinoCampo })}>
              <option value="CLIENTE">{voc.cliente}</option>
              {usa && <option value="ATENDIDO">{voc.atendido}</option>}
              <option value="TURNO">Turno</option>
            </select>
            <BotonIcono etiqueta={`Quitar ${c.etiqueta || 'campo'}`} onClick={() => setCampos(campos.filter((_, j) => j !== i))}><Trash2 size={16} /></BotonIcono>
            {c.tipo === 'OPCION' && (
              <input className="entrada sm:col-span-4" aria-label="Opciones separadas por coma" placeholder="Opciones separadas por coma" defaultValue={c.opciones?.join(', ') ?? ''}
                onBlur={(e) => cambiar(i, { opciones: e.target.value.split(',').map((x) => x.trim()).filter(Boolean) })} />
            )}
            <div className="flex flex-wrap gap-x-6 gap-y-1 sm:col-span-4">
              <Casilla etiqueta="Obligatorio" checked={c.obligatorio} onChange={(e) => cambiar(i, { obligatorio: e.target.checked })} />
              <Casilla etiqueta="Se pide en la reserva online" checked={c.publico} onChange={(e) => cambiar(i, { publico: e.target.checked })} />
            </div>
          </div>
        ))}
        <div><Boton icono={<Plus size={17} />} onClick={agregar}>Agregar campo</Boton></div>
      </fieldset>
      {error && <MensajeError>{error}</MensajeError>}
      <div><Boton type="submit" variante="marca">Guardar</Boton></div>
    </form>
  )
}
