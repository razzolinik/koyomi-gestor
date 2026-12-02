/**
 * La agenda se muestra siempre en la hora del negocio, no en la de la compu. Para eso se trabaja
 * con fechas "de pared": un Date cuyos getHours()/getDate() son los del negocio.
 */
const formatos = new Map<string, Intl.DateTimeFormat>()

function partes(instante: Date, zona: string): number[] {
  let f = formatos.get(zona)
  if (!f) {
    f = new Intl.DateTimeFormat('en-US', {
      timeZone: zona, hourCycle: 'h23', year: 'numeric', month: 'numeric', day: 'numeric',
      hour: 'numeric', minute: 'numeric', second: 'numeric',
    })
    formatos.set(zona, f)
  }
  const p = Object.fromEntries(f.formatToParts(instante).map((x) => [x.type, Number(x.value)]))
  return [p.year, p.month - 1, p.day, p.hour, p.minute, p.second]
}

/** Instante (ISO) -> fecha de pared del negocio. */
export function aPared(iso: string | Date, zona: string): Date {
  const [a, m, d, h, mi, s] = partes(new Date(iso), zona)
  return new Date(a, m, d, h, mi, s)
}

/** Fecha de pared del negocio -> instante real. */
export function aInstante(pared: Date, zona: string): Date {
  const objetivo = Date.UTC(pared.getFullYear(), pared.getMonth(), pared.getDate(), pared.getHours(), pared.getMinutes(), pared.getSeconds())
  let t = objetivo
  for (let i = 0; i < 3; i++) {
    const [a, m, d, h, mi, s] = partes(new Date(t), zona)
    const diferencia = objetivo - Date.UTC(a, m, d, h, mi, s)
    if (diferencia === 0) break
    t += diferencia
  }
  return new Date(t)
}

export const aIso = (pared: Date, zona: string) => aInstante(pared, zona).toISOString()
export const ahoraPared = (zona: string) => aPared(new Date(), zona)

export function inicioDelDia(d: Date) { return new Date(d.getFullYear(), d.getMonth(), d.getDate()) }
export function masDias(d: Date, n: number) { return new Date(d.getFullYear(), d.getMonth(), d.getDate() + n, d.getHours(), d.getMinutes()) }
export function masMinutos(d: Date, n: number) { return new Date(d.getTime() + n * 60_000) }
export function mismoDia(a: Date, b: Date) { return a.toDateString() === b.toDateString() }

const dos = (n: number) => String(n).padStart(2, '0')
/** AAAA-MM-DD */
export const fechaIso = (d: Date) => `${d.getFullYear()}-${dos(d.getMonth() + 1)}-${dos(d.getDate())}`
/** HH:MM */
export const horaDe = (d: Date) => `${dos(d.getHours())}:${dos(d.getMinutes())}`
export function desdeFecha(iso: string, hora = '00:00') {
  const [a, m, d] = iso.split('-').map(Number)
  const [h, mi] = hora.split(':').map(Number)
  return new Date(a, m - 1, d, h, mi)
}

const fmt = (o: Intl.DateTimeFormatOptions) => new Intl.DateTimeFormat('es-AR', o)
const largo = fmt({ weekday: 'long', day: 'numeric', month: 'long' })
const corto = fmt({ weekday: 'short', day: 'numeric', month: 'short' })
const mesAnio = fmt({ month: 'long', year: 'numeric' })
export const diaLargo = (d: Date) => largo.format(d)
export const diaCorto = (d: Date) => corto.format(d)
export const mesDe = (d: Date) => mesAnio.format(d)

export const hora = (iso: string, zona: string) => horaDe(aPared(iso, zona))
export const diaYHora = (iso: string, zona: string) => {
  const d = aPared(iso, zona)
  return `${diaCorto(d)}, ${horaDe(d)}`
}

export function duracion(minutos: number) {
  if (minutos < 60) return `${minutos} min`
  const h = Math.floor(minutos / 60)
  const m = minutos % 60
  return m ? `${h} h ${m} min` : `${h} h`
}

export const DIAS = ['lunes', 'martes', 'miércoles', 'jueves', 'viernes', 'sábado', 'domingo']
/** 1 = lunes ... 7 = domingo */
export const diaSemana = (d: Date) => d.getDay() || 7
