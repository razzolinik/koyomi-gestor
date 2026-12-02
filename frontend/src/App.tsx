import { lazy, Suspense } from 'react'
import { Navigate, Outlet, Route, Routes } from 'react-router-dom'
import { useNegocio, useSesion } from './lib/consultas'
import { mensajeDe } from './lib/api'
import { Cargando, MensajeError } from './ui/base'
import { Armazon } from './app/Armazon'
import { Ingresar } from './cuenta/Ingresar'

const CrearCuenta = lazy(() => import('./cuenta/CrearCuenta'))
const Invitacion = lazy(() => import('./cuenta/Invitacion'))
const Asistente = lazy(() => import('./asistente/Asistente'))
const Hoy = lazy(() => import('./agenda/Hoy'))
const Panel = lazy(() => import('./panel/Panel'))
const Clientes = lazy(() => import('./clientes/Clientes'))
const Ficha = lazy(() => import('./clientes/Ficha'))
const ListaEspera = lazy(() => import('./espera/ListaEspera'))
const Reportes = lazy(() => import('./reportes/Reportes'))
const Ajustes = lazy(() => import('./ajustes/Ajustes'))
const Reservar = lazy(() => import('./publico/Reservar'))
const Reserva = lazy(() => import('./publico/Reserva'))
const PagoSimulado = lazy(() => import('./publico/PagoSimulado'))

/** Pide sesión, carga el negocio y manda al asistente si todavía no está configurado. */
function Privado({ soloAdmin, asistente }: { soloAdmin?: boolean; asistente?: boolean }) {
  const sesion = useSesion()
  const negocio = useNegocio(!!sesion.data)
  if (sesion.isPending) return <Cargando />
  if (sesion.isError) return <Navigate to="/ingresar" replace />
  if (negocio.isError) return <div className="p-6"><MensajeError reintentar={() => negocio.refetch()}>{mensajeDe(negocio.error)}</MensajeError></div>
  if (!negocio.data) return <Cargando />
  const falta = !negocio.data.configurado && sesion.data.rol === 'ADMIN'
  if (falta && !asistente) return <Navigate to="/configuracion-inicial" replace />
  if (!falta && asistente) return <Navigate to="/hoy" replace />
  if (soloAdmin && sesion.data.rol !== 'ADMIN') return <Navigate to="/hoy" replace />
  return <Outlet />
}

export function App() {
  return (
    <Suspense fallback={<Cargando />}>
      <Routes>
        <Route path="/ingresar" element={<Ingresar />} />
        <Route path="/crear-cuenta" element={<CrearCuenta />} />
        <Route path="/invitacion/:token" element={<Invitacion />} />
        <Route path="/reservar/:slug" element={<Reservar />} />
        <Route path="/reserva/:token" element={<Reserva />} />
        <Route path="/pago-simulado/:referencia" element={<PagoSimulado />} />
        <Route element={<Privado asistente />}>
          <Route path="/configuracion-inicial" element={<Asistente />} />
        </Route>
        <Route element={<Privado />}>
          <Route element={<Armazon />}>
            <Route path="/hoy" element={<Hoy />} />
            <Route path="/panel" element={<Panel />} />
            <Route path="/clientes" element={<Clientes />} />
            <Route path="/clientes/:id" element={<Ficha />} />
            <Route path="/espera" element={<ListaEspera />} />
            <Route element={<Privado soloAdmin />}>
              <Route path="/reportes" element={<Reportes />} />
              <Route path="/ajustes/:seccion?" element={<Ajustes />} />
            </Route>
          </Route>
        </Route>
        <Route path="*" element={<Navigate to="/hoy" replace />} />
      </Routes>
    </Suspense>
  )
}
