import type { ReactNode } from 'react'
import { LEMA } from '../marca'
import { Marca } from '../ui/Marca'

export function Pantalla({ titulo, children, pie, ancho = 'max-w-sm' }: { titulo: string; children: ReactNode; pie?: ReactNode; ancho?: string }) {
  return (
    <div className="grid min-h-dvh content-center justify-items-center gap-6 p-4">
      <div className="grid justify-items-center gap-1 text-sage">
        <Marca />
        <p className="text-sm text-secundario">{LEMA}</p>
      </div>
      <div className={`tarjeta w-full ${ancho} p-6`}>
        <h1 className="titulo mb-5 text-2xl">{titulo}</h1>
        {children}
      </div>
      {pie && <p className="text-secundario">{pie}</p>}
    </div>
  )
}
