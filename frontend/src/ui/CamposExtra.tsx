import type { CampoDef, Campos, DestinoCampo, Profesional } from '../lib/tipos'
import { Campo } from './base'

type Props = {
  definiciones: CampoDef[]
  destino: DestinoCampo
  valores: Campos
  alCambiar: (v: Campos) => void
  profesionales?: Pick<Profesional, 'id' | 'nombre'>[]
  soloObligatorios?: boolean
}

/** Dibuja los campos que definió el rubro. Sumar un campo no toca este código. */
export function CamposExtra({ definiciones, destino, valores, alCambiar, profesionales = [], soloObligatorios }: Props) {
  const lista = definiciones.filter((d) => d.destino === destino && (!soloObligatorios || d.obligatorio))
  const poner = (clave: string, v: unknown) => {
    const n = { ...valores }
    if (v === '' || v === undefined || Number.isNaN(v)) delete n[clave]
    else n[clave] = v
    alCambiar(n)
  }
  return (
    <>
      {lista.map((d) => {
        const v = valores[d.clave]
        return (
          <Campo key={d.clave} etiqueta={d.etiqueta} opcional={!d.obligatorio}>
            {(p) => {
              const comun = { ...p, className: 'entrada', required: d.obligatorio }
              switch (d.tipo) {
                case 'TEXTO_LARGO':
                  return <textarea {...comun} rows={3} maxLength={1000} value={(v as string) ?? ''} onChange={(e) => poner(d.clave, e.target.value)} />
                case 'NUMERO':
                  return <input {...comun} type="number" step="any" value={(v as number) ?? ''} onChange={(e) => poner(d.clave, e.target.valueAsNumber)} />
                case 'FECHA':
                  return <input {...comun} type="date" value={(v as string) ?? ''} onChange={(e) => poner(d.clave, e.target.value)} />
                case 'OPCION':
                  return (
                    <select {...comun} value={(v as string) ?? ''} onChange={(e) => poner(d.clave, e.target.value)}>
                      <option value="">Elegir…</option>
                      {d.opciones?.map((o) => <option key={o}>{o}</option>)}
                    </select>
                  )
                case 'PROFESIONAL':
                  return (
                    <select {...comun} value={(v as number) ?? ''} onChange={(e) => poner(d.clave, e.target.value ? Number(e.target.value) : undefined)}>
                      <option value="">Sin preferencia</option>
                      {profesionales.map((x) => <option key={x.id} value={x.id}>{x.nombre}</option>)}
                    </select>
                  )
                default:
                  return <input {...comun} maxLength={160} value={(v as string) ?? ''} onChange={(e) => poner(d.clave, e.target.value)} />
              }
            }}
          </Campo>
        )
      })}
    </>
  )
}
