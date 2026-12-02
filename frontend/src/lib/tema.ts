import { useSyncExternalStore } from 'react'

export type Tema = 'sistema' | 'claro' | 'oscuro'
export type Densidad = 'comoda' | 'compacta'

const oscuroSistema = matchMedia('(prefers-color-scheme: dark)')
const oyentes = new Set<() => void>()
const leer = (clave: string) => {
  try { return localStorage.getItem(clave) } catch { return null }
}
let tema = (leer('tema') as Tema) ?? 'sistema'
let densidad = (leer('densidad') as Densidad) ?? 'comoda'

export function aplicarTema() {
  const oscuro = tema === 'oscuro' || (tema === 'sistema' && oscuroSistema.matches)
  const raiz = document.documentElement
  raiz.dataset.tema = oscuro ? 'oscuro' : 'claro'
  raiz.dataset.densidad = densidad
  document.querySelector('meta[name=theme-color]')?.setAttribute('content', oscuro ? '#1B1D1A' : '#F5F1EA')
}

function cambio() {
  aplicarTema()
  oyentes.forEach((o) => o())
}
oscuroSistema.addEventListener('change', cambio)

const guardar = (clave: string, valor: string) => {
  try { localStorage.setItem(clave, valor) } catch { /* modo privado */ }
}
export function setTema(t: Tema) { tema = t; guardar('tema', t); cambio() }
export function setDensidad(d: Densidad) { densidad = d; guardar('densidad', d); cambio() }
export const setAcento = (a: string) => { document.documentElement.dataset.acento = a }

const suscribir = (o: () => void) => { oyentes.add(o); return () => oyentes.delete(o) }
export const useTema = () => useSyncExternalStore(suscribir, () => tema)
export const useDensidad = () => useSyncExternalStore(suscribir, () => densidad)
