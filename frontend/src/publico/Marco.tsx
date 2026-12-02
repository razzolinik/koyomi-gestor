import type { ReactNode } from 'react'
import { MARCA } from '../marca'

export function Marco({ children }: { children: ReactNode }) {
  return (
    <div className="mx-auto grid min-h-dvh max-w-2xl content-start gap-5 p-4 py-6 sm:py-10">
      {children}
      <p className="pt-4 text-center text-sm text-secundario">Turnos con {MARCA}</p>
    </div>
  )
}
