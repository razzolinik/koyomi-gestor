import type { ComponentType } from 'react'
import type { Rol } from '../lib/tipos'
import { Ausentismo } from './widgets/Ausentismo'
import { HuecosLibres } from './widgets/HuecosLibres'
import { EsperaWidget } from './widgets/EsperaWidget'
import { Notas } from './widgets/Notas'
import { Ocupacion } from './widgets/Ocupacion'
import { ProximoTurno } from './widgets/ProximoTurno'
import { Recordatorios } from './widgets/Recordatorios'
import { SalaWidget } from './widgets/SalaWidget'
import { Seguimiento } from './widgets/Seguimiento'
import { SeniasPendientes } from './widgets/SeniasPendientes'
import { TurnosHoy } from './widgets/TurnosHoy'

export interface DefWidget {
  id: string
  titulo: string
  roles: Rol[]
  /** Tamaño por defecto, en columnas (de 12) y filas. */
  w: number
  h: number
  minW: number
  minH: number
  /** Para quiénes viene puesto de entrada. */
  deEntrada: Rol[]
  Componente: ComponentType
}

const TODOS: Rol[] = ['ADMIN', 'RECEPCION', 'PROFESIONAL']
const GESTION: Rol[] = ['ADMIN', 'RECEPCION']

/** Patrón Registry: sumar un widget es sumar una entrada acá. */
export const WIDGETS: DefWidget[] = [
  { id: 'turnos-hoy', titulo: 'Turnos de hoy', roles: TODOS, w: 5, h: 9, minW: 3, minH: 4, deEntrada: ['RECEPCION', 'PROFESIONAL', 'ADMIN'], Componente: TurnosHoy },
  { id: 'proximo-turno', titulo: 'Próximo turno', roles: TODOS, w: 4, h: 5, minW: 3, minH: 4, deEntrada: ['PROFESIONAL'], Componente: ProximoTurno },
  { id: 'sala-espera', titulo: 'Sala de espera', roles: TODOS, w: 4, h: 5, minW: 3, minH: 3, deEntrada: ['RECEPCION', 'PROFESIONAL'], Componente: SalaWidget },
  { id: 'huecos-libres', titulo: 'Huecos libres', roles: GESTION, w: 3, h: 9, minW: 3, minH: 4, deEntrada: ['RECEPCION'], Componente: HuecosLibres },
  { id: 'ocupacion', titulo: 'Ocupación de la semana', roles: ['ADMIN'], w: 7, h: 9, minW: 4, minH: 6, deEntrada: ['ADMIN'], Componente: Ocupacion },
  { id: 'ausentismo', titulo: 'Ausentismo del mes', roles: ['ADMIN'], w: 4, h: 6, minW: 3, minH: 5, deEntrada: ['ADMIN'], Componente: Ausentismo },
  { id: 'senias-pendientes', titulo: 'Señas pendientes', roles: GESTION, w: 4, h: 5, minW: 3, minH: 3, deEntrada: ['RECEPCION'], Componente: SeniasPendientes },
  { id: 'lista-espera', titulo: 'Lista de espera', roles: GESTION, w: 4, h: 6, minW: 3, minH: 3, deEntrada: ['RECEPCION'], Componente: EsperaWidget },
  { id: 'recordatorios', titulo: 'Recordatorios', roles: ['ADMIN'], w: 4, h: 6, minW: 3, minH: 4, deEntrada: ['ADMIN'], Componente: Recordatorios },
  { id: 'seguimiento', titulo: 'Seguimiento', roles: GESTION, w: 4, h: 6, minW: 3, minH: 4, deEntrada: ['ADMIN', 'RECEPCION'], Componente: Seguimiento },
  { id: 'notas', titulo: 'Notas del equipo', roles: TODOS, w: 4, h: 6, minW: 3, minH: 4, deEntrada: ['ADMIN', 'RECEPCION', 'PROFESIONAL'], Componente: Notas },
]

export const widgetsDe = (rol: Rol) => WIDGETS.filter((w) => w.roles.includes(rol))
export const widget = (id: string) => WIDGETS.find((w) => w.id === id)

export interface Pieza { i: string; x: number; y: number; w: number; h: number }

/** Acomoda los widgets de izquierda a derecha, en la columna que quede más arriba. */
export function porDefecto(rol: Rol): Pieza[] {
  const alturas = Array<number>(12).fill(0)
  return widgetsDe(rol).filter((w) => w.deEntrada.includes(rol)).map((w) => {
    let x = 0
    let y = Infinity
    for (let c = 0; c + w.w <= 12; c++) {
      const alto = Math.max(...alturas.slice(c, c + w.w))
      if (alto < y) { y = alto; x = c }
    }
    alturas.fill(y + w.h, x, x + w.w)
    return { i: w.id, x, y, w: w.w, h: w.h }
  })
}
