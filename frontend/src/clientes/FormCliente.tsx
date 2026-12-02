import { useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { mensajeDe, post, put } from '../lib/api'
import { useNegocioListo, useProfesionales } from '../lib/consultas'
import { aE164 } from '../lib/telefono'
import type { Campos, Cliente } from '../lib/tipos'
import { Boton, Campo, Casilla, Dialogo, MensajeError } from '../ui/base'
import { CamposExtra } from '../ui/CamposExtra'

const esquema = z.object({
  nombre: z.string().trim().min(1, 'Escribí el nombre').max(120),
  telefono: z.string().refine((t) => !!aE164(t), 'Escribilo con característica, por ejemplo 11 2233-4455'),
  email: z.union([z.literal(''), z.email('Revisá el email')]),
  aceptaWhatsapp: z.boolean(),
  notas: z.string().max(2000),
})
type Datos = z.infer<typeof esquema>

export function FormCliente({ cliente, alCerrar, alGuardar }: { cliente: Cliente | null; alCerrar: () => void; alGuardar?: (c: Cliente) => void }) {
  const n = useNegocioListo()
  const { data: profesionales = [] } = useProfesionales()
  const qc = useQueryClient()
  const [campos, setCampos] = useState<Campos>(cliente?.campos ?? {})
  const [error, setError] = useState('')
  const f = useForm<Datos>({
    resolver: zodResolver(esquema),
    defaultValues: { nombre: cliente?.nombre ?? '', telefono: cliente?.telefono ?? '', email: cliente?.email ?? '', aceptaWhatsapp: cliente?.aceptaWhatsapp ?? false, notas: cliente?.notas ?? '' },
  })
  const err = f.formState.errors

  const enviar = f.handleSubmit(async (d) => {
    setError('')
    const cuerpo = { ...d, telefono: aE164(d.telefono), email: d.email || null, notas: d.notas || null, campos }
    try {
      const c = await (cliente ? put<Cliente>(`/clientes/${cliente.id}`, cuerpo) : post<Cliente>('/clientes', cuerpo))
      qc.setQueryData(['cliente', c.id], c)
      qc.invalidateQueries({ queryKey: ['clientes'] })
      qc.invalidateQueries({ queryKey: ['agenda'] })
      alCerrar()
      alGuardar?.(c)
    } catch (x) {
      setError(mensajeDe(x))
    }
  })

  return (
    <Dialogo titulo={cliente ? `Editar a ${cliente.nombre}` : `Agregar ${(n.vocabulario.cliente ?? 'cliente').toLowerCase()}`} alCerrar={alCerrar}>
      <form onSubmit={enviar} noValidate className="grid gap-4">
        <div className="grid gap-4 sm:grid-cols-2">
          <Campo etiqueta="Nombre" error={err.nombre?.message}>{(p) => <input {...p} className="entrada" autoFocus {...f.register('nombre')} />}</Campo>
          <Campo etiqueta="Teléfono" error={err.telefono?.message}>{(p) => <input {...p} type="tel" className="entrada" {...f.register('telefono')} />}</Campo>
          <Campo etiqueta="Email" opcional error={err.email?.message}>{(p) => <input {...p} type="email" className="entrada" {...f.register('email')} />}</Campo>
          <CamposExtra definiciones={n.campos} destino="CLIENTE" valores={campos} alCambiar={setCampos} profesionales={profesionales} />
        </div>
        <Casilla etiqueta="Aceptó recibir WhatsApp" ayuda="Sin esto no se le mandan recordatorios." {...f.register('aceptaWhatsapp')} />
        <Campo etiqueta="Notas" opcional error={err.notas?.message}>{(p) => <textarea {...p} className="entrada" rows={3} {...f.register('notas')} />}</Campo>
        {error && <MensajeError>{error}</MensajeError>}
        <div className="flex justify-end gap-2"><Boton onClick={alCerrar}>Volver</Boton><Boton type="submit" variante="principal" disabled={f.formState.isSubmitting}>Guardar</Boton></div>
      </form>
    </Dialogo>
  )
}
