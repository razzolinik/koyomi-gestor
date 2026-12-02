import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { desdeFecha, diaCorto, duracion } from '../../lib/fechas'
import { Datos, Nada, useWidget } from './comun'

export interface OcupacionDia { dia: string; profesionalId: number; profesional: string; ocupados: number; disponibles: number }

export const porcentaje = (o: number, d: number) => (d > 0 ? Math.round((o / d) * 100) : 0)

export function porDia(lista: OcupacionDia[]) {
  const dias = [...new Set(lista.map((x) => x.dia))].sort()
  return dias.map((dia) => {
    const filas = lista.filter((x) => x.dia === dia)
    const ocupados = filas.reduce((s, f) => s + f.ocupados, 0)
    const disponibles = filas.reduce((s, f) => s + f.disponibles, 0)
    return { dia, nombre: diaCorto(desdeFecha(dia)).split(',')[0].slice(0, 3), valor: porcentaje(ocupados, disponibles), ocupados, disponibles, filas }
  })
}

/** Una sola serie (el total del día); el detalle por profesional va en el tooltip. */
export function GraficoOcupacion({ datos }: { datos: OcupacionDia[] }) {
  const dias = porDia(datos)
  return (
    <ResponsiveContainer width="100%" height="100%" minHeight={180}>
      <BarChart data={dias} margin={{ top: 18, right: 4, left: -18, bottom: 0 }} barCategoryGap="30%" accessibilityLayer>
        <CartesianGrid vertical={false} stroke="var(--borde)" />
        <XAxis dataKey="nombre" tickLine={false} axisLine={{ stroke: 'var(--borde)' }} tick={{ fill: 'var(--secundario)', fontSize: 13 }} />
        <YAxis domain={[0, (max: number) => Math.max(100, max)]} ticks={[0, 50, 100]} tickFormatter={(v) => `${v}%`} tickLine={false} axisLine={false} tick={{ fill: 'var(--secundario)', fontSize: 12 }} />
        <Tooltip cursor={{ fill: 'var(--sage-suave)' }} isAnimationActive={false} content={({ active, payload }) => {
          const d = active && (payload?.[0]?.payload as ReturnType<typeof porDia>[number] | undefined)
          if (!d) return null
          return (
            <div className="rounded-lg border border-borde bg-superficie px-3 py-2 text-sm shadow-md">
              <p className="font-bold first-letter:uppercase">{diaCorto(desdeFecha(d.dia))}: {d.disponibles ? `${d.valor}%` : 'cerrado'}</p>
              {d.filas.filter((f) => f.disponibles > 0 || f.ocupados > 0).map((f) => <p key={f.profesionalId}>{f.profesional}: {duracion(f.ocupados)} de {duracion(f.disponibles)}</p>)}
            </div>
          )
        }} />
        <Bar dataKey="valor" fill="var(--sage)" radius={[4, 4, 0, 0]} maxBarSize={36} isAnimationActive={false} label={{ position: 'top', fill: 'var(--texto)', fontSize: 12, formatter: (v: unknown) => (Number(v) > 0 ? `${v}%` : '') }} />
      </BarChart>
    </ResponsiveContainer>
  )
}

export function Ocupacion() {
  return (
    <Datos q={useWidget<OcupacionDia[]>('ocupacion')}>
      {(l) => l.length === 0 ? <Nada>Cargá profesionales y horarios para ver la ocupación.</Nada> : <div className="h-full"><GraficoOcupacion datos={l} /></div>}
    </Datos>
  )
}
