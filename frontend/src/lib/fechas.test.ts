import { describe, expect, it } from 'vitest'
import { aInstante, aPared, duracion, fechaIso, horaDe } from './fechas'

const BA = 'America/Argentina/Buenos_Aires'

describe('hora del negocio', () => {
  it('muestra la hora del negocio, no la de la compu', () => {
    expect(horaDe(aPared('2026-12-10T13:00:00Z', BA))).toBe('10:00')
    expect(horaDe(aPared('2026-12-10T13:00:00Z', 'Asia/Tokyo'))).toBe('22:00')
  })
  it('ida y vuelta, también cerca de la medianoche', () => {
    for (const iso of ['2026-12-10T02:30:00.000Z', '2026-12-31T23:59:00.000Z', '2026-06-15T12:00:00.000Z']) {
      expect(aInstante(aPared(iso, BA), BA).toISOString()).toBe(iso)
    }
    expect(fechaIso(aPared('2026-12-10T02:30:00Z', BA))).toBe('2026-12-09')
  })
  it('respeta el horario de verano', () => {
    // Madrid: +2 en julio, +1 en enero
    expect(aInstante(new Date(2026, 6, 1, 10, 0), 'Europe/Madrid').toISOString()).toBe('2026-07-01T08:00:00.000Z')
    expect(aInstante(new Date(2026, 0, 1, 10, 0), 'Europe/Madrid').toISOString()).toBe('2026-01-01T09:00:00.000Z')
  })
  it('escribe duraciones', () => {
    expect(duracion(45)).toBe('45 min')
    expect(duracion(60)).toBe('1 h')
    expect(duracion(90)).toBe('1 h 30 min')
  })
})
