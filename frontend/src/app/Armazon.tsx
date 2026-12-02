import { Suspense, useEffect, useState } from 'react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useQueryClient } from '@tanstack/react-query'
import { CalendarDays, ChartColumn, LayoutGrid, ListTodo, LogOut, Menu, Monitor, Moon, Search, Settings, Sun, Users, X } from 'lucide-react'
import { useNegocioListo, useSesion } from '../lib/consultas'
import { mensajeDe, post } from '../lib/api'
import { setAcento, setTema, useTema } from '../lib/tema'
import { avisarError } from '../ui/avisos'
import { BotonIcono, Cargando } from '../ui/base'
import { Limite } from '../ui/Limite'
import { Marca } from '../ui/Marca'
import { Buscador } from './Buscador'
import { useAvisosEnVivo } from './avisosEnVivo'

const TEMAS = { sistema: { sig: 'claro', icono: Monitor }, claro: { sig: 'oscuro', icono: Sun }, oscuro: { sig: 'sistema', icono: Moon } } as const

export function Armazon() {
  const sesion = useSesion().data!
  const negocio = useNegocioListo()
  const qc = useQueryClient()
  const ir = useNavigate()
  const { pathname } = useLocation()
  const tema = useTema()
  const [menu, setMenu] = useState(false)
  const [buscando, setBuscando] = useState(false)
  useAvisosEnVivo()

  useEffect(() => setAcento(negocio.acento), [negocio.acento])

  useEffect(() => {
    const tecla = (e: KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault()
        setBuscando(true)
      }
    }
    addEventListener('keydown', tecla)
    return () => removeEventListener('keydown', tecla)
  }, [])

  async function salir() {
    try {
      await post('/auth/logout')
    } catch (e) {
      return avisarError(mensajeDe(e))
    }
    qc.clear()
    ir('/ingresar', { replace: true })
  }

  const links = [
    { a: '/hoy', texto: 'Hoy', icono: CalendarDays },
    { a: '/panel', texto: 'Panel', icono: LayoutGrid },
    { a: '/clientes', texto: negocio.vocabulario.clientePlural ?? 'Clientes', icono: Users },
    ...(sesion.rol !== 'PROFESIONAL' ? [{ a: '/espera', texto: 'Lista de espera', icono: ListTodo }] : []),
    ...(sesion.rol === 'ADMIN' ? [
      { a: '/reportes', texto: 'Reportes', icono: ChartColumn },
      { a: '/ajustes', texto: 'Ajustes', icono: Settings },
    ] : []),
  ]
  const Tema = TEMAS[tema].icono

  return (
    <div className="min-h-dvh lg:grid lg:grid-cols-[13.5rem_1fr]">
      <aside className={`${menu ? 'fixed inset-0 z-40 flex' : 'hidden'} flex-col bg-menu p-3 text-[#f5f1ea] lg:sticky lg:top-0 lg:flex lg:h-dvh`}>
        <div className="flex items-center justify-between px-2 py-2">
          <Marca />
          <button type="button" aria-label="Cerrar menú" className="grid size-9 place-items-center lg:hidden" onClick={() => setMenu(false)}><X size={20} /></button>
        </div>
        <p className="truncate px-2 pb-3 text-sm opacity-85">{negocio.nombre}</p>
        <button type="button" onClick={() => { setMenu(false); setBuscando(true) }}
          className="mb-3 flex min-h-10 items-center gap-2 rounded-sm border border-[#f5f1ea55] px-2.5 text-left text-sm hover:bg-menu-activo">
          <Search size={16} aria-hidden /> <span className="grow">Buscar</span> <kbd className="text-xs opacity-80">Ctrl K</kbd>
        </button>
        <nav aria-label="Principal" className="grid gap-0.5">
          {links.map(({ a, texto, icono: Icono }) => (
            <NavLink key={a} to={a} onClick={() => setMenu(false)}
              className={({ isActive }) => `flex min-h-10 items-center gap-2.5 rounded-sm px-2.5 hover:bg-menu-activo ${isActive ? 'bg-menu-activo font-bold' : ''}`}>
              <Icono size={18} aria-hidden /> {texto}
            </NavLink>
          ))}
        </nav>
        <div className="mt-auto flex items-center gap-1 border-t border-[#f5f1ea33] pt-3">
          <div className="min-w-0 grow px-2 leading-tight">
            <p className="truncate text-sm font-bold">{sesion.nombre}</p>
            <p className="text-xs opacity-85">{{ ADMIN: 'Administración', RECEPCION: 'Recepción', PROFESIONAL: 'Profesional' }[sesion.rol]}</p>
          </div>
          <button type="button" aria-label={`Tema: ${tema}. Cambiar`} title={`Tema: ${tema}`} className="grid size-9 place-items-center rounded-sm hover:bg-menu-activo" onClick={() => setTema(TEMAS[tema].sig)}><Tema size={18} /></button>
          <button type="button" aria-label="Salir" title="Salir" className="grid size-9 place-items-center rounded-sm hover:bg-menu-activo" onClick={salir}><LogOut size={18} /></button>
        </div>
      </aside>
      <div className="min-w-0">
        <div className="flex items-center justify-between border-b border-borde px-3 py-1.5 lg:hidden">
          <BotonIcono etiqueta="Abrir menú" onClick={() => setMenu(true)}><Menu size={21} /></BotonIcono>
          <Marca className="text-sage" />
          <BotonIcono etiqueta="Buscar" onClick={() => setBuscando(true)}><Search size={20} /></BotonIcono>
        </div>
        <main className="min-w-0 p-3 sm:p-5">
          <Limite key={pathname}><Suspense fallback={<Cargando />}><Outlet /></Suspense></Limite>
        </main>
      </div>
      {buscando && <Buscador alCerrar={() => setBuscando(false)} />}
    </div>
  )
}
