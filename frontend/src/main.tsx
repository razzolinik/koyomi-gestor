import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { QueryCache, QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { BrowserRouter } from 'react-router-dom'
import { App } from './App'
import { ErrorApi } from './lib/api'
import { aplicarTema } from './lib/tema'
import { MARCA } from './marca'
import { Avisos } from './ui/avisos'
import { Limite } from './ui/Limite'
import './estilos.css'

aplicarTema()
document.title = MARCA

const qc = new QueryClient({
  defaultOptions: {
    queries: { retry: (n, e) => n < 2 && !(e instanceof ErrorApi && e.estado >= 400 && e.estado < 500), staleTime: 15_000 },
  },
  queryCache: new QueryCache({
    // La sesión venció: vuelve a la pantalla de ingreso.
    onError: (e, q) => {
      if (e instanceof ErrorApi && e.estado === 401 && q.queryKey[0] !== 'sesion') qc.invalidateQueries({ queryKey: ['sesion'] })
    },
  }),
})

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={qc}>
      <BrowserRouter>
        <Limite><App /></Limite>
        <Avisos />
      </BrowserRouter>
    </QueryClientProvider>
  </StrictMode>,
)
