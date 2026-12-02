import { Datos, Nada, useWidget } from './comun'

export interface DatosAusentismo { total: number; atendidos: number; ausentes: number; cancelados: number }

export function MedidorAusentismo({ d }: { d: DatosAusentismo }) {
  const pct = (n: number) => (d.total ? Math.round((n / d.total) * 1000) / 10 : 0)
  const partes = [
    { nombre: 'Atendidos', n: d.atendidos, color: 'var(--sage)' },
    { nombre: 'Cancelados', n: d.cancelados, color: 'var(--ambar)' },
    { nombre: 'Ausentes', n: d.ausentes, color: 'var(--error)' },
  ]
  return (
    <div className="grid gap-3">
      <p><span className="text-3xl font-bold">{pct(d.ausentes).toLocaleString('es-AR')}%</span> <span className="text-secundario">de ausentes</span></p>
      <div aria-hidden className="flex h-3 gap-0.5 overflow-hidden rounded-sm">
        {partes.filter((p) => p.n > 0).map((p) => <span key={p.nombre} title={`${p.nombre}: ${p.n}`} style={{ background: p.color, flexGrow: p.n }} />)}
      </div>
      <ul className="grid gap-1 text-sm">
        {partes.map((p) => (
          <li key={p.nombre} className="flex items-center gap-2"><span aria-hidden className="size-2.5 rounded-full" style={{ background: p.color }} />{p.nombre}<span className="ml-auto text-secundario">{p.n} ({pct(p.n).toLocaleString('es-AR')}%)</span></li>
        ))}
      </ul>
    </div>
  )
}

export function Ausentismo() {
  return <Datos q={useWidget<DatosAusentismo>('ausentismo')}>{(d) => d.total === 0 ? <Nada>Todavía no hay turnos cerrados este mes.</Nada> : <MedidorAusentismo d={d} />}</Datos>
}
