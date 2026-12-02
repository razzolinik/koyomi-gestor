import { useState, type FormEvent } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { mensajeDe, put } from '../lib/api'
import { useNegocioListo } from '../lib/consultas'
import { aE164 } from '../lib/telefono'
import type { Acento, Negocio } from '../lib/tipos'
import { avisar } from '../ui/avisos'
import { Boton, Campo, MensajeError } from '../ui/base'

const ACENTOS: { valor: Acento; texto: string; color: string }[] = [
  { valor: 'TERRACOTA', texto: 'Terracota', color: '#A84A30' },
  { valor: 'AZUL', texto: 'Azul', color: '#2F5D86' },
  { valor: 'PETROLEO', texto: 'Petróleo', color: '#1F6670' },
  { valor: 'GRAFITO', texto: 'Grafito', color: '#4A4843' },
]
const ZONAS: string[] = (Intl as any).supportedValuesOf?.('timeZone') ?? []

type Props = { textoBoton?: string; alGuardar?: () => void; variante?: 'marca' | 'principal' }

export function FormNegocio({ textoBoton = 'Guardar', alGuardar, variante = 'marca' }: Props) {
  const n = useNegocioListo()
  const qc = useQueryClient()
  const [d, setD] = useState({ nombre: n.nombre, telefono: n.telefono ?? '', zonaHoraria: n.zonaHoraria, slug: n.slug, acento: n.acento })
  const [error, setError] = useState('')
  const poner = (c: Partial<typeof d>) => setD((x) => ({ ...x, ...c }))

  async function guardar(e: FormEvent) {
    e.preventDefault()
    setError('')
    const telefono = d.telefono ? aE164(d.telefono) : null
    if (d.telefono && !telefono) return setError('Escribí el teléfono con característica, por ejemplo 11 2233-4455')
    try {
      qc.setQueryData(['negocio'], await put<Negocio>('/negocio', { ...d, telefono }))
      if (alGuardar) alGuardar()
      else avisar('Cambios guardados')
    } catch (x) {
      setError(mensajeDe(x))
    }
  }

  return (
    <form onSubmit={guardar} className="grid gap-4">
      <div className="grid gap-4 sm:grid-cols-2">
        <Campo etiqueta="Nombre">{(p) => <input {...p} className="entrada" required maxLength={120} value={d.nombre} onChange={(e) => poner({ nombre: e.target.value })} />}</Campo>
        <Campo etiqueta="Teléfono" opcional>{(p) => <input {...p} type="tel" className="entrada" value={d.telefono} onChange={(e) => poner({ telefono: e.target.value })} />}</Campo>
        <Campo etiqueta="Link de reservas" ayuda={`${location.host}/reservar/${d.slug}`}>{(p) => <input {...p} className="entrada" required minLength={3} maxLength={60} pattern="[a-z0-9]+(-[a-z0-9]+)*" title="Minúsculas, números y guiones" value={d.slug} onChange={(e) => poner({ slug: e.target.value })} />}</Campo>
        <Campo etiqueta="Zona horaria">{(p) => (
          <>
            <input {...p} className="entrada" required list="zonas" value={d.zonaHoraria} onChange={(e) => poner({ zonaHoraria: e.target.value })} />
            <datalist id="zonas">{ZONAS.map((z) => <option key={z} value={z} />)}</datalist>
          </>
        )}</Campo>
      </div>
      <fieldset>
        <legend className="mb-1.5 text-sm font-medium">Color de acento</legend>
        <div className="flex flex-wrap gap-2">
          {ACENTOS.map((a) => (
            <label key={a.valor} className="flex cursor-pointer items-center gap-2 rounded-sm border border-borde px-3 py-1.5 has-checked:border-sage has-checked:bg-sage-suave has-focus-visible:outline-2">
              <input type="radio" name="acento" className="sr-only" checked={d.acento === a.valor} onChange={() => poner({ acento: a.valor })} />
              <span aria-hidden className="size-4 rounded-full" style={{ background: a.color }} />{a.texto}
            </label>
          ))}
        </div>
      </fieldset>
      {error && <MensajeError>{error}</MensajeError>}
      <div><Boton type="submit" variante={variante}>{textoBoton}</Boton></div>
    </form>
  )
}
