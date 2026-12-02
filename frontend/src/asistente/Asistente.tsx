import { useState, type ReactNode } from 'react'
import { useNavigate } from 'react-router-dom'
import { useQueryClient } from '@tanstack/react-query'
import { Check } from 'lucide-react'
import { mensajeDe, post } from '../lib/api'
import { useProfesionales, useServicios } from '../lib/consultas'
import { Cierres } from '../ajustes/Cierres'
import { EditorHorarios } from '../ajustes/EditorHorarios'
import { EditorProfesionales } from '../ajustes/EditorProfesionales'
import { EditorServicios } from '../ajustes/EditorServicios'
import { FormNegocio } from '../ajustes/FormNegocio'
import { FormRecordatorios } from '../ajustes/FormRecordatorios'
import { FormReserva } from '../ajustes/FormReserva'
import { avisarError } from '../ui/avisos'
import { Boton } from '../ui/base'
import { Marca } from '../ui/Marca'

const PASOS = ['Negocio', 'Horario', 'Servicios', 'Profesionales', 'Reserva online', 'Recordatorios']

export default function Asistente() {
  const [paso, setPaso] = useState(0)
  const qc = useQueryClient()
  const ir = useNavigate()
  const { data: servicios = [] } = useServicios()
  const { data: profesionales = [] } = useProfesionales()
  const siguiente = () => { setPaso((p) => p + 1); scrollTo(0, 0) }

  async function terminar() {
    try {
      qc.setQueryData(['negocio'], await post('/negocio/finalizar'))
      ir('/hoy', { replace: true })
    } catch (e) {
      avisarError(mensajeDe(e))
    }
  }

  const continuar = { textoBoton: 'Continuar', alGuardar: siguiente, variante: 'principal' as const }
  const contenido: { titulo: string; texto: string; cuerpo: ReactNode }[] = [
    { titulo: 'Revisá los datos del negocio', texto: 'Los ves vos y tus clientes en la página de reservas.', cuerpo: <FormNegocio {...continuar} /> },
    { titulo: '¿Cuándo atienden?', texto: 'Es el horario del local. Después cada profesional puede tener el suyo.', cuerpo: (
      <div className="grid gap-8">
        <EditorHorarios profesionalId={null} sugerir {...continuar} />
        <details><summary className="cursor-pointer font-medium text-sage">Cargar feriados y cierres</summary><div className="pt-4"><Cierres /></div></details>
      </div>
    ) },
    { titulo: '¿Qué servicios ofrecen?', texto: 'Precargamos los más comunes de tu rubro. Editá lo que quieras.', cuerpo: (
      <div className="grid gap-5"><EditorServicios /><Siguiente listo={servicios.some((s) => s.activo)} falta="Agregá al menos un servicio." hacer={siguiente} /></div>
    ) },
    { titulo: '¿Quiénes atienden?', texto: 'Cada profesional es una columna en la agenda.', cuerpo: (
      <div className="grid gap-5"><EditorProfesionales /><Siguiente listo={profesionales.some((p) => p.activo)} falta="Agregá al menos un profesional." hacer={siguiente} /></div>
    ) },
    { titulo: 'Reserva online', texto: 'Podés activarla ahora o más adelante desde Ajustes.', cuerpo: <FormReserva {...continuar} /> },
    { titulo: 'Recordatorios', texto: 'Para que nadie se olvide del turno.', cuerpo: <FormRecordatorios textoBoton="Terminar y abrir la agenda" alGuardar={terminar} variante="principal" /> },
  ]
  const actual = contenido[paso]

  return (
    <div className="mx-auto grid max-w-4xl gap-6 p-4 py-8">
      <Marca className="text-sage" />
      <ol className="flex flex-wrap gap-x-5 gap-y-2" aria-label="Pasos">
        {PASOS.map((p, i) => (
          <li key={p} aria-current={i === paso ? 'step' : undefined}>
            <button type="button" disabled={i > paso} onClick={() => setPaso(i)}
              className={`flex items-center gap-2 ${i === paso ? 'font-bold' : 'text-secundario'}`}>
              <span className={`grid size-6 place-items-center rounded-full text-sm ${i < paso ? 'bg-sage text-sobre-sage' : i === paso ? 'bg-sage-suave text-sage' : 'border border-borde'}`}>
                {i < paso ? <Check size={14} aria-label="listo" /> : i + 1}
              </span>
              {p}
            </button>
          </li>
        ))}
      </ol>
      <section className="tarjeta p-5 sm:p-7">
        <h1 className="titulo text-2xl">{actual.titulo}</h1>
        <p className="mt-1 mb-6 text-secundario">{actual.texto}</p>
        <div key={paso}>{actual.cuerpo}</div>
      </section>
    </div>
  )
}

function Siguiente({ listo, falta, hacer }: { listo: boolean; falta: string; hacer: () => void }) {
  return (
    <div className="flex items-center gap-3 border-t border-borde pt-5">
      <Boton variante="principal" disabled={!listo} onClick={hacer}>Continuar</Boton>
      {!listo && <span className="text-secundario">{falta}</span>}
    </div>
  )
}
