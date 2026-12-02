import { useMinutos } from '../../agenda/SalaEspera'
import { useNegocioListo } from '../../lib/consultas'
import { pesos } from '../../lib/dinero'
import { diaYHora } from '../../lib/fechas'
import { linkWhatsapp } from '../../lib/telefono'
import { Datos, Nada, useWidget } from './comun'

interface Senia { turnoId: number; quien: string; telefono: string; servicio: string; inicio: string; monto: number; venceEn: string | null }

export function SeniasPendientes() {
  const n = useNegocioListo()
  useMinutos()
  const faltan = (iso: string) => Math.max(0, Math.ceil((new Date(iso).getTime() - Date.now()) / 60_000))
  return (
    <Datos q={useWidget<Senia[]>('senias-pendientes')}>
      {(lista) => lista.length === 0 ? <Nada>No hay señas pendientes.</Nada> : (
        <ul className="divide-y divide-borde">
          {lista.map((s) => (
            <li key={s.turnoId} className="flex items-center gap-3 py-1.5">
              <span className="min-w-0 grow leading-tight"><span className="block truncate">{s.quien}</span><span className="block truncate text-sm text-secundario">{diaYHora(s.inicio, n.zonaHoraria)}</span></span>
              <span className="text-right leading-tight text-lila"><b className="font-medium">{pesos(s.monto)}</b><span className="block text-sm">{s.venceEn ? `vence en ${faltan(s.venceEn)} min` : 'a cobrar'}</span></span>
              <a className="text-sm underline" target="_blank" rel="noreferrer" href={linkWhatsapp(s.telefono, `Hola, te escribimos de ${n.nombre} por la seña del turno del ${diaYHora(s.inicio, n.zonaHoraria)}.`)}>Avisar</a>
            </li>
          ))}
        </ul>
      )}
    </Datos>
  )
}
