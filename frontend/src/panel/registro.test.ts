import { describe, expect, it, vi } from 'vitest'

vi.stubGlobal('matchMedia', () => ({ matches: false, addEventListener() {} }))
vi.stubGlobal('addEventListener', () => {})
const { porDefecto, widgetsDe, WIDGETS } = await import('./registro')

describe('registro de widgets', () => {
  it('los ids no se repiten', () => expect(new Set(WIDGETS.map((w) => w.id)).size).toBe(WIDGETS.length))

  it.each(['ADMIN', 'RECEPCION', 'PROFESIONAL'] as const)('el panel de %s entra en la grilla sin pisarse', (rol) => {
    const p = porDefecto(rol)
    expect(p.length).toBeGreaterThan(2)
    for (const a of p) {
      expect(a.x + a.w).toBeLessThanOrEqual(12)
      expect(widgetsDe(rol).some((w) => w.id === a.i)).toBe(true)
      for (const b of p) {
        if (a !== b) expect(a.x < b.x + b.w && b.x < a.x + a.w && a.y < b.y + b.h && b.y < a.y + a.h).toBe(false)
      }
    }
  })

  it('un profesional no ve widgets de gestión', () => {
    expect(widgetsDe('PROFESIONAL').map((w) => w.id)).not.toContain('ausentismo')
  })
})
