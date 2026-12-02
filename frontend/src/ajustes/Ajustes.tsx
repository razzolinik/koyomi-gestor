import { NavLink, useParams } from 'react-router-dom'
import type { ReactNode } from 'react'
import { setDensidad, setTema, useDensidad, useTema } from '../lib/tema'
import { Segmentos } from '../ui/base'
import { Cierres } from './Cierres'
import { EditorEquipo } from './EditorEquipo'
import { EditorHorarios } from './EditorHorarios'
import { EditorProfesionales } from './EditorProfesionales'
import { EditorServicios } from './EditorServicios'
import { FormNegocio } from './FormNegocio'
import { FormRecordatorios } from './FormRecordatorios'
import { FormReserva } from './FormReserva'
import { FormRubro } from './FormRubro'

const SECCIONES: { id: string; titulo: string; contenido: () => ReactNode }[] = [
  { id: 'negocio', titulo: 'Negocio', contenido: () => <FormNegocio /> },
  { id: 'horarios', titulo: 'Horarios', contenido: () => <EditorHorarios profesionalId={null} /> },
  { id: 'cierres', titulo: 'Feriados y cierres', contenido: () => <Cierres /> },
  { id: 'profesionales', titulo: 'Profesionales', contenido: () => <EditorProfesionales /> },
  { id: 'servicios', titulo: 'Servicios', contenido: () => <EditorServicios /> },
  { id: 'rubro', titulo: 'Vocabulario y campos', contenido: () => <FormRubro /> },
  { id: 'reserva', titulo: 'Reserva online y seña', contenido: () => <FormReserva /> },
  { id: 'recordatorios', titulo: 'Recordatorios', contenido: () => <FormRecordatorios /> },
  { id: 'equipo', titulo: 'Usuarios', contenido: () => <EditorEquipo /> },
  { id: 'apariencia', titulo: 'Apariencia', contenido: () => <Apariencia /> },
]

export default function Ajustes() {
  const { seccion = 'negocio' } = useParams()
  const actual = SECCIONES.find((s) => s.id === seccion) ?? SECCIONES[0]
  return (
    <div className="grid gap-5 md:grid-cols-[12rem_1fr]">
      <nav aria-label="Ajustes" className="flex gap-1 overflow-x-auto md:flex-col">
        {SECCIONES.map((s) => (
          <NavLink key={s.id} to={`/ajustes/${s.id}`} aria-current={s === actual ? 'page' : undefined}
            className={`flex min-h-9 shrink-0 items-center rounded-sm px-3 hover:bg-sage-suave ${s === actual ? 'bg-sage-suave font-bold' : 'text-secundario'}`}>
            {s.titulo}
          </NavLink>
        ))}
      </nav>
      <section className="tarjeta max-w-3xl p-5">
        <h1 className="titulo mb-4 text-2xl">{actual.titulo}</h1>
        <div key={actual.id}>{actual.contenido()}</div>
      </section>
    </div>
  )
}

function Apariencia() {
  const tema = useTema()
  const densidad = useDensidad()
  return (
    <div className="grid gap-5">
      <div className="grid justify-items-start gap-1.5"><span className="text-sm font-medium">Tema</span>
        <Segmentos etiqueta="Tema" valor={tema} alCambiar={setTema} opciones={[{ valor: 'sistema', texto: 'Como el sistema' }, { valor: 'claro', texto: 'Claro' }, { valor: 'oscuro', texto: 'Oscuro' }]} />
      </div>
      <div className="grid justify-items-start gap-1.5"><span className="text-sm font-medium">Densidad</span>
        <Segmentos etiqueta="Densidad" valor={densidad} alCambiar={setDensidad} opciones={[{ valor: 'comoda', texto: 'Cómoda' }, { valor: 'compacta', texto: 'Compacta' }]} />
        <p className="text-sm text-secundario">Compacta muestra más turnos por pantalla. Se guarda en este navegador.</p>
      </div>
    </div>
  )
}
