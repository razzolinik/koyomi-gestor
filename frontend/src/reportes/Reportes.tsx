import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { startOfWeek } from 'date-fns'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import { api } from '../lib/api'
import { useNegocioListo } from '../lib/consultas'
import { ahoraPared, desdeFecha, diaCorto, duracion, fechaIso, masDias, mesDe } from '../lib/fechas'
import { BotonIcono } from '../ui/base'
import { MedidorAusentismo, type DatosAusentismo } from '../panel/widgets/Ausentismo'
import { Datos, Nada, useWidget } from '../panel/widgets/comun'
import { GraficoOcupacion, porcentaje, type OcupacionDia } from '../panel/widgets/Ocupacion'

export default function Reportes() {
  const { zonaHoraria } = useNegocioListo()
  const hoy = ahoraPared(zonaHoraria)
  const [semana, setSemana] = useState(() => startOfWeek(hoy, { weekStartsOn: 1 }))
  const [mes, setMes] = useState(() => new Date(hoy.getFullYear(), hoy.getMonth(), 1))
  const mesIso = fechaIso(mes).slice(0, 7)
  const ocupacion = useWidget<OcupacionDia[]>(`ocupacion?fecha=${fechaIso(semana)}`)
  const ausentismo = useWidget<DatosAusentismo>(`ausentismo?mes=${mesIso}`)
  const servicios = useQuery({ queryKey: ['widget', 'reporte-servicios', mesIso], queryFn: () => api<{ servicio: string; cantidad: number }[]>(`/reportes/servicios?mes=${mesIso}`) })
  const otroMes = (n: number) => setMes(new Date(mes.getFullYear(), mes.getMonth() + n, 1))

  return (
    <div className="grid gap-5">
      <h1 className="titulo text-2xl">Reportes</h1>
      <section className="tarjeta p-5">
        <Cabecera titulo="Ocupación" periodo={`Semana del ${diaCorto(semana)}`} mover={(n) => setSemana(masDias(semana, n * 7))} />
        <Datos q={ocupacion}>
          {(l) => l.length === 0 ? <Nada>Cargá profesionales y horarios para ver la ocupación.</Nada> : (
            <div className="grid gap-6 xl:grid-cols-2">
              <div className="h-64"><GraficoOcupacion datos={l} /></div>
              <TablaOcupacion datos={l} />
            </div>
          )}
        </Datos>
      </section>
      <div className="grid gap-5 lg:grid-cols-2">
        <section className="tarjeta p-5">
          <Cabecera titulo="Ausentismo y cancelaciones" periodo={mesDe(mes)} mover={otroMes} />
          <Datos q={ausentismo}>{(d) => d.total === 0 ? <Nada>No hubo turnos cerrados en este mes.</Nada> : <MedidorAusentismo d={d} />}</Datos>
        </section>
        <section className="tarjeta p-5">
          <Cabecera titulo="Servicios más pedidos" periodo={mesDe(mes)} mover={otroMes} />
          <Datos q={servicios}>
            {(l) => l.length === 0 ? <Nada>No hubo turnos en este mes.</Nada> : (
              <ul className="grid gap-2">
                {l.map((s) => (
                  <li key={s.servicio} title={`${s.servicio}: ${s.cantidad} turnos`}>
                    <div className="flex justify-between"><span>{s.servicio}</span><span className="text-secundario">{s.cantidad}</span></div>
                    <div aria-hidden className="h-2.5"><div className="h-full rounded-r-sm bg-sage" style={{ width: `${(s.cantidad / l[0].cantidad) * 100}%` }} /></div>
                  </li>
                ))}
              </ul>
            )}
          </Datos>
        </section>
      </div>
    </div>
  )
}

function Cabecera({ titulo, periodo, mover }: { titulo: string; periodo: string; mover: (n: number) => void }) {
  return (
    <div className="mb-4 flex flex-wrap items-center gap-x-3">
      <h2 className="mr-auto text-lg font-bold">{titulo}</h2>
      <BotonIcono etiqueta="Período anterior" onClick={() => mover(-1)}><ChevronLeft size={19} /></BotonIcono>
      <span className="min-w-32 text-center first-letter:uppercase">{periodo}</span>
      <BotonIcono etiqueta="Período siguiente" onClick={() => mover(1)}><ChevronRight size={19} /></BotonIcono>
    </div>
  )
}

/** Tabla por día y profesional: la intensidad del sage acompaña al número, no lo reemplaza. */
function TablaOcupacion({ datos }: { datos: OcupacionDia[] }) {
  const dias = [...new Set(datos.map((d) => d.dia))].sort()
  const pros = [...new Map(datos.map((d) => [d.profesionalId, d.profesional]))]
  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-120 border-separate border-spacing-0.5 text-center">
        <thead><tr><th className="sr-only">Profesional</th>{dias.map((d) => <th key={d} scope="col" className="pb-1 text-sm font-normal text-secundario">{diaCorto(desdeFecha(d)).split(' ').slice(0, 2).join(' ')}</th>)}</tr></thead>
        <tbody>
          {pros.map(([id, nombre]) => (
            <tr key={id}>
              <th scope="row" className="pr-3 text-left font-medium">{nombre}</th>
              {dias.map((dia) => {
                const c = datos.find((d) => d.dia === dia && d.profesionalId === id)!
                const p = porcentaje(c.ocupados, c.disponibles)
                return <td key={dia} title={`${duracion(c.ocupados)} de ${duracion(c.disponibles)}`} className="rounded-sm p-2" style={{ background: c.disponibles ? `color-mix(in oklab, var(--sage) ${Math.min(p, 100) * 0.4}%, var(--superficie))` : 'transparent' }}>{c.disponibles ? `${p}%` : <span className="text-secundario">–</span>}</td>
              })}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
