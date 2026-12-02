import { Datos, useWidget } from './comun'

interface R { enviados: number; pendientes: number; conError: number; errores: { destino: string; error: string | null; intentos: number }[] }

export function Recordatorios() {
  return (
    <Datos q={useWidget<R>('recordatorios')}>
      {(r) => (
        <div className="grid gap-3">
          <dl className="grid grid-cols-3 gap-2">
            {([['Enviados', r.enviados], ['Pendientes', r.pendientes], ['Con error', r.conError]] as const).map(([t, v]) => (
              <div key={t}><dt className="text-sm text-secundario">{t}</dt><dd className={`text-2xl font-bold ${t === 'Con error' && v > 0 ? 'text-error' : ''}`}>{v}</dd></div>
            ))}
          </dl>
          <p className="text-sm text-secundario">De la semana pasada a la que viene.</p>
          {r.errores.map((e, i) => <p key={i} className="rounded-sm bg-error-suave px-2 py-1 text-sm text-error">{e.destino}: {e.error ?? 'sin detalle'} ({e.intentos} intentos)</p>)}
        </div>
      )}
    </Datos>
  )
}
