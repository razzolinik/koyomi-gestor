import { useEffect } from 'react'
import { useRefrescarTurnos } from '../lib/consultas'
import { avisar } from '../ui/avisos'

/** Escucha los avisos del servidor (SSE) y refresca lo que corresponda, sin recargar. */
export function useAvisosEnVivo() {
  const refrescar = useRefrescarTurnos()
  useEffect(() => {
    let fuente: EventSource | undefined
    let espera: ReturnType<typeof setTimeout> | undefined
    const conectar = () => {
      fuente = new EventSource('/api/avisos')
      fuente.addEventListener('turno', (e) => {
        const a = JSON.parse((e as MessageEvent).data) as { texto: string; destacado: boolean }
        refrescar()
        if (a.destacado) avisar(a.texto, { tipo: 'novedad', ms: 8000 })
      })
      fuente.onerror = () => {
        // Los cortes los reintenta el navegador; si el servidor rechazó, se prueba más tarde.
        if (fuente?.readyState === EventSource.CLOSED) espera = setTimeout(conectar, 15_000)
      }
    }
    conectar()
    return () => {
      fuente?.close()
      clearTimeout(espera)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])
}
